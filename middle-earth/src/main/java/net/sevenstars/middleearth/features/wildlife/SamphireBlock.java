package net.sevenstars.middleearth.features.wildlife;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

/** A salt-flat succulent: grows on sand, gravel and the shore soils as well as dirt. */
public class SamphireBlock extends PlantBlock {
    public static final MapCodec<SamphireBlock> CODEC = createCodec(SamphireBlock::new);

    public SamphireBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends PlantBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return ShoreBerryBushBlock.isShoreGround(floor);
    }
}
