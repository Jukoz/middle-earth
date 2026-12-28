package net.sevenstars.middleearth.block.special.dirts;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DirtPathBlock;
import net.minecraft.item.ItemPlacementContext;

public class CustomPathBlock extends DirtPathBlock implements TurnsToSoil {

    private final Block target;

    public CustomPathBlock(Settings settings, Block target) {
        super(settings);
        this.target = target;
    }

    @Override
    public Block getSoil() {
        return target;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return !this.getDefaultState().canPlaceAt(ctx.getWorld(), ctx.getBlockPos()) ? Block.pushEntitiesUpBeforeBlockChange(this.getDefaultState(), target.getDefaultState(), ctx.getWorld(), ctx.getBlockPos()) : super.getPlacementState(ctx);
    }
}
