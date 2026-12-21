package net.sevenstars.middleearth.test;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.AbstractPlantPartBlock;
import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.HangingRootsBlock;
import net.minecraft.block.MultifaceGrowthBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.generation.chunkgen.profile.GenProfile;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Times world generation around fixed spots and counts plants and cave growth left inside structure pieces. */
public class WorldgenProfileTests {
    private static final int R = 7;

    private record Spot(String name, int x, int z, String structure, boolean shield) {}

    @GameTest(maxTicks = 20)
    public void worldgenProfile(TestContext context) throws IOException {
        ServerWorld me = context.getWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        if (me == null) {
            Files.write(Path.of("worldgen_profile.txt").toAbsolutePath(), List.of("no Middle-earth world; worlds: " + context.getWorld().getServer().getWorldRegistryKeys()
                    + "; dimension options: " + context.getWorld().getRegistryManager().getOrThrow(RegistryKeys.DIMENSION).getKeys()));
            context.complete();
            return;
        }
        List<Spot> spots = List.of(
                new Spot("Gondor village, shield OFF", 59616 + 1900, 55200 + 1500, "gondor_village", false),
                new Spot("Longbeards hall, shield OFF", 67296 + 1900, 22656 + 1500, "longbeards_hall", false),
                new Spot("Gondor village, shield ON", 57888 + 1900, 61152 + 1500, "gondor_village", true),
                new Spot("Longbeards hall, shield ON", 67296 + 3900, 22656 + 2200, "longbeards_hall", true),
                new Spot("Shire, plain land", 30528 + 1900, 29952 + 1500, null, true),
                new Spot("Misty Mountains, caves", 49632 + 1900, 30240 + 1500, null, true),
                new Spot("Anorien, plain land", 59616 + 3400, 55200 - 1800, null, true));
        List<String> out = new ArrayList<>();
        GenProfile.reset();
        long totalWall = 0;
        int totalChunks = 0;
        for (Spot spot : spots) {
            BlockPos center = new BlockPos(spot.x, 100, spot.z);
            if (false) {
                RegistryEntry<Structure> entry = me.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getEntry(Identifier.of("middle-earth", spot.structure)).orElseThrow();
                Pair<BlockPos, RegistryEntry<Structure>> found = me.getChunkManager().getChunkGenerator().locateStructure(me, RegistryEntryList.of(entry), center, 100, false);
                if (found == null) {
                    out.add(spot.name + ": none found (structures on: " + me.getStructureAccessor().shouldGenerateStructures() + ", biome here: "
                            + me.getBiome(center).getKey().map(k -> k.getValue().toString()).orElse("?") + ", sets with it: "
                            + me.getChunkManager().getStructurePlacementCalculator().getStructureSets().stream().filter(set -> set.value().structures().stream().anyMatch(e -> e.structure().equals(entry))).count() + ")");
                    continue;
                }
                center = found.getFirst();
            }
            ChunkPos c = new ChunkPos(center);
            GenProfile.shieldOff = !spot.shield;
            GenProfile.on = spot.shield;
            long t0 = System.nanoTime();
            for (int dx = -R; dx <= R; dx++)
                for (int dz = -R; dz <= R; dz++)
                    me.getChunk(c.x + dx, c.z + dz);
            long wall = System.nanoTime() - t0;
            GenProfile.on = false;
            GenProfile.shieldOff = false;
            if (spot.shield) {
                totalWall += wall;
                totalChunks += (2 * R + 1) * (2 * R + 1);
            }
            out.add(String.format("%s at %d,%d: %.0f ms for %d chunks (%.1f ms/chunk wall)", spot.name, center.getX(), center.getZ(), wall / 1e6, (2 * R + 1) * (2 * R + 1), wall / 1e6 / ((2 * R + 1) * (2 * R + 1))));
            leaks(me, c, out);
            rocks(me, c, out);
        }
        floorProfile(me, out);
        out.add("");
        out.add(String.format("Profiled spots (shield on): %d chunks, %.1f ms/chunk wall", totalChunks, totalWall / 1e6 / Math.max(1, totalChunks)));
        out.addAll(GenProfile.report(totalChunks, 60));
        Path file = Path.of("worldgen_profile.txt").toAbsolutePath();
        Files.write(file, out);
        System.out.println("WORLDGEN PROFILE -> " + file);
        context.complete();
    }

