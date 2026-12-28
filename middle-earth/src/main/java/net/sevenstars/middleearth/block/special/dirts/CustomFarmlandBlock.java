package net.sevenstars.middleearth.block.special.dirts;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.item.ItemPlacementContext;

public class CustomFarmlandBlock extends FarmlandBlock implements TurnsToSoil {

    private final Block target;

    public CustomFarmlandBlock(Settings settings, Block target) {
        super(settings);
        this.target = target;
    }

    @Override
    public Block getSoil() {
        return target;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return !this.getDefaultState().canPlaceAt(ctx.getWorld(), ctx.getBlockPos()) ? target.getDefaultState() : super.getPlacementState(ctx);
    }
}
