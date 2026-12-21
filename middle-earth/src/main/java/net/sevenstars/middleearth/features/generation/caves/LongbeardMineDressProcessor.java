package net.sevenstars.middleearth.features.generation.caves;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ConnectingBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.world.structure.RegionalStone;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.WorldView;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

// Lex's mine pieces dressed as a working Longbeard mine, after mine_shell has judged what stands: the local dwarven stone
// for the plain stone, spruce ladders, lit sconces, no webs or rubble, no logs lying about the floor and no fence left standing
// without a post to the roof (upright posts and the crossbeams overhead stay)
public final class LongbeardMineDressProcessor extends StructureProcessor {
    public static final MapCodec<LongbeardMineDressProcessor> CODEC = MapCodec.unit(new LongbeardMineDressProcessor());
    public static final StructureProcessorType<LongbeardMineDressProcessor> TYPE = () -> CODEC;
    private static final int MAX_POST = 12; // fence blocks followed up a post before giving up on it
    private static final int LOW_LOG = 2; // a sideways log this low in a piece lies on the floor
    private static final int TRIM_ONE_IN = 5; // floor cells laid as carved tiles

    private static final int ACCENT_ONE_IN = 8; // carved blocks given the family's richest stone

    // one dwarven stone family per mine: green tuff under Erebor, ironstone and hematite in the Iron Hills, izheraban elsewhere
    public record Family(String floor, String trim, String bricks, String carved, String accent, String stairs, String pillarWall, String carvedWall, String polished) {
        static final Family IZHERABAN = new Family("izheraban_tiles", "chiseled_izheraban_tiles", "izheraban_bricks", "chiseled_izheraban", "chiseled_izheraban",
                "izheraban_tile_stairs", "dolomite_pillar_wall", "chiseled_izheraban_wall", "polished_dolomite");
        static final Family GREEN_TUFF = new Family("green_tuff_tiles", "chiseled_green_tuff_tiles", "green_tuff_bricks", "chiseled_green_tuff", "chiseled_gilded_green_tuff",
                "green_tuff_tile_stairs", "green_tuff_pillar_wall", "chiseled_green_tuff_wall", "polished_green_tuff");
        static final Family IRONSTONE = new Family("ironstone_tiles", "chiseled_hematite_tiles", "ironstone_bricks", "chiseled_ironstone", "chiseled_hematite",
                "ironstone_tile_stairs", "ironstone_pillar_wall", "chiseled_hematite_wall", "polished_ironstone");

        private static final TagKey<Biome> IRON_HILLS = TagKey.of(RegistryKeys.BIOME, MiddleEarth.id("regional_stone/iron_hills"));

        public BlockState state(String name) {
            return Registries.BLOCK.get(MiddleEarth.id(name)).getDefaultState();
        }