    // counts plant and cave-growth blocks inside the pieces of structures reaching the fully generated chunks
    private static void leaks(ServerWorld me, ChunkPos c, List<String> out) {
        Set<StructureStart> starts = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                for (Map.Entry<Structure, LongSet> refs : me.getChunk(c.x + dx, c.z + dz).getStructureReferences().entrySet()) {
                    for (long ref : refs.getValue()) {
                        Chunk startChunk = me.getChunk(ChunkPos.getPackedX(ref), ChunkPos.getPackedZ(ref), ChunkStatus.STRUCTURE_STARTS, false);
                        StructureStart start = startChunk == null ? null : startChunk.getStructureStart(refs.getKey());
                        if (start != null && start.hasChildren()) starts.add(start);
                    }
                }
            }
        }
        int minX = (c.x - R) << 4, minZ = (c.z - R) << 4, maxX = ((c.x + R + 1) << 4) - 1, maxZ = ((c.z + R + 1) << 4) - 1;
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (StructureStart start : starts) {
            Map<String, Integer> found = new TreeMap<>();
            long volume = 0;
            Set<Long> seen = new java.util.HashSet<>();
            for (StructurePiece piece : start.getChildren()) {
                BlockBox b = piece.getBoundingBox();
                for (int x = Math.max(b.getMinX(), minX); x <= Math.min(b.getMaxX(), maxX); x++)
                    for (int z = Math.max(b.getMinZ(), minZ); z <= Math.min(b.getMaxZ(), maxZ); z++)
                        for (int y = b.getMinY(); y <= b.getMaxY(); y++) {
                            if (!seen.add(BlockPos.asLong(x, y, z))) continue;
                            volume++;
                            Block block = me.getBlockState(p.set(x, y, z)).getBlock();
                            if (isGrowth(block)) found.merge(Registries.BLOCK.getId(block).toString(), 1, Integer::sum);
                        }
            }
            Identifier id = me.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getId(start.getStructure());
            out.add(String.format("   %s (%d pieces, %d blocks scanned): %s", id, start.getChildren().size(), volume, found.isEmpty() ? "no plants or cave growth" : found));
        }
    }

    private static boolean isGrowth(Block b) {
        return b instanceof PlantBlock || b instanceof TallPlantBlock || b instanceof MultifaceGrowthBlock || b instanceof PointedDripstoneBlock
                || b instanceof AbstractPlantPartBlock || b instanceof HangingRootsBlock || b instanceof AmethystClusterBlock
                || b == Blocks.BUDDING_AMETHYST || b == Blocks.AMETHYST_BLOCK || b == Blocks.MOSS_CARPET || b == Blocks.SPORE_BLOSSOM;
    }

    // rock tally below the surface and cave openings (vertical air runs and their east-west width), for the geology and cave fit
    private static void rocks(net.minecraft.server.world.ServerWorld me, ChunkPos c, List<String> out) {
        java.util.Map<String, Integer> tally = new java.util.TreeMap<>();
        List<Integer> heights = new ArrayList<>(), widths = new ArrayList<>();
        List<int[]> pairs = new ArrayList<>();
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int dx = -R; dx <= R; dx += 2)
            for (int dz = -R; dz <= R; dz += 2) {
                var chunk = me.getChunk(c.x + dx, c.z + dz);
                for (int i = 0; i < 4; i++) {
                    int x = chunk.getPos().getStartX() + 3 + i * 3, z = chunk.getPos().getStartZ() + 5 + i * 2;
                    int top = chunk.sampleHeightmap(net.minecraft.world.Heightmap.Type.OCEAN_FLOOR_WG, x & 15, z & 15) - 4;
                    int run = 0;
                    for (int y = me.getBottomY(); y < top; y++) {
                        var st = chunk.getBlockState(p.set(x, y, z));
                        if (st.isAir()) { run++; continue; }
                        if (run > 0) {
                            heights.add(run);
                            int mid = y - run / 2, w = 1;
                            for (int k = 1; k < 64 && me.getBlockState(p.set(x + k, mid, z)).isAir(); k++) w++;
                            for (int k = 1; k < 64 && me.getBlockState(p.set(x - k, mid, z)).isAir(); k++) w++;
                            int wz = 1;
                            for (int k = 1; k < 64 && me.getBlockState(p.set(x, mid, z + k)).isAir(); k++) wz++;
                            for (int k = 1; k < 64 && me.getBlockState(p.set(x, mid, z - k)).isAir(); k++) wz++;
                            w = Math.min(w, wz); // across the passage, not along it
                            widths.add(w);
                            pairs.add(new int[]{run, w});
                            run = 0;
                        }
                        String id = net.minecraft.registry.Registries.BLOCK.getId(st.getBlock()).getPath();
                        tally.merge(id, 1, Integer::sum);
                    }
                }
            }
        int total = tally.values().stream().mapToInt(Integer::intValue).sum();
        StringBuilder b = new StringBuilder("  rock:");
        tally.entrySet().stream().sorted((a, d) -> d.getValue() - a.getValue()).limit(12).forEach(e -> b.append(String.format(" %s %.1f%%", e.getKey(), 100.0 * e.getValue() / total)));
        out.add(b.toString());
        java.util.Collections.sort(heights);
        java.util.Collections.sort(widths);
        if (!heights.isEmpty()) {
            int n = heights.size();
            int low = 0, tube = 0, canyon = 0; long shaftLen = 0, allLen = 0;
            for (int k = 0; k < pairs.size(); k++) {
                int hh = pairs.get(k)[0], ww = pairs.get(k)[1];
                double r = (double) hh / ww;
                if (r < 0.6) low++; else if (r <= 1.6) tube++; else canyon++;
                allLen += hh;
                if (hh >= 8 && hh >= 2 * ww) shaftLen += hh;
            }
            out.add(String.format("  shape: low %.0f%% tube %.0f%% canyon %.0f%%, shaft share of height %.0f%%", 100.0 * low / n, 100.0 * tube / n, 100.0 * canyon / n, 100.0 * shaftLen / Math.max(1, allLen)));
            out.add(String.format("  cave openings %d: height p25/50/75/90 %d/%d/%d/%d, width p25/50/75/90 %d/%d/%d/%d", n,
                    heights.get(n / 4), heights.get(n / 2), heights.get(3 * n / 4), heights.get(9 * n / 10),
                    widths.get(n / 4), widths.get(n / 2), widths.get(3 * n / 4), widths.get(9 * n / 10)));
        }
    }

    // the world's bottom on a line west to east across the Misty Mountains, to check the slope at the range's edges
    private static void floorProfile(net.minecraft.server.world.ServerWorld me, List<String> out) {
        StringBuilder b = new StringBuilder("Floor across the Misty Mountains (x step 64):");
        int prev = Integer.MIN_VALUE, steepest = 0;
        for (int x = 49632 - 4000; x <= 49632 + 4000; x += 16) {
            int f = net.sevenstars.middleearth.features.generation.biomes.caves.DepthBands.deepFloor(net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime.getInstance(), x, 30240, me.getSeed());
            if (prev != Integer.MIN_VALUE) steepest = Math.max(steepest, Math.abs(f - prev));
            prev = f;
            if (x % 64 == 0) b.append(' ').append(f);
        }
        out.add(b.toString());
        out.add("  steepest floor change per 16 blocks: " + steepest);
    }
}
