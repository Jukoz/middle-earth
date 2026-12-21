package net.sevenstars.middleearth.features.water.ice;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.IceBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

/**
 * Ice that the weather froze on open water: vanilla ice in look and behaviour (slippery, melts by lamps, turns back to
 * water when broken), kept as its own block so the thaw only ever takes ice the cold made, never a builder's ice.
 */
public class SheetIceBlock extends IceBlock {
    public static final MapCodec<SheetIceBlock> CODEC = createCodec(SheetIceBlock::new);

    public SheetIceBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    public MapCodec<? extends IceBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(Items.ICE);
    }
}
