package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A leaf placed or broken changes which leaves are buried up to two blocks away (see LeafDepth): the blocks within two
// of it are marked for rebuild, and vanilla's own one-block margin on top covers the reach of the test
@Mixin(WorldRenderer.class)
public abstract class LeafDepthUpdateMixin {
    @Shadow
    public abstract void scheduleBlockRenders(int minX, int minY, int minZ, int maxX, int maxY, int maxZ);

    @Inject(method = "updateBlock", at = @At("TAIL"))
    private void middleearth$rebuildNearLeaves(BlockView world, BlockPos pos, BlockState oldState, BlockState newState, int flags, CallbackInfo ci) {
        // only a leaf appearing or going changes buried-ness: a leaf's own state changes (decay distance, persistent) don't,
        // and with Cutout Leaves off the rule isn't used
        if ((oldState.getBlock() instanceof LeavesBlock) == (newState.getBlock() instanceof LeavesBlock)) return;
        if (!MinecraftClient.getInstance().options.getCutoutLeaves().getValue()) return;
        scheduleBlockRenders(pos.getX() - 2, pos.getY() - 2, pos.getZ() - 2, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2);
    }
}
