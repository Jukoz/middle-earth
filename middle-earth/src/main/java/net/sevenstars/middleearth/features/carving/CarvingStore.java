package net.sevenstars.middleearth.features.carving;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.item.SmithingHammerItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Where carvings live: a list per chunk, saved and synced to every player tracking the chunk. */
public final class CarvingStore {
    public static final AttachmentType<List<StoneCarving>> CARVINGS = AttachmentRegistry.create(MiddleEarth.id("stone_carvings"),
        builder -> builder.persistent(StoneCarving.CODEC.listOf()).syncWith(StoneCarving.LIST_PACKET_CODEC, AttachmentSyncPredicate.all()));

    public static final TagKey<Block> CARVABLE = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("carvable_stone"));
    public static final TagKey<Block> NOT_CARVABLE = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("not_carvable"));
    public static final TagKey<Item> CHISELS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("chisels"));

    private CarvingStore() {
    }

    public static void register() {
        // class load registers the attachment
    }

    /** Stone-like blocks (stone drum sound, mined by pickaxe) plus the carvable tag, minus ores and block entities. */
    public static boolean carvable(BlockState state) {
        if (state.isIn(NOT_CARVABLE) || state.hasBlockEntity()) return false;
        return state.isIn(CARVABLE) || state.getInstrument() == NoteBlockInstrument.BASEDRUM && state.isIn(BlockTags.PICKAXE_MINEABLE);
    }

    /** The block's single box (full cube, slab, vertical slab); null for shapes made of several boxes. */
    public static @Nullable Box box(BlockView world, BlockPos pos, BlockState state) {
        VoxelShape shape = state.getOutlineShape(world, pos);
        if (shape.isEmpty()) return null;
        List<Box> boxes = shape.getBoundingBoxes();
        return boxes.size() == 1 ? boxes.getFirst() : null;
    }

    public static boolean holdsTools(PlayerEntity player) {
        return player.getMainHandStack().getItem() instanceof SmithingHammerItem && player.getOffHandStack().isIn(CHISELS);
    }

    /** Text top on a side face points up; on floors it points the way the carver faced, on ceilings the other way. */
    public static Direction up(Direction face, Direction facing) {
        if (face == Direction.UP) return facing;
        if (face == Direction.DOWN) return facing.getOpposite();
        return Direction.UP;
    }

    public static List<StoneCarving> in(Chunk chunk) {
        return chunk.getAttachedOrElse(CARVINGS, List.of());
    }

    public static @Nullable StoneCarving get(World world, BlockPos pos, Direction face) {
        for (StoneCarving carving : in(world.getWorldChunk(pos))) {
            if (carving.at(pos, face)) return carving;
        }
        return null;
    }

    public static void put(World world, StoneCarving carving) {
        WorldChunk chunk = world.getWorldChunk(carving.pos());
        List<StoneCarving> list = new ArrayList<>(in(chunk));
        list.removeIf(c -> c.at(carving.pos(), carving.face()));
        list.add(carving);
        save(chunk, list);
    }

    public static boolean remove(World world, BlockPos pos, Direction face) {
        WorldChunk chunk = world.getWorldChunk(pos);
        List<StoneCarving> list = new ArrayList<>(in(chunk));
        if (!list.removeIf(c -> c.at(pos, face))) return false;
        save(chunk, list);
        return true;
    }

    /** Drops every carving on a block that is gone; called from the chunk whenever a block changes. */
    public static void removeAll(WorldChunk chunk, BlockPos pos) {
        List<StoneCarving> current = chunk.getAttached(CARVINGS);
        if (current == null) return;
        List<StoneCarving> list = new ArrayList<>(current);
        if (list.removeIf(c -> c.pos().equals(pos))) save(chunk, list);
    }

    private static void save(WorldChunk chunk, List<StoneCarving> list) {
        chunk.setAttached(CARVINGS, list.isEmpty() ? null : List.copyOf(list));
        chunk.markNeedsSaving();
    }
}
