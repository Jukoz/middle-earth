package net.sevenstars.middleearth.features.generation.gen.structure;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePiecesCollector;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.caves.LongbeardMine;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Keeps surface structures off slopes too steep for them. A structure projected onto the ground
 * (project_start_to_heightmap) is checked unless its JSON opts out; the limits sit in its own JSON:
 * "middle-earth:max_slope" for each rigid piece (default 6) and "middle-earth:max_site_slope" for the ground under all
 * of them together when there is more than one (default 16); -1 turns a check off. A rejected spot tries the four
 * neighbouring chunks, then the structure is skipped there. A structure that fits is then set down on the ground
 * (StructureGround) unless its JSON has "middle-earth:settle": false.
 */
public final class StructureFit implements ModInitializer {
    private static final String SLOPE_KEY = MiddleEarth.MOD_ID + ":max_slope";
    private static final String SITE_KEY = MiddleEarth.MOD_ID + ":max_site_slope";
    private static final String SETTLE_KEY = MiddleEarth.MOD_ID + ":settle";
    private static final int DEFAULT_SLOPE = 6, DEFAULT_SITE_SLOPE = 16;
    private static final String FOLDER = "worldgen/structure";
    private static final int SITE_STEP = 8;
    // a piece whose top lies this far under the ground is underground and doesn't sit on it
    private static final int BURIED_DEPTH = 4;
    private static final int[][] NEIGHBOURS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public record Fit(int maxSlope, int maxSiteSlope, boolean settle) {}

    private static volatile Map<Identifier, Fit> fits = Map.of();

    @Override
    public void onInitialize() {
        ResourceLoader.get(ResourceType.SERVER_DATA).registerReloader(MiddleEarth.id("structure_fit"),
                (SynchronousResourceReloader) StructureFit::load);
    }

    // the worldgen registry has already parsed these files; this only picks up the keys vanilla's codec skips
    private static void load(ResourceManager manager) {
        Map<Identifier, Fit> loaded = new HashMap<>();
        for (Map.Entry<Identifier, Resource> file : manager.findResources(FOLDER, id -> id.getPath().endsWith(".json")).entrySet()) {
            Identifier path = file.getKey();
            String name = path.getPath().substring(FOLDER.length() + 1, path.getPath().length() - ".json".length());
            try (Reader reader = file.getValue().getReader()) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (!parsed.isJsonObject()) continue;
                JsonObject json = parsed.getAsJsonObject();
                boolean surface = json.has("project_start_to_heightmap");
                if (!surface && !json.has(SLOPE_KEY) && !json.has(SITE_KEY)) continue;
                boolean settle = !json.has(SETTLE_KEY) || json.get(SETTLE_KEY).getAsBoolean();
                int slope = json.has(SLOPE_KEY) ? json.get(SLOPE_KEY).getAsInt() : DEFAULT_SLOPE;
                int site = json.has(SITE_KEY) ? json.get(SITE_KEY).getAsInt() : DEFAULT_SITE_SLOPE;
                if (slope >= 0 || site >= 0) loaded.put(Identifier.of(path.getNamespace(), name), new Fit(slope, site, settle));
            } catch (Exception exception) {
                MiddleEarth.LOGGER.logWarn("Couldn't read the slope limits of structure " + path + ": " + exception);
            }
        }
        fits = Map.copyOf(loaded);
    }

    @Nullable
    private static Fit of(Structure.Context context, Structure structure) {
        Identifier id = context.dynamicRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getId(structure);
        return id == null ? null : fits.get(id);
    }

    /** Plans the structure where vanilla would, or on a neighbouring chunk when that spot is too steep. */
    public static Optional<Structure.StructurePosition> place(Structure structure, Structure.Context context,
                                                              Function<Structure.Context, Optional<Structure.StructurePosition>> planner) {
        Optional<Structure.StructurePosition> planned = planner.apply(context);
        Fit fit = of(context, structure);
        if (fit == null || planned.isEmpty() || !(context.chunkGenerator() instanceof MiddleEarthChunkGenerator)) return planned;
        Optional<Structure.StructurePosition> fitted = fitted(context, planned.get(), fit);
        if (fitted.isPresent()) return fitted;
        ChunkPos chunk = context.chunkPos();
        for (int[] offset : NEIGHBOURS) {
            Structure.Context moved = new Structure.Context(context.dynamicRegistryManager(), context.chunkGenerator(), context.biomeSource(),
                    context.noiseConfig(), context.structureTemplateManager(), context.seed(),
                    new ChunkPos(chunk.x + offset[0], chunk.z + offset[1]), context.world(), context.biomePredicate());
            Optional<Structure.StructurePosition> again = planner.apply(moved);
            if (again.isEmpty()) continue;
            fitted = fitted(moved, again.get(), fit);
            if (fitted.isPresent()) return fitted;
        }
        return Optional.empty();
    }

    // assembled here and handed on, so it isn't built twice
    private static Optional<Structure.StructurePosition> fitted(Structure.Context context, Structure.StructurePosition planned, Fit fit) {
        StructurePiecesCollector pieces = planned.generate();
        if (!fits(context, pieces, fit)) return Optional.empty();
        if (fit.settle()) StructureGround.settle(context, pieces.toList().pieces());
        return Optional.of(new Structure.StructurePosition(planned.position(), Either.right(pieces)));
    }

    private static boolean fits(Structure.Context context, StructurePiecesCollector collector, Fit fit) {
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        int sitting = 0;
        for (StructurePiece piece : collector.toList().pieces()) {
            if (!(piece instanceof PoolStructurePiece pool) || pool.getPoolElement().getProjection() != StructurePool.Projection.RIGID
                    || LongbeardMine.isMineElement(pool.getPoolElement())) continue;
            BlockBox box = piece.getBoundingBox();
            int[] range = {Integer.MAX_VALUE, Integer.MIN_VALUE};
            // corners, edge midpoints and centre
            int midX = (box.getMinX() + box.getMaxX()) / 2, midZ = (box.getMinZ() + box.getMaxZ()) / 2;
            for (int x : new int[]{box.getMinX(), midX, box.getMaxX()}) {
                for (int z : new int[]{box.getMinZ(), midZ, box.getMaxZ()}) {
                    sample(context, x, z, range);
                }
            }
            if (box.getMaxY() < range[0] - BURIED_DEPTH) continue;
            if (fit.maxSlope() >= 0 && range[1] - range[0] > fit.maxSlope()) return false;
            sitting++;
            minX = Math.min(minX, box.getMinX());
            minZ = Math.min(minZ, box.getMinZ());
            maxX = Math.max(maxX, box.getMaxX());
            maxZ = Math.max(maxZ, box.getMaxZ());
        }
        if (sitting < 2 || fit.maxSiteSlope() < 0) return true;
        int[] range = {Integer.MAX_VALUE, Integer.MIN_VALUE};
        for (int x = minX; x < maxX + SITE_STEP; x += SITE_STEP) {
            for (int z = minZ; z < maxZ + SITE_STEP; z += SITE_STEP) {
                sample(context, Math.min(x, maxX), Math.min(z, maxZ), range);
            }
        }
        return range[1] - range[0] <= fit.maxSiteSlope();
    }

    private static void sample(Structure.Context context, int x, int z, int[] range) {
        int y = context.chunkGenerator().getHeight(x, z, Heightmap.Type.WORLD_SURFACE_WG, context.world(), context.noiseConfig());
        range[0] = Math.min(range[0], y);
        range[1] = Math.max(range[1], y);
    }
}
