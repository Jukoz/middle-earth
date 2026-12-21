package net.sevenstars.middleearth.block.special.skull;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

// the old skull's placement and rotation, drawn with the orc skull model
public class OrcSkullBlock extends OldSkullBlock {
    public OrcSkullBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(OrcSkullBlock::new);
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new OrcSkullBlockEntity(pos, state);
    }
}
