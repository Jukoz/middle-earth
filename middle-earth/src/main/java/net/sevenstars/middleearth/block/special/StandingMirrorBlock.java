package net.sevenstars.middleearth.block.special;

import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.special.statues.StatueBlock;
import net.sevenstars.middleearth.item.items.GroomingKitItem;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

/**
 * A two-block standing mirror of silvered glass in a wooden frame. Using it opens the customisation screen for any
 * race. The glass is a plain texture with no live reflection, so it costs nothing to draw.
 */
public class StandingMirrorBlock extends StatueBlock {
    private static final VoxelShape ALONG_X = net.minecraft.block.Block.createCuboidShape(1, 0, 6, 15, 16, 10);
    private static final VoxelShape ALONG_Z = net.minecraft.block.Block.createCuboidShape(6, 0, 1, 10, 16, 15);

    public StandingMirrorBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            Race race = PlayerDataService.getPlayerRace(serverPlayer, serverPlayer.getEntityWorld());
            if (race != null) {
                GroomingKitItem.openFor(serverPlayer, race);
                return ActionResult.SUCCESS;
            }
        }
        return ActionResult.PASS;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(HORIZONTAL_FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
    }
}
