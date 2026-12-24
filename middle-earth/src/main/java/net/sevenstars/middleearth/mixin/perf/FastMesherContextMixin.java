package net.sevenstars.middleearth.mixin.perf;

import net.fabricmc.fabric.impl.client.indigo.renderer.render.AbstractTerrainRenderContext;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.BlockRenderInfo;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.LightDataProvider;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.TerrainRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.client.render.FastMesher;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

// Indigo's per-block terrain entry: plain-model blocks are meshed by FastMesher, everything else falls through to Indigo
@Mixin(value = TerrainRenderContext.class, remap = false)
public abstract class FastMesherContextMixin extends AbstractTerrainRenderContext implements FastMesher.Context {
    @Shadow private MatrixStack matrixStack;
    @Shadow private Random random;
    @Shadow private Function<BlockRenderLayer, BufferBuilder> bufferFunc;

    @Unique private FastMesher.Scratch middleearth$scratch;
    @Unique private boolean middleearth$indigoOnly;

    @Inject(method = "bufferModel", at = @At("HEAD"), cancellable = true)
    private void middleearth$fastMesh(BlockStateModel model, BlockState state, BlockPos pos, CallbackInfo ci) {
        if (middleearth$indigoOnly || !FastMesher.candidate(model)) return;
        // the fast path writes section-local positions itself, so it only runs with nothing else on the stack
        if ((matrixStack.peek().getPositionMatrix().properties() & Matrix4fc.PROPERTY_IDENTITY) == 0) return;
        FastMesher.Scratch scratch = middleearth$scratch;
        if (scratch == null) scratch = middleearth$scratch = new FastMesher.Scratch();
        if (FastMesher.mesh(this, scratch, model, state, pos)) ci.cancel();
    }

    @Override
    public BlockRenderInfo middleearth$info() {
        return blockInfo;
    }

    @Override
    public LightDataProvider middleearth$light() {
        return lightDataProvider;
    }

    @Override
    public Random middleearth$random() {
        return random;
    }

    @Override
    public Function<BlockRenderLayer, BufferBuilder> middleearth$buffers() {
        return bufferFunc;
    }

    @Override
    public void middleearth$setBuffers(Function<BlockRenderLayer, BufferBuilder> buffers) {
        bufferFunc = buffers;
    }

    @Override
    public void middleearth$indigo(BlockStateModel model, BlockState state, BlockPos pos) {
        middleearth$indigoOnly = true;
        try {
            ((TerrainRenderContext) (Object) this).bufferModel(model, state, pos);
        } finally {
            middleearth$indigoOnly = false;
        }
    }
}
