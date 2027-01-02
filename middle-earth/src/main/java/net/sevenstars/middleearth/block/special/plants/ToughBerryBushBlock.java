package net.sevenstars.middleearth.block.special.plants;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCollisionHandler;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.item.ItemConvertible;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.EntitiesME;

import java.util.function.Supplier;

public class ToughBerryBushBlock extends BerryBushBlock {
    public ToughBerryBushBlock(Supplier<ItemConvertible> berries, Settings settings) {
        super(berries, settings);
    }

    // Forodwaith has no soil, only snow
    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return super.canPlantOnTop(floor, world, pos) || floor.isOf(Blocks.SNOW_BLOCK);
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }

    @Override
    protected boolean catches(Entity entity) {
        return entity.getType() != EntitiesME.WARG && super.catches(entity);
    }

    @Override
    protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, EntityCollisionHandler handler, boolean bl) {
        super.onEntityCollision(state, world, pos, entity, handler, bl);
        if (world instanceof ServerWorld serverWorld && state.get(AGE) != 0 && this.catches(entity)) {
            Vec3d movement = entity.isControlledByPlayer() ? entity.getMovement() : entity.getLastRenderPos().subtract(entity.getEntityPos());
            if (Math.abs(movement.getX()) >= 0.003f || Math.abs(movement.getZ()) >= 0.003f) {
                entity.damage(serverWorld, world.getDamageSources().sweetBerryBush(), 1.0F);
            }
        }
    }
}
