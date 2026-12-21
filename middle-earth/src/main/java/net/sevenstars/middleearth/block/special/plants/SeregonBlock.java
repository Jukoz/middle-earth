package net.sevenstars.middleearth.block.special.plants;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowerBlock;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

// Seregon, "blood of stone": a stonecrop that roots in stone and gravel as well as soil
public class SeregonBlock extends FlowerBlock {
    public static final MapCodec<SeregonBlock> CODEC = createCodec(SeregonBlock::new);

    public SeregonBlock(Settings settings) {
        super(StatusEffects.SATURATION, 0, settings);
    }

    @Override
    public MapCodec<? extends FlowerBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isIn(BlockTags.DIRT) || floor.isIn(BlockTags.BASE_STONE_OVERWORLD) || floor.isOf(Blocks.GRAVEL)
                || floor.isOf(Blocks.COBBLESTONE) || floor.isOf(Blocks.MOSSY_COBBLESTONE);
    }
}
