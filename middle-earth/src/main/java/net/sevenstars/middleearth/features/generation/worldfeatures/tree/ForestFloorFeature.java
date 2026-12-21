package net.sevenstars.middleearth.features.generation.worldfeatures.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.List;
import java.util.Optional;

/**
 * A forest's floor, laid after its trees so it can tell canopy from gaps. Each column's ground (grass or dirt) may
 * turn to one of the forest's floor blocks: shade and open ground have their own lists and coverage, and an entry can
 * be kept to steep ground or to hollows. Two slow noises keep the result in patches rather than speckle: one says
 * whether a spot is patched at all, the other which entry it gets. Leaf litter falls mostly under the canopy.
 * One pass over the chunk's 256 columns, reading only heightmaps and the ground block.
 */
public class ForestFloorFeature extends Feature<ForestFloorFeature.Config> {
    private static final int CANOPY_CLEARANCE = 3;
    private static final double COVER_SCALE = 7, PICK_SCALE = 11;

    public enum Where implements StringIdentifiable {
        ANY("any"), STEEP("steep"), HOLLOW("hollow");

        public static final Codec<Where> CODEC = StringIdentifiable.createCodec(Where::values);
        private final String name;

        Where(String name) {
            this.name = name;
        }

        @Override
        public String asString() {
            return name;
        }
    }

    public record Entry(BlockState state, int weight, Where where) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.fieldOf("state").forGetter(Entry::state),
                Codec.intRange(1, 100).fieldOf("weight").forGetter(Entry::weight),
                Where.CODEC.optionalFieldOf("where", Where.ANY).forGetter(Entry::where)
        ).apply(instance, Entry::new));

        public static Entry of(Block block, int weight) {
            return new Entry(block.getDefaultState(), weight, Where.ANY);
        }

        public static Entry steep(Block block, int weight) {
            return new Entry(block.getDefaultState(), weight, Where.STEEP);
        }

        public static Entry hollow(Block block, int weight) {
            return new Entry(block.getDefaultState(), weight, Where.HOLLOW);
        }
    }

    public record Config(List<Entry> shade, float shadeCover, List<Entry> open, float openCover,
                         Optional<BlockState> litter, float shadeLitter, float openLitter) implements FeatureConfig {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Entry.CODEC.listOf().fieldOf("shade").forGetter(Config::shade),
                Codec.floatRange(0f, 1f).fieldOf("shade_cover").forGetter(Config::shadeCover),
                Entry.CODEC.listOf().fieldOf("open").forGetter(Config::open),
                Codec.floatRange(0f, 1f).fieldOf("open_cover").forGetter(Config::openCover),
                BlockState.CODEC.optionalFieldOf("litter").forGetter(Config::litter),
                Codec.floatRange(0f, 1f).optionalFieldOf("shade_litter", 0f).forGetter(Config::shadeLitter),
                Codec.floatRange(0f, 1f).optionalFieldOf("open_litter", 0f).forGetter(Config::openLitter)
        ).apply(instance, Config::new));
    }

    public ForestFloorFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<Config> context) {
        StructureWorldAccess world = context.getWorld();
        Config config = context.getConfig();
        long seed = world.getSeed();
        int chunkX = context.getOrigin().getX() & ~15, chunkZ = context.getOrigin().getZ() & ~15;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        boolean changed = false;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = chunkX + dx, z = chunkZ + dz;
                int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
                pos.set(x, top - 1, z);
                BlockState ground = world.getBlockState(pos);
                if (!ground.isIn(BlockTags.DIRT) || ground.isOf(Blocks.MUD)) continue;
                boolean shaded = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) > top + CANOPY_CLEARANCE;

                List<Entry> entries = shaded ? config.shade() : config.open();
                float cover = shaded ? config.shadeCover() : config.openCover();
                if (!entries.isEmpty() && noise(seed, x / COVER_SCALE, z / COVER_SCALE, 1) < cover) {
                    Entry entry = pick(entries, noise(seed, x / PICK_SCALE, z / PICK_SCALE, 2), shape(world, x, z, top));
                    if (entry != null && !entry.state().equals(ground)) {
                        world.setBlockState(pos, entry.state(), Block.NOTIFY_LISTENERS);
                        changed = true;
                    }
                }

                float litterChance = shaded ? config.shadeLitter() : config.openLitter();
                if (config.litter().isPresent() && litterChance > 0 && hash(seed, x, z, 3) < litterChance) {
                    pos.set(x, top, z);
                    if (world.getBlockState(pos).isAir()) {
                        world.setBlockState(pos, config.litter().get(), Block.NOTIFY_LISTENERS);
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    // STEEP where the ground rises or falls 3+ blocks across the column's neighbours, HOLLOW where it sits 2+ below their mean
    private static Where shape(StructureWorldAccess world, int x, int z, int top) {
        int east = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x + 1, z), west = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x - 1, z);
        int south = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z + 1), north = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z - 1);
        if (Math.abs(east - west) + Math.abs(south - north) >= 3) return Where.STEEP;
        if ((east + west + south + north) / 4.0 - top >= 2) return Where.HOLLOW;
        return Where.ANY;
    }

    // Weighted pick by a [0,1) value among the entries allowed on this ground; null if none are
    private static Entry pick(List<Entry> entries, double value, Where here) {
        int total = 0;
        for (Entry entry : entries) if (entry.where() == Where.ANY || entry.where() == here) total += entry.weight();
        if (total == 0) return null;
        double target = value * total;
        for (Entry entry : entries) {
            if (entry.where() != Where.ANY && entry.where() != here) continue;
            target -= entry.weight();
            if (target < 0) return entry;
        }
        return null;
    }

    // Smooth value noise in [0,1), one lattice per salt
    private static double noise(long seed, double x, double z, int salt) {
        int x0 = MathHelper.floor(x), z0 = MathHelper.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(seed, x0, z0, salt), b = hash(seed, x0 + 1, z0, salt);
        double c = hash(seed, x0, z0 + 1, salt), d = hash(seed, x0 + 1, z0 + 1, salt);
        return MathHelper.lerp(fz, MathHelper.lerp(fx, a, b), MathHelper.lerp(fx, c, d));
    }

    private static double hash(long seed, int x, int z, int salt) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }
}
