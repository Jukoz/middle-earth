package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldView;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.enchantments.Chiseling;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.explosion.Explosion;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(Block.class)
public abstract class BlockMixin {
    @Unique private static final float RANDOM_FLYING_BLOCK = 0.34f;
    @Unique private static final float DISCARD_DISTANCE = 3;
    @Unique private static final float FORCE = 4;
    @Unique private static final float MAX_SPEED = 0.5f;
    @Unique private static final float VERTICAL_MULTIPLIER = 1.5f;

    @Shadow protected abstract Block asBlock();


    @Inject(at = @At("HEAD"), method = "onDestroyedByExplosion")
    private void onDestroyedByExplosion(ServerWorld world, BlockPos pos, Explosion explosion, CallbackInfo ci) {
        //TODO fix this
        //if(!explosion.shouldDestroy()) return;
        Block block = this.asBlock();

        if(explosion.getEntity() != null && explosion.getEntity().getType() == EntitiesME.FIRE_OF_ORTHANC) {
            if(block != Blocks.TNT && block != DecorativeBlockRegistryME.FIRE_OF_ORTHANC) {
                if(Math.random() < RANDOM_FLYING_BLOCK) {
                    float squaredDistance = (float) pos.getSquaredDistance(explosion.getPosition());
                    if(squaredDistance < explosion.getPower() / DISCARD_DISTANCE) return;

                    FallingBlockEntity fallingBlockEntity = FallingBlockEntity.spawnFromBlock(world, pos, block.getDefaultState());
                    fallingBlockEntity.dropItem = false;
                    fallingBlockEntity.setDestroyedOnLanding();
                    float factor = Math.min(MAX_SPEED, FORCE / squaredDistance);
                    Vec3d velocity = pos.toCenterPos().subtract(explosion.getPosition()).normalize()
                            .multiply(factor).add(0, VERTICAL_MULTIPLIER * factor, 0);
                    fallingBlockEntity.setVelocity(velocity);
                }
            }
        }
    }

    @Inject(method = "sideCoversSmallSquare", at = @At("RETURN"), cancellable = true)
    private static void sideCoversSmallSquare(WorldView world, BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
        BlockState blockState = world.getBlockState(pos);
        if(blockState.getBlock() == DecorativeBlockRegistryME.ROPE) cir.setReturnValue(true);
    }

    @WrapMethod(method = "getDroppedStacks(Lnet/minecraft/block/BlockState;Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/entity/BlockEntity;Lnet/minecraft/entity/Entity;Lnet/minecraft/item/ItemStack;)Ljava/util/List;")
    private static List<ItemStack> chiselDrops(BlockState state, ServerWorld world, BlockPos pos, @Nullable BlockEntity blockEntity, @Nullable Entity entity, ItemStack tool, Operation<List<ItemStack>> original) {
        if (EnchantmentsME.getLevel(world, EnchantmentsME.CHISELING, tool) > 0) {
            BlockState smooth = Chiseling.smooth(state);
            if (smooth != state) {
                List<ItemStack> drops = original.call(smooth, world, pos, blockEntity, entity, tool);
                Chiseling.applyFortune(world, tool, drops);
                return drops;
            }
        }
        return original.call(state, world, pos, blockEntity, entity, tool);
    }
}
