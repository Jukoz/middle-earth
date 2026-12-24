package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Added to the GL command encoder: draws many index ranges of one vertex buffer in a single
 * glMultiDrawElementsBaseVertex, with one ChunkSection uniform for all of them. counts, baseVertices and offsets are
 * native arrays (int, int, pointer) of drawCount entries. lightRow is the region's RegionLightTable row, or -1.
 */
@Environment(EnvType.CLIENT)
public interface SectionMultiDrawer {
    void middleearth$multiDraw(RenderPass pass, GpuBuffer vertices, GpuBuffer indices, VertexFormat.IndexType indexType,
                               GpuBufferSlice section, long counts, long baseVertices, long offsets, int drawCount, int lightRow);
}
