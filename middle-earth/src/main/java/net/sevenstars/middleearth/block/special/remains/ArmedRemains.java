package net.sevenstars.middleearth.block.special.remains;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.block.special.SkeletonBlock;
import net.sevenstars.middleearth.block.special.skull.OldSkullBlock;
import net.sevenstars.middleearth.block.special.skull.OrcSkullBlock;
import org.jetbrains.annotations.Nullable;

/**
 * For worldgen: places skeletons and skulls wearing gear rolled from a remains site's loot tables
 * (data/&lt;namespace&gt;/loot_table/remains/&lt;site&gt;/head|chest|prop|pouch.json). Each skull, the chest and each prop
 * slot roll on their own when the block is first sent to a player.
 */
public final class ArmedRemains {
    public static final Identifier DWARF_MINE = site("dwarf_mine");
    public static final Identifier ORC_CAMP = site("orc_camp");
    public static final Identifier MORIA = site("moria");
    public static final Identifier OLD_BATTLEFIELD = site("old_battlefield");
    public static final Identifier DESERT_WANDERER = site("desert_wanderer");

    private ArmedRemains() {}

    public static Identifier site(String name) {
        return MiddleEarth.id("remains/" + name);
    }

    /** Features and structure pieces: sets the block and leaves the site on its block entity. */
    public static boolean place(WorldAccess world, BlockPos pos, BlockState state, Identifier site, Random random) {
        if (!world.setBlockState(pos, state, Block.NOTIFY_LISTENERS)) return false;
        if (world.getBlockEntity(pos) instanceof RemainsBlockEntity remains) remains.setSite(site, random.nextLong());
        return true;
    }

    /**
     * Generators that write block states straight into a chunk that is not live yet: call this for a remains block
     * set (or about to be set) at {@code pos}, and its block entity is made from it when the chunk loads.
     */
    public static void mark(Chunk chunk, BlockPos pos, BlockState state, Identifier site, long seed) {
        BlockEntityType<?> type = typeOf(state);
        if (type == null) return;
        NbtCompound nbt = new NbtCompound();
        nbt.putString("id", String.valueOf(BlockEntityType.getId(type)));
        nbt.putInt("x", pos.getX());
        nbt.putInt("y", pos.getY());
        nbt.putInt("z", pos.getZ());
        nbt.putString("RemainsSite", site.toString());
        nbt.putLong("RemainsSeed", seed);
        chunk.addPendingBlockEntityNbt(nbt);
    }

    private static @Nullable BlockEntityType<?> typeOf(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof SkeletonBlock) return BlockEntityRegistryME.SKELETON;
        if (block instanceof OrcSkullBlock) return BlockEntityRegistryME.ORC_SKULL;
        if (block instanceof OldSkullBlock) return BlockEntityRegistryME.OLD_SKULL;
        return null;
    }
}
