package net.sevenstars.middleearth.features.generation.worldfeatures.tree;

import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.*;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.ForestAge;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeAltitude;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks.ProceduralTreePlacer;
import net.sevenstars.middleearth.features.generation.biomes.BiomeTagsME;

import java.util.*;

/**
 * Young growth between the big trees of a forest: the biome's own procedural species planted again at forced young
 * ages, as poles (thin stems, about 6-14 tall) and whips (2-5 tall). Species that need light (birch, oak, rowan...)
 * only come up in canopy gaps; shade-tolerant ones (beech, holly, yew, Mirkwood, mallorn, firs...) also under the
 * canopy. How many depends on the forest: ancient forests the most, edges leaning to poles. Runs after the big trees,
 * so it can see the canopy they made.
 */
public class UnderstoryFeature extends Feature<DefaultFeatureConfig> {
    private static final float POLE_AGE_MIN = 0.14f, POLE_AGE_MAX = 0.3f;
    private static final float WHIP_AGE_MIN = 0.02f, WHIP_AGE_MAX = 0.08f;
    private static final int CANOPY_CLEARANCE = 3; // leaves more than this far over the ground count as canopy
    private static final int TRIES_PER_TREE = 3;
    private static final String[] SHADE_TOLERANT = {"beech", "holly", "yew", "mirkwood", "mallorn", "spruce", "fir", "dark_oak",
            "maple", "hemlock", "lebethron", "culumalda", "delduwath", "hornbeam", "lime", "linden", "cinnamon", "clove", "nutmeg"};

    // species per biome, found once from the biome's own tree features
    private static final Map<Biome, List<Species>> SPECIES = Collections.synchronizedMap(new WeakHashMap<>());

    private record Species(RegistryEntry<ConfiguredFeature<?, ?>> feature, boolean shadeTolerant, float ageMin) {
    }

    public UnderstoryFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();
        RegistryEntry<Biome> biome = world.getBiome(origin);
        List<Species> species = SPECIES.computeIfAbsent(biome.value(), UnderstoryFeature::findSpecies);
        if (species.isEmpty()) return false;
        // a structure's chunk keeps only its own saplings (see ForestAge)
        if (ForestAge.maturity(world, origin) < 0) return false;

        int poles, whips;
        if (biome.isIn(TreeAltitude.ELDER_FORESTS) || biome.isIn(BiomeTagsME.ANCIENT_FORESTS)) {
            poles = 3 + random.nextInt(3);
            whips = 4 + random.nextInt(3);
        } else if (biome.isIn(BiomeTagsME.YOUNG_TREES)) {
            poles = 4 + random.nextInt(3);
            whips = 2 + random.nextInt(3);
        } else {
            poles = 2 + random.nextInt(3);
            whips = 3 + random.nextInt(3);
        }

        boolean any = false;
        int chunkX = origin.getX() & ~15, chunkZ = origin.getZ() & ~15;
        for (int i = 0; i < poles + whips; i++) {
            boolean pole = i < poles;
            for (int t = 0; t < TRIES_PER_TREE; t++) {
                int x = chunkX + random.nextInt(16), z = chunkZ + random.nextInt(16);
                if (plant(world, context.getGenerator(), random, species, x, z, pole)) {
                    any = true;
                    break;
                }
            }
        }
        return any;
    }

    private static boolean plant(StructureWorldAccess world, ChunkGenerator generator, Random random, List<Species> species, int x, int z, boolean pole) {
        int groundTop = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, groundTop, z);
        BlockState ground = world.getBlockState(pos.down());
        if (!ground.isIn(BlockTags.DIRT) || !world.getBlockState(pos).isReplaceable()) return false;
        boolean shaded = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) > groundTop + CANOPY_CLEARANCE;

        float age = pole ? POLE_AGE_MIN + random.nextFloat() * (POLE_AGE_MAX - POLE_AGE_MIN)
                : WHIP_AGE_MIN + random.nextFloat() * (WHIP_AGE_MAX - WHIP_AGE_MIN);
        // under the canopy only a shade-tolerant one comes up; a species can't be younger than its own youngest age
        List<Species> fit = new ArrayList<>(species.size());
        for (Species s : species) {
            if ((!shaded || s.shadeTolerant()) && s.ageMin() <= age) fit.add(s);
        }
        if (fit.isEmpty()) return false;
        Species pick = fit.get(random.nextInt(fit.size()));
        // the wild youngest of a species is already ~10 tall, so the height is set outright
        int height = pole ? 6 + random.nextInt(9) : 2 + random.nextInt(4);
        Growth.forceAge(age);
        Growth.forceJuvenileHeight(height);
        try {
            return pick.feature().value().generate(world, generator, random, pos);
        } finally {
            Growth.forceAge(null);
            Growth.forceJuvenileHeight(null);
        }
    }

    // The biome's wild procedural trees (through random selectors too), less dead ones and structure trees; a species
    // whose youngest age is past a pole's would only come up full-grown, so it is left out
    private static List<Species> findSpecies(Biome biome) {
        Set<RegistryEntry<ConfiguredFeature<?, ?>>> seen = new LinkedHashSet<>();
        int vegetal = GenerationStep.Feature.VEGETAL_DECORATION.ordinal();
        var features = biome.getGenerationSettings().getFeatures();
        if (features.size() <= vegetal) return List.of();
        for (RegistryEntry<PlacedFeature> placed : features.get(vegetal)) collect(placed.value().feature(), seen, 0);
        List<Species> found = new ArrayList<>();
        for (RegistryEntry<ConfiguredFeature<?, ?>> entry : seen) {
            if (!(entry.value().config() instanceof TreeFeatureConfig tree) || !(tree.trunkPlacer instanceof ProceduralTreePlacer placer)) continue;
            if (placer.placedByStructure() || placer.growth().snag() || placer.growth().ageMin() > POLE_AGE_MAX) continue;
            String log = Registries.BLOCK.getId(tree.trunkProvider.get(Random.create(0), BlockPos.ORIGIN).getBlock()).getPath();
            if (log.contains("deadwood") || log.contains("rotten") || log.contains("scorched") || log.contains("dead_")) continue;
            found.add(new Species(entry, shadeTolerant(log), placer.growth().ageMin()));
        }
        return List.copyOf(found);
    }

    private static void collect(RegistryEntry<ConfiguredFeature<?, ?>> entry, Set<RegistryEntry<ConfiguredFeature<?, ?>>> seen, int depth) {
        if (depth > 3) return;
        FeatureConfig config = entry.value().config();
        if (config instanceof TreeFeatureConfig) seen.add(entry);
        else if (config instanceof RandomFeatureConfig random) {
            for (RandomFeatureEntry option : random.features) collect(option.feature.value().feature(), seen, depth + 1);
            collect(random.defaultFeature.value().feature(), seen, depth + 1);
        } else if (config instanceof SimpleRandomFeatureConfig simple) {
            for (RegistryEntry<PlacedFeature> option : simple.features) collect(option.value().feature(), seen, depth + 1);
        }
    }

    private static boolean shadeTolerant(String log) {
        for (String name : SHADE_TOLERANT) if (log.contains(name)) return true;
        return false;
    }
}
