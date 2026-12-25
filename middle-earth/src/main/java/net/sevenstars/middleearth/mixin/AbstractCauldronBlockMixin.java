package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.AbstractCauldronBlock;
import net.minecraft.fluid.Fluid;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.special.pointedBlocks.PointedStoneBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Vanilla only looks for pointed dripstone above a cauldron
@Mixin(AbstractCauldronBlock.class)
public class AbstractCauldronBlockMixin {

    @WrapOperation(method = "scheduledTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/PointedDripstoneBlock;getDripPos(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/BlockPos;"))
    private BlockPos findPointedStone(World world, BlockPos pos, Operation<BlockPos> original) {
        BlockPos tip = original.call(world, pos);
        return tip == null ? PointedStoneBlock.getDripPos(world, pos) : tip;
    }

    @WrapOperation(method = "scheduledTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/PointedDripstoneBlock;getDripFluid(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/fluid/Fluid;"))
    private Fluid getPointedStoneFluid(ServerWorld world, BlockPos tip, Operation<Fluid> original) {
        if (world.getBlockState(tip).getBlock() instanceof PointedStoneBlock stone) return stone.getTipFluid(world, tip);
        return original.call(world, tip);
    }
}
