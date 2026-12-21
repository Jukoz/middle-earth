package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.structure.StructureSet;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Where the code-built ruins would start in a region, and which biomes turned the others away. */
public class RuinPlacementTests {
    @GameTest(maxTicks = 20)
    public void ruinPlacement(TestContext context) throws IOException {
        ServerWorld me = context.getWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        List<String> out = new ArrayList<>();
        if (me != null) {
            check(me, "sunken_gondolin_ruin", 800, 12400, 15000, 19900, out);
            check(me, "tol_fuin_watch_tower", 800, 12400, 15000, 19900, out);
            check(me, "eregion_mirdain_ruin", 0, 96000, 0, 96000, out);
            check(me, "stone_of_the_hapless", 1424, 1424, 19312, 19312, out);
        } else out.add("no Middle-earth world");
        Files.write(Path.of("ruin_placement.txt").toAbsolutePath(), out);
        context.complete();
    }

    private static void check(ServerWorld me, String id, int minX, int maxX, int minZ, int maxZ, List<String> out) {
        var registries = me.getRegistryManager();
        StructureSet set = registries.getOrThrow(RegistryKeys.STRUCTURE_SET).get(MiddleEarth.id(id));
        Structure structure = registries.getOrThrow(RegistryKeys.STRUCTURE).get(MiddleEarth.id(id));
        if (set == null || structure == null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) {
            out.add(id + ": missing set/structure");
            return;
        }
        var chunks = me.getChunkManager();
        long seed = chunks.getStructurePlacementCalculator().getStructureSeed();
        int spacing = spread.getSpacing();
        int valid = 0, cells = 0;
        Map<String, Integer> rejected = new TreeMap<>();
        List<String> hits = new ArrayList<>();
        for (int cx = Math.floorDiv(minX >> 4, spacing); cx <= Math.floorDiv(maxX >> 4, spacing); cx++) {
            for (int cz = Math.floorDiv(minZ >> 4, spacing); cz <= Math.floorDiv(maxZ >> 4, spacing); cz++) {
                ChunkPos start = spread.getStartChunk(seed, cx * spacing, cz * spacing);
                cells++;
                Structure.Context ctx = new Structure.Context(registries, chunks.getChunkGenerator(), chunks.getChunkGenerator().getBiomeSource(),
                        chunks.getNoiseConfig(), me.getStructureTemplateManager(), me.getSeed(), start, me, structure.getValidBiomes()::contains);
                var pos = structure.getValidStructurePosition(ctx);
                if (pos.isPresent()) {
                    valid++;
                    if (hits.size() < 8) hits.add(pos.get().position().toShortString());
                } else {
                    BlockPos p = start.getCenterAtY(0);
                    int y = chunks.getChunkGenerator().getHeightInGround(p.getX(), p.getZ(), net.minecraft.world.Heightmap.Type.WORLD_SURFACE_WG, me, chunks.getNoiseConfig());
                    RegistryEntry<Biome> b = chunks.getChunkGenerator().getBiomeSource().getBiome(BiomeCoords.fromBlock(p.getX()), BiomeCoords.fromBlock(y), BiomeCoords.fromBlock(p.getZ()), chunks.getNoiseConfig().getMultiNoiseSampler());
                    rejected.merge(b.getKey().map(k -> k.getValue().getPath()).orElse("?"), 1, Integer::sum);
                }
            }
        }
        out.add(id + ": " + valid + " of " + cells + " cells valid; e.g. " + hits);
        out.add("  biomes at rejected cells: " + rejected);
    }
}
