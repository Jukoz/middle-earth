package net.sevenstars.middleearth.mixin.perf;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.CompiledShaderPipeline;
import net.minecraft.client.gl.GlBackend;
import net.minecraft.client.gl.GlCommandEncoder;
import net.minecraft.client.gl.GlGpuBuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.RenderPassImpl;
import net.sevenstars.middleearth.client.render.RegionLightTable;
import net.sevenstars.middleearth.client.render.SectionMultiDrawer;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL32C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Collection;
import java.util.List;

// Batched terrain draws: one region's section ranges in one multi-draw call. The pass is set up as for any draw (pipeline,
// textures, shared uniforms), then the region's ChunkSection range is bound and every range drawn at once.
@Mixin(GlCommandEncoder.class)
public abstract class SectionMultiDrawMixin implements SectionMultiDrawer {
    @Unique
    private static final List<String> MIDDLEEARTH$SKIP = List.of("ChunkSection");

    @Shadow @Final private GlBackend backend;

    @Shadow
    private boolean setupRenderPass(RenderPassImpl pass, Collection<String> validationSkippedUniforms) {
        throw new AssertionError();
    }

    @Override
    public void middleearth$multiDraw(RenderPass pass, GpuBuffer vertices, GpuBuffer indices, VertexFormat.IndexType indexType,
                                      GpuBufferSlice section, long counts, long baseVertices, long offsets, int drawCount, int lightRow) {
        if (drawCount <= 0) return;
        RenderPassImpl impl = (RenderPassImpl) pass;
        pass.setVertexBuffer(0, vertices);
        pass.setIndexBuffer(indices, indexType);
        if (!setupRenderPass(impl, MIDDLEEARTH$SKIP)) return;
        CompiledShaderPipeline pipeline = ((RenderPassPipelineAccessor) impl).middleearth$pipeline();
        if (pipeline.program().getUniform("ChunkSection") instanceof GlUniform.UniformBuffer block) {
            GL32C.glBindBufferRange(GL31C.GL_UNIFORM_BUFFER, block.blockBinding(), ((GlGpuBufferAccessor) section.buffer()).middleearth$id(),
                    section.offset(), section.length());
        }
        backend.getVertexBufferManager().setupBuffer(pipeline.info().getVertexFormat(), (GlGpuBuffer) vertices);
        GlStateManager._glBindBuffer(GL32C.GL_ELEMENT_ARRAY_BUFFER, ((GlGpuBufferAccessor) indices).middleearth$id());
        var program = pipeline.program();
        boolean bricks = RegionLightTable.ENABLED && RegionLightTable.apply(program, lightRow);
        GL32C.nglMultiDrawElementsBaseVertex(GlConst.toGl(pipeline.info().getVertexFormatMode()), counts, GlConst.toGl(indexType),
                offsets, drawCount, baseVertices);
        if (bricks && lightRow >= 0) RegionLightTable.clear(program);
    }
}
