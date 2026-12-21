package net.sevenstars.middleearth.block.special.ruintraps;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

// Gravel or sand that has been brushed out and lies loose. Left alone long enough it silts up into a dig spot again
// (see DisturbedBlockEntity)
public class DisturbedBlock extends BlockWithEntity {
    public static final MapCodec<DisturbedBlock> CODEC = createCodec(DisturbedBlock::new);

    public DisturbedBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    Block buried() {
        return this == RuinTrapBlocks.DISTURBED_SAND ? RuinTrapBlocks.BURIED_SAND : RuinTrapBlocks.BURIED_GRAVEL;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new DisturbedBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient() ? null : validateTicker(type, RuinTrapBlocks.DISTURBED_ENTITY, DisturbedBlockEntity::tick);
    }
}
