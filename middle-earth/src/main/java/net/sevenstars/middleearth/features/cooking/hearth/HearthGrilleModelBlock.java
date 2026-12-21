package net.sevenstars.middleearth.features.cooking.hearth;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateManager;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock;

/** Never placed: only holds the grille's models for the coal forge renderer, open toward a joined partner. */
public class HearthGrilleModelBlock extends Block {
    public HearthGrilleModelBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(CoalForgeBlock.JOINED, CoalForgeBlock.Side.NONE));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CoalForgeBlock.JOINED);
    }
}