        // by the biome the fortress was placed for (so the mine matches its halls), else the biome the piece stands in
        public static Family at(WorldView world, BlockPos pos) {
            RegistryEntry<Biome> biome = RegionalStone.placingBiome();
            if (biome == null) {
                if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) return IZHERABAN;
                biome = world.getBiome(pos);
            }
            if (biome.isIn(IRON_HILLS)) return IRONSTONE;
            if (biome.getKey().map(key -> key.getValue().getPath().startsWith("lonely_mountain")).orElse(false)) return GREEN_TUFF;
            return IZHERABAN;
        }
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PROCESSOR, MiddleEarth.id("longbeards_mine_dress"), TYPE);
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> reprocess(ServerWorldAccess world, BlockPos pos, BlockPos pivot, List<StructureTemplate.StructureBlockInfo> original,
                                                                List<StructureTemplate.StructureBlockInfo> current, StructurePlacementData data) {
        BlockPos probe = pos;
        if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
            for (StructureTemplate.StructureBlockInfo info : current) {
                if (world.isChunkLoaded(info.pos().getX() >> 4, info.pos().getZ() >> 4)) {
                    probe = info.pos();
                    break;
                }
            }
        }
        Family family = Family.at(world, probe);
        List<StructureTemplate.StructureBlockInfo> result = new ArrayList<>(current.size());
        for (StructureTemplate.StructureBlockInfo info : current) {
            BlockState state = dress(family, info.state(), info.pos(), info.pos().getY() - pos.getY());
            result.add(state == info.state() ? info : new StructureTemplate.StructureBlockInfo(info.pos(), state, info.nbt()));
        }
        return braceFences(world, result);
    }

    // A fence stays only as part of a post that reaches the roof (through more fence, a log or plank, or the rock); its rails
    // let go of whatever was taken away beside it, so no broken rack is left standing about the floor
    private static List<StructureTemplate.StructureBlockInfo> braceFences(ServerWorldAccess world, List<StructureTemplate.StructureBlockInfo> infos) {
        Map<Long, BlockState> cells = new HashMap<>();
        for (StructureTemplate.StructureBlockInfo info : infos) cells.put(info.pos().asLong(), info.state());
        List<StructureTemplate.StructureBlockInfo> result = new ArrayList<>(infos.size());
        for (StructureTemplate.StructureBlockInfo info : infos) {
            BlockState state = info.state();
            if (!(state.getBlock() instanceof FenceBlock)) {
                result.add(info);
                continue;
            }
            if (!braced(world, cells, info.pos())) {
                result.add(new StructureTemplate.StructureBlockInfo(info.pos(), Blocks.AIR.getDefaultState(), null));
                continue;
            }
            for (Direction side : Direction.Type.HORIZONTAL) {
                BooleanProperty rail = ConnectingBlock.FACING_PROPERTIES.get(side);
                if (state.contains(rail) && state.get(rail) && !solidAt(world, cells, info.pos().offset(side))) state = state.with(rail, false);
            }
            result.add(state == info.state() ? info : new StructureTemplate.StructureBlockInfo(info.pos(), state, info.nbt()));
        }
        return result;
    }

    private static boolean braced(ServerWorldAccess world, Map<Long, BlockState> cells, BlockPos fence) {
        BlockPos.Mutable up = fence.mutableCopy();
        for (int i = 0; i < MAX_POST; i++) {
            up.move(Direction.UP);
            BlockState above = cells.get(up.asLong());
            if (above == null) return world.isChunkLoaded(up.getX() >> 4, up.getZ() >> 4) && solid(world.getBlockState(up));
            if (above.isAir()) return false;
            if (!(above.getBlock() instanceof FenceBlock)) return true;
        }
        return false;
    }

    private static boolean solidAt(ServerWorldAccess world, Map<Long, BlockState> cells, BlockPos pos) {
        BlockState state = cells.get(pos.asLong());
        if (state != null) return solid(state);
        return !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4) || solid(world.getBlockState(pos));
    }

    private static boolean solid(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty();
    }

    private static BlockState dress(Family family, BlockState state, BlockPos at, int localY) {
        Block block = state.getBlock();
        if (block == Blocks.COBWEB) return Blocks.AIR.getDefaultState();
        if (block == Blocks.GRAVEL) return localY <= 0 ? family.state(family.floor()) : Blocks.AIR.getDefaultState();
        Identifier id = Registries.BLOCK.getId(block);
        if (id.getPath().equals("larch_log") && state.contains(Properties.AXIS) && state.get(Properties.AXIS) != Direction.Axis.Y
                && localY >= 1 && localY <= LOW_LOG) return Blocks.AIR.getDefaultState();
        if (state.contains(Properties.LIT) && id.getPath().contains("sconce")) state = state.with(Properties.LIT, true);
        int hash = (int) MathHelper.hashCode(at.getX(), at.getY(), at.getZ());
        String swap = switch (id.toString()) {
            case "minecraft:cobblestone" -> Math.floorMod(hash, TRIM_ONE_IN) == 0 ? family.trim() : family.floor();
            case "minecraft:mossy_cobblestone", "minecraft:stone_bricks", "minecraft:cracked_stone_bricks" -> family.bricks();
            case "minecraft:chiseled_stone_bricks" -> Math.floorMod(hash >> 8, ACCENT_ONE_IN) == 0 ? family.accent() : family.carved();
            case "minecraft:stone_brick_stairs" -> family.stairs();
            case "minecraft:stone_brick_wall" -> family.pillarWall();
            case "middle-earth:chiseled_stone_bricks_wall" -> family.carvedWall();
            case "minecraft:polished_andesite" -> family.polished();
            case "middle-earth:larch_ladder", "minecraft:ladder" -> "spruce_ladder";
            default -> null;
        };
        if (swap == null) return state;
        BlockState dressed = copy(state, family.state(swap));
        if (dressed.contains(Properties.BLOCK_FACE)) dressed = dressed.with(Properties.BLOCK_FACE, BlockFace.WALL);
        return dressed;
    }

    private static Block block(Identifier id) {
        return Registries.BLOCK.get(id);
    }

    // the properties both blocks have (facing, half, shape, waterlogging, wall sides) carried over
    private static BlockState copy(BlockState from, BlockState to) {
        for (Property<?> property : from.getProperties()) {
            if (to.contains(property)) to = with(to, property, from);
        }
        return to;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState to, Property<T> property, BlockState from) {
        return to.with(property, from.get(property));
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
