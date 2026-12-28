package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.special.dirts.SoilBlock;
import net.sevenstars.middleearth.enchantments.FarmlandMarks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin extends Block {
    protected FarmlandBlockMixin(Settings settings) {
        super(settings);
    }

    // Drying out, trampling and a block on top all end here
    @Inject(method = "setToDirt", at = @At("HEAD"), cancellable = true)
    private static void keepLastingFarmland(Entity entity, BlockState state, World world, BlockPos pos, CallbackInfo ci) {
        // Dirt paths turn to dirt through the same code
        if (state.getBlock() instanceof FarmlandBlock && FarmlandMarks.isLasting(world, pos)) {
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method = "setToDirt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/Block;getDefaultState()Lnet/minecraft/block/BlockState;"))
    private static BlockState turnToOwnSoil(BlockState dirt, @Local(argsOnly = true) BlockState state) {
        return state.getBlock() instanceof SoilBlock block ? block.getSoil().getDefaultState() : dirt;
    }

    // Last, as a plant that grows can replace the farmland
    @Inject(method = "randomTick", at = @At("TAIL"))
    private void growPlantOnFertileFarmland(BlockState state, ServerWorld world, BlockPos pos, Random random, CallbackInfo ci) {
        FarmlandMarks.growPlantAbove(world, pos, random);
    }

    // Strict commands and structures can replace farmland without clearing its marks
    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!oldState.isOf(state.getBlock())) {
            FarmlandMarks.clear(world, pos);
        }
        super.onBlockAdded(state, world, pos, oldState, notify);
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        FarmlandMarks.clear(world, pos);
        super.onStateReplaced(state, world, pos, moved);
    }
}
