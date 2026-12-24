package net.sevenstars.middleearth.perf.coldsave;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkGenerationSteps;
import net.minecraft.world.chunk.ChunkStatus;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Measures what it would cost to rebuild a saved chunk's surroundings from the seed in a fixed order, the price of
 * storing chunks only as their difference from regenerated terrain, and compares it with generating the same ground
 * fresh.
 * <p>
 * A target chunk's final blocks depend on the decoration of every chunk within the features step's write reach, and
 * decorating each of those needs its own neighbours up to the step before features. So at each of 36 sites over the
 * Middle-earth map, on untouched ground, for two sizes:
 * <ul>
 * <li>"near": decoration counted one chunk out (vanilla's reach), the 3×3, with the prep square it needs;</li>
 * <li>"reach": decoration counted out to the widest write reach of any generation step, with its prep square;</li>
 * </ul>
 * it lays structure starts over everything the next steps read (timed apart: a rebuild would read them from the save),
 * brings the prep square up to the step before features, then decorates the decoration square one chunk at a time in
 * chunk-index order (z, then x). Prep plus the decorations is the cost of one rebuilt target chunk.
 * <p>
 * "Fresh" is the same work shared out the way normal generation shares it: one chunk's structure starts, one prep
 * chunk and one decoration per chunk. A rebuild reads structure starts from the save, so its figure leaves them out.
 * Both sides stop at features (light and the last steps are left out of both), so the ratio is not a whole chunk's
 * cost. The ratio is the gate for stub storage (at most about 3×). Everything runs through the world's own
 * generator on the server thread, one site per step between ticks, so the server stalls while it runs: use an empty
 * server. Results go to the log and to coldsave_timing.csv in the game folder.
 */
public final class RegenTiming {
    private static final Logger LOG = LoggerFactory.getLogger("middle-earth-coldsave");
    private static final int GRID = 6;
    // the server a run is going on; a run whose server stopped mid-way no longer counts
    private static volatile net.minecraft.server.MinecraftServer runningOn;

    private record Size(String name, int decorate, int prep, int starts, int offset) {
    }

    private RegenTiming() {
    }

    public static boolean running() {
        net.minecraft.server.MinecraftServer server = runningOn;
        return server != null && server.isRunning();
    }

    /** Starts a run on the server thread; completes with the summary lines (empty if no site was untouched). */
    public static CompletableFuture<List<String>> run(ServerWorld world) {
        CompletableFuture<List<String>> done = new CompletableFuture<>();
        if (running()) {
            done.completeExceptionally(new IllegalStateException("a timing run is already going"));
            return done;
        }
        runningOn = world.getServer();
        world.getServer().execute(() -> {
            // how far decorating a chunk reads around it at the step before features, and how far that step reads starts
            int needs = Math.max(1, ChunkGenerationSteps.GENERATION.get(ChunkStatus.FEATURES).getAdditionalLevel(ChunkStatus.CARVERS));
            int startsAround = Math.max(0, ChunkGenerationSteps.GENERATION.get(ChunkStatus.CARVERS).getAdditionalLevel(ChunkStatus.STRUCTURE_STARTS));
            int reach = ColdCompactor.writeReach();
            List<Size> sizes = List.of(
                    new Size("near", 1, 1 + needs, 1 + needs + startsAround, 0),
                    new Size("reach", reach, reach + needs, reach + needs + startsAround, 48));
            List<String> rows = new ArrayList<>();
            rows.add("size,site,chunkX,chunkZ,surfaceY,decorated,structureMs,prepMs,decorateMs,maxDecorateMs,totalMs,freshMs,ratio");
            LOG.info("[coldsave timing] write reach {}, decoration needs {} around at carvers, carvers needs starts {} around", reach, needs, startsAround);
            step(world, sizes, 0, rows, done);
        });
        return done;
    }

    private static void step(ServerWorld world, List<Size> sizes, int step, List<String> rows, CompletableFuture<List<String>> done) {
        try {
            if (step == GRID * GRID * sizes.size()) {
                runningOn = null;
                done.complete(report(sizes, rows));
                return;
            }
            site(world, sizes.get(step % sizes.size()), step / sizes.size(), rows);
            // queued behind the server's own work, so ticks still run between sites
            world.getServer().execute(() -> step(world, sizes, step + 1, rows, done));
        } catch (Throwable t) {
            runningOn = null;
            done.completeExceptionally(t);
        }
    }

    private static void site(ServerWorld world, Size size, int site, List<String> rows) {
        int chunks = MiddleEarthMapConfigs.FULL_MAP_SIZE / 16;
        int cx = (int) (chunks * (0.15 + 0.7 * (site % GRID) / (GRID - 1))) + size.offset;
        int cz = (int) (chunks * (0.15 + 0.7 * (site / GRID) / (GRID - 1)));

        long t0 = System.nanoTime();
        boolean fresh = true;
        for (int dz = -size.starts; dz <= size.starts; dz++) {
            for (int dx = -size.starts; dx <= size.starts; dx++) {
                Chunk c = world.getChunk(cx + dx, cz + dz, ChunkStatus.STRUCTURE_STARTS, true);
                if (Math.abs(dx) <= size.prep && Math.abs(dz) <= size.prep && c.getStatus().isAtLeast(ChunkStatus.BIOMES)) fresh = false;
            }
        }
        long t1 = System.nanoTime();
        if (!fresh) {
            LOG.info("[coldsave timing] {} site {} at chunk {}, {} was already generated; skipped", size.name, site, cx, cz);
            return;
        }

        for (int dz = -size.prep; dz <= size.prep; dz++) {
            for (int dx = -size.prep; dx <= size.prep; dx++) world.getChunk(cx + dx, cz + dz, ChunkStatus.CARVERS, true);
        }
        long t2 = System.nanoTime();

        long decorate = 0, worst = 0;
        int count = 0;
        for (int dz = -size.decorate; dz <= size.decorate; dz++) {
            for (int dx = -size.decorate; dx <= size.decorate; dx++) {
                long s = System.nanoTime();
                Chunk c = world.getChunk(cx + dx, cz + dz, ChunkStatus.FEATURES, true);
                long took = System.nanoTime() - s;
                if (!c.getStatus().isAtLeast(ChunkStatus.FEATURES)) throw new IllegalStateException("chunk not decorated at site " + site);
                decorate += took;
                worst = Math.max(worst, took);
                count++;
            }
        }
        int surface = world.getChunk(cx, cz, ChunkStatus.FEATURES, true).sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, 8, 8);
        int prepSide = 2 * size.prep + 1, startsSide = 2 * size.starts + 1;
        double structureMs = (t1 - t0) / 1e6, prepMs = (t2 - t1) / 1e6, decorateMs = decorate / 1e6;
        double totalMs = prepMs + decorateMs;
        // fresh generation pays for structure starts too; a rebuild reads them from the save
        double freshMs = structureMs / (startsSide * startsSide) + prepMs / (prepSide * prepSide) + decorateMs / count;
        rows.add(String.format(Locale.ROOT, "%s,%d,%d,%d,%d,%d,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f",
                size.name, site, cx, cz, surface, count, structureMs, prepMs, decorateMs, worst / 1e6, totalMs, freshMs, totalMs / freshMs));
    }

    private static List<String> report(List<Size> sizes, List<String> rows) {
        List<String> out = new ArrayList<>();
        for (Size size : sizes) {
            List<double[]> picked = new ArrayList<>();
            for (String row : rows.subList(1, rows.size())) {
                String[] f = row.split(",");
                if (!f[0].equals(size.name)) continue;
                picked.add(new double[]{Double.parseDouble(f[10]), Double.parseDouble(f[11]), Double.parseDouble(f[12])});
            }
            int n = picked.size();
            if (n == 0) continue;
            double[] total = new double[n], fresh = new double[n], ratio = new double[n];
            for (int i = 0; i < n; i++) {
                total[i] = picked.get(i)[0];
                fresh[i] = picked.get(i)[1];
                ratio[i] = picked.get(i)[2];
            }
            out.add(String.format(Locale.ROOT, "%s (%d of %d sites, the rest already generated): rebuild mean %.1f ms, p95 %.1f ms; fresh mean %.1f ms; ratio mean %.1fx, p95 %.1fx (steps up to features only)",
                    size.name, n, GRID * GRID, mean(total), p95(total), mean(fresh), mean(ratio), p95(ratio)));
        }
        for (String line : out) LOG.info("[coldsave timing] {}", line);
        for (String row : rows) LOG.info("[coldsave timing] {}", row);
        try {
            Files.write(FabricLoader.getInstance().getGameDir().resolve("coldsave_timing.csv"), rows);
        } catch (IOException e) {
            LOG.warn("[coldsave timing] couldn't write the csv", e);
        }
        return out;
    }

    private static double mean(double[] v) {
        return Arrays.stream(v).average().orElse(0);
    }

    // nearest-rank 95th percentile
    private static double p95(double[] v) {
        double[] s = v.clone();
        Arrays.sort(s);
        return s[Math.max(0, (int) Math.ceil(0.95 * s.length) - 1)];
    }
}
