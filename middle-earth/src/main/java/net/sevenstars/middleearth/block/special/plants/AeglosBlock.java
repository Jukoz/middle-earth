package net.sevenstars.middleearth.block.special.plants;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCollisionHandler;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

// Aeglos, "snow-thorn": a two-block gorse thicket white with blossom that scratches whatever pushes through it
public class AeglosBlock extends TallPlantBlock {
    public static final MapCodec<AeglosBlock> CODEC = createCodec(AeglosBlock::new);

    public AeglosBlock(Settings settings) {
        super(settings);
    }

    @Override
    public MapCodec<? extends TallPlantBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, EntityCollisionHandler handler, boolean bl) {
        if (!(entity instanceof LivingEntity) || entity.getType() == EntityType.BEE) return;
        entity.slowMovement(state, new Vec3d(0.8, 0.75, 0.8));
        if (world instanceof ServerWorld serverWorld) {
            Vec3d moved = entity.isControlledByPlayer() ? entity.getMovement() : entity.getLastRenderPos().subtract(entity.getEntityPos());
            if (Math.abs(moved.getX()) >= 0.003 || Math.abs(moved.getZ()) >= 0.003) {
                entity.damage(serverWorld, world.getDamageSources().sweetBerryBush(), 1.0F);
            }
        }
    }
}
