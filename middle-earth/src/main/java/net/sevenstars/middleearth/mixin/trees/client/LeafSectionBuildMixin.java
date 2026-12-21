package net.sevenstars.middleearth.mixin.trees.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.chunk.BlockBufferAllocatorStorage;
import net.minecraft.client.render.chunk.ChunkRendererRegion;
import net.minecraft.client.render.chunk.SectionBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.sevenstars.middleearth.client.trees.LeafDetail;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Tells LeafDetail which section and block are being meshed, and lets solid far leaves hide what is behind them.
// The section's Build is held in a shared local, so the per-block hooks skip the ThreadLocal lookup.
@Mixin(SectionBuilder.class)
public abstract class LeafSectionBuildMixin {
    @Inject(method = "build", at = @At("HEAD"))
    private void middleearth$beginLeafSection(ChunkSectionPos sectionPos, ChunkRendererRegion region, VertexSorter sorter,
                                             BlockBufferAllocatorStorage allocators, CallbackInfoReturnable<SectionBuilder.RenderData> cir,
                                             @Share("leafBuild") LocalRef<LeafDetail.Build> leafBuild) {
        leafBuild.set(LeafDetail.beginSection(sectionPos));
    }

    @Inject(method = "build", at = @At("RETURN"))
    private void middleearth$endLeafSection(ChunkSectionPos sectionPos, ChunkRendererRegion region, VertexSorter sorter,
                                           BlockBufferAllocatorStorage allocators, CallbackInfoReturnable<SectionBuilder.RenderData> cir) {
        LeafDetail.endSection();
    }

    // Per-block hooks are arg/value modifiers (no wrapper objects): the section builder runs them for every block
    private static final String GET_STATE = "Lnet/minecraft/client/render/chunk/ChunkRendererRegion;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/BlockState;";

    @ModifyArg(method = "build", at = @At(value = "INVOKE", target = GET_STATE))
    private BlockPos middleearth$noteLeafPos(BlockPos pos, @Share("leafBuild") LocalRef<LeafDetail.Build> leafBuild) {
        LeafDetail.atBlock(leafBuild.get(), pos);
        return pos;
    }

    @ModifyExpressionValue(method = "build", at = @At(value = "INVOKE", target = GET_STATE))
    private BlockState middleearth$noteLeafState(BlockState state, @Share("leafBuild") LocalRef<LeafDetail.Build> leafBuild) {
        LeafDetail.atState(leafBuild.get(), state);
        return state;
    }

    // the state is the one just read above (vanilla tests it straight after getBlockState)
    @ModifyExpressionValue(method = "build", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;isOpaqueFullCube()Z"))
    private boolean middleearth$farLeavesOcclude(boolean opaque, @Share("leafBuild") LocalRef<LeafDetail.Build> leafBuild) {
        if (opaque) return true;
        LeafDetail.Build build = leafBuild.get();
        return build != null && build.atLeaves() && LeafDetail.solid(build, build.block());
    }
}
