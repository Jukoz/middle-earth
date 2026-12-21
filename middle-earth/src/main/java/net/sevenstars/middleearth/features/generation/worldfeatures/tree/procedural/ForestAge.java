package net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructurePiece;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.generation.biomes.BiomeTagsME;

import java.util.Map;

/**
 * How mature the forest around a worldgen tree is, 0 (young) to 1 (ancient); a procedural tree draws its age
 * around this. Three parts: the biome's tier (elder forests ~0.95, ancient_forests ~0.8, ordinary forests 0.5, everything else and
 * young_trees ~0.2), how much of a ring 24 and 48 blocks out is the same biome (forest edges are younger than
 * cores), and a slow noise so old and young groves mix. Trees in a chunk an above-ground structure reaches stay sapling-sized (insideStructure keeps them off the pieces themselves).
 * Biomes far out are read from the biome source, since worldgen may only touch nearby chunks.
 */
public final class ForestAge {
    private static final int[] RINGS = {24, 48};
    private static final double GROVE_SCALE = 96;
    // returned for trees in a chunk an above-ground structure reaches: they grow no bigger than a sapling's tree
    public static final float NEAR_STRUCTURE = -1f;
    private static final int STRUCTURE_MARGIN = 3;

    private ForestAge() {
    }

    public static float maturity(StructureWorldAccess world, BlockPos pos) {
        if (nearSurfaceStructure(world, pos)) return NEAR_STRUCTURE;
        ServerWorld server = world.toServerWorld();
        BiomeSource biomes = server.getChunkManager().getChunkGenerator().getBiomeSource();
        MultiNoiseUtil.MultiNoiseSampler sampler = server.getChunkManager().getNoiseConfig().getMultiNoiseSampler();
        RegistryEntry<Biome> here = biomeAt(biomes, sampler, pos.getX(), pos.getY(), pos.getZ());

        float maturity;
        if (here.isIn(TreeAltitude.ELDER_FORESTS)) maturity = 1f;
        else if (here.isIn(BiomeTagsME.ANCIENT_FORESTS)) maturity = 0.8f;
        else if (here.isIn(BiomeTagsME.YOUNG_TREES)) maturity = 0.2f;
        else if (here.isIn(ConventionalBiomeTags.IS_FOREST) || here.isIn(ConventionalBiomeTags.IS_TAIGA)) maturity = 0.5f;
        else maturity = 0.22f;

        int same = 0, total = 0;
        for (int ring : RINGS) {
            for (int k = 0; k < 8; k++) {
                double angle = Math.PI * 2 * k / 8 + ring;
                int x = pos.getX() + (int) Math.round(Math.cos(angle) * ring), z = pos.getZ() + (int) Math.round(Math.sin(angle) * ring);
                if (biomeAt(biomes, sampler, x, pos.getY(), z).matchesKey(here.getKey().orElseThrow())) same++;
                total++;
            }
        }
        // a full core adds a little, a lone patch or a border takes a lot off
        maturity += ((float) same / total - 0.75f) * 0.4f;
        maturity += (float) (valueNoise(pos.getX() / GROVE_SCALE, pos.getZ() / GROVE_SCALE) - 0.5) * 0.3f;
        return MathHelper.clamp(maturity, 0f, 1f);
    }

    private static RegistryEntry<Biome> biomeAt(BiomeSource biomes, MultiNoiseUtil.MultiNoiseSampler sampler, int x, int y, int z) {
        return biomes.getBiome(x >> 2, y >> 2, z >> 2, sampler);
    }

    // Any surface structure whose box reaches this chunk or a neighbour
    private static boolean nearSurfaceStructure(StructureWorldAccess world, BlockPos pos) {
        ChunkPos centre = new ChunkPos(pos);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!world.isChunkLoaded(centre.x + dx, centre.z + dz)) continue;
                Chunk chunk = world.getChunk(centre.x + dx, centre.z + dz);
                for (Structure structure : chunk.getStructureReferences().keySet()) {
                    if (aboveGround(structure)) return true;
                }
                for (Map.Entry<Structure, StructureStart> entry : chunk.getStructureStarts().entrySet()) {
                    if (entry.getValue().hasChildren() && aboveGround(entry.getKey())) return true;
                }
            }
        }
        return false;
    }

    // Most ME structures build at top_layer_modification, after trees, so every above-ground step counts
    private static boolean aboveGround(Structure structure) {
        GenerationStep.Feature step = structure.getFeatureGenerationStep();
        return step == GenerationStep.Feature.SURFACE_STRUCTURES || step == GenerationStep.Feature.TOP_LAYER_MODIFICATION
                || step == GenerationStep.Feature.VEGETAL_DECORATION;
    }

    /** Whether this spot is inside, or within a few blocks of, a piece of an above-ground structure. */
    public static boolean insideStructure(StructureWorldAccess world, BlockPos pos) {
        ChunkPos centre = new ChunkPos(pos);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!world.isChunkLoaded(centre.x + dx, centre.z + dz)) continue;
                Chunk chunk = world.getChunk(centre.x + dx, centre.z + dz);
                for (Map.Entry<Structure, StructureStart> entry : chunk.getStructureStarts().entrySet()) {
                    if (aboveGround(entry.getKey()) && touches(entry.getValue(), pos)) return true;
                }
                for (Map.Entry<Structure, LongSet> entry : chunk.getStructureReferences().entrySet()) {
                    if (!aboveGround(entry.getKey())) continue;
                    for (long startChunk : entry.getValue()) {
                        ChunkPos at = new ChunkPos(startChunk);
                        if (!world.isChunkLoaded(at.x, at.z)) continue;
                        StructureStart start = world.getChunk(at.x, at.z).getStructureStart(entry.getKey());
                        if (start != null && touches(start, pos)) return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean touches(StructureStart start, BlockPos pos) {
        if (!start.hasChildren()) return false;
        for (StructurePiece piece : start.getChildren()) {
            if (piece.getBoundingBox().expand(STRUCTURE_MARGIN).contains(pos)) return true;
        }
        return false;
    }

    // 2D value noise with smoothstep fade, in [0, 1)
    private static double valueNoise(double x, double z) {
        int x0 = MathHelper.floor(x), z0 = MathHelper.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double top = MathHelper.lerp(fx, lattice(x0, z0), lattice(x0 + 1, z0));
        double bottom = MathHelper.lerp(fx, lattice(x0, z0 + 1), lattice(x0 + 1, z0 + 1));
        return MathHelper.lerp(fz, top, bottom);
    }

    private static double lattice(int x, int z) {
        long h = MathHelper.hashCode(x, 0x5EED, z) * 0x9E3779B97F4A7C15L;
        return ((h >>> 40) & 0xFFFFFF) / (double) 0x1000000;
    }
}
