package net.sevenstars.middleearth.block.special.ruintraps;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

// Ceiling brickwork split by cracks. One block of each patch is the keystone: it watches the floor below and brings the
// patch down when a player walks under it (see CrackedCeilingBlockEntity). The rest only fall with it
public class CrackedCeilingBlock extends BlockWithEntity {
    public static final MapCodec<CrackedCeilingBlock> CODEC = createCodec(CrackedCeilingBlock::new);
    public static final BooleanProperty KEYSTONE = BooleanProperty.of("keystone");

    public CrackedCeilingBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(KEYSTONE, false));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(KEYSTONE);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(KEYSTONE) ? new CrackedCeilingBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient() || !state.get(KEYSTONE)) return null;
        return validateTicker(type, RuinTrapBlocks.CRACKED_CEILING_ENTITY, CrackedCeilingBlockEntity::tick);
    }
}
