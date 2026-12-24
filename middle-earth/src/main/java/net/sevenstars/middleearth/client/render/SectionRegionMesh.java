package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.chunk.SectionBuilder;
import net.minecraft.util.math.ChunkSectionPos;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

/**
 * Finishes a freshly built section's opaque meshes for batched drawing, on the builder thread. Each quad is sorted
 * into its facing group (by its true winding, not the stored normal), and every position is moved from section- to
 * region-relative, so all sections of a region share one draw origin. With compact terrain on, the mesh is then packed
 * into CompactTerrain's 16-byte format in the same memory, unless a vertex doesn't fit. Translucent and tripwire meshes
 * stay as built.
 */
@Environment(EnvType.CLIENT)
public final class SectionRegionMesh {
    private static final VertexFormat FORMAT = VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL;
    private static final int STRIDE = FORMAT.getVertexSize();
    private static final int POS = FORMAT.getOffset(VertexFormatElement.POSITION);
    private static final int QUAD = STRIDE * 4;

    private static final class Scratch {
        long address;
        long bytes;
        byte[] group = new byte[0];
    }

    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    private SectionRegionMesh() {
    }

    public static void finish(SectionBuilder.RenderData data, ChunkSectionPos pos) {
        if (!SectionDraws.active()) return;
        int sx = pos.getSectionX() & (SectionDraws.REGION_X - 1);
        int sy = pos.getSectionY() & (SectionDraws.REGION_Y - 1);
        int sz = pos.getSectionZ() & (SectionDraws.REGION_Z - 1);
        finish(data.buffers.get(BlockRenderLayer.SOLID), sx, sy, sz);
        finish(data.buffers.get(BlockRenderLayer.CUTOUT), sx, sy, sz);
    }

    private static void finish(BuiltBuffer built, int sx, int sy, int sz) {
        if (built == null) return;
        BuiltBuffer.DrawParameters p = built.getDrawParameters();
        if (p.format() != FORMAT || p.mode() != VertexFormat.DrawMode.QUADS || p.vertexCount() % 4 != 0) return;
        ByteBuffer buffer = built.getBuffer();
        int quads = p.vertexCount() / 4;
        if (quads == 0 || buffer.remaining() < (long) quads * QUAD) return;
        long base = MemoryUtil.memAddress(buffer);
        Scratch s = SCRATCH.get();
        if (s.group.length < quads) s.group = new byte[Math.max(quads, s.group.length * 2)];

        MeshGroups groups = new MeshGroups();
        float[] planes = groups.planes;
        for (int g = 0; g < MeshGroups.COUNT; g++) planes[g] = isPositive(g) ? Float.MAX_VALUE : -Float.MAX_VALUE;
        for (int q = 0; q < quads; q++) {
            long v = base + (long) q * QUAD + POS;
            float x0 = MemoryUtil.memGetFloat(v), y0 = MemoryUtil.memGetFloat(v + 4), z0 = MemoryUtil.memGetFloat(v + 8);
            float x1 = MemoryUtil.memGetFloat(v + STRIDE), y1 = MemoryUtil.memGetFloat(v + STRIDE + 4), z1 = MemoryUtil.memGetFloat(v + STRIDE + 8);
            float x2 = MemoryUtil.memGetFloat(v + 2L * STRIDE), y2 = MemoryUtil.memGetFloat(v + 2L * STRIDE + 4), z2 = MemoryUtil.memGetFloat(v + 2L * STRIDE + 8);
            float x3 = MemoryUtil.memGetFloat(v + 3L * STRIDE), y3 = MemoryUtil.memGetFloat(v + 3L * STRIDE + 4), z3 = MemoryUtil.memGetFloat(v + 3L * STRIDE + 8);
            // the diagonals' cross product points out of the side the quad is drawn from (counter-clockwise winding)
            float ax = x2 - x0, ay = y2 - y0, az = z2 - z0;
            float bx = x3 - x1, by = y3 - y1, bz = z3 - z1;
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            int g = MeshGroups.UNALIGNED;
            if (len > 1e-9f) {
                float limit = 0.9999f * len;
                if (ny > limit) g = MeshGroups.UP;
                else if (-ny > limit) g = MeshGroups.DOWN;
                else if (nx > limit) g = MeshGroups.EAST;
                else if (-nx > limit) g = MeshGroups.WEST;
                else if (nz > limit) g = MeshGroups.SOUTH;
                else if (-nz > limit) g = MeshGroups.NORTH;
            }
            switch (g) {
                case MeshGroups.UP -> planes[g] = Math.min(planes[g], min4(y0, y1, y2, y3));
                case MeshGroups.DOWN -> planes[g] = Math.max(planes[g], max4(y0, y1, y2, y3));
                case MeshGroups.EAST -> planes[g] = Math.min(planes[g], min4(x0, x1, x2, x3));
                case MeshGroups.WEST -> planes[g] = Math.max(planes[g], max4(x0, x1, x2, x3));
                case MeshGroups.SOUTH -> planes[g] = Math.min(planes[g], min4(z0, z1, z2, z3));
                case MeshGroups.NORTH -> planes[g] = Math.max(planes[g], max4(z0, z1, z2, z3));
                default -> {
                }
            }
            s.group[q] = (byte) g;
            groups.quads[g]++;
        }

        // stable sort by group through the scratch copy, then pack it, or shift every position into the region
        long bytes = (long) quads * QUAD;
        if (s.bytes < bytes) {
            if (s.address != 0) MemoryUtil.nmemFree(s.address);
            s.bytes = Math.max(bytes, s.bytes * 2);
            s.address = MemoryUtil.nmemAlloc(s.bytes);
        }
        int[] next = new int[MeshGroups.COUNT];
        for (int g = 1; g < MeshGroups.COUNT; g++) next[g] = next[g - 1] + groups.quads[g - 1];
        for (int q = 0; q < quads; q++) {
            int to = next[s.group[q]]++;
            MemoryUtil.memCopy(base + (long) q * QUAD, s.address + (long) to * QUAD, QUAD);
        }
        int vertices = quads * 4;
        if (CompactTerrain.active() && CompactTerrain.pack(s.address, base, vertices, sx, sy, sz)) {
            ((CompactTerrain.Shrink) (Object) built).middleearth$shrink(vertices * CompactTerrain.STRIDE);
            groups.compact = true;
            ((MeshGroups.Holder) (Object) built).middleearth$setGroups(groups);
            return;
        }
        MemoryUtil.memCopy(s.address, base, bytes);
        float dx = sx * 16f, dy = sy * 16f, dz = sz * 16f;
        for (int i = 0; i < vertices; i++) {
            long v = base + (long) i * STRIDE + POS;
            MemoryUtil.memPutFloat(v, MemoryUtil.memGetFloat(v) + dx);
            MemoryUtil.memPutFloat(v + 4, MemoryUtil.memGetFloat(v + 4) + dy);
            MemoryUtil.memPutFloat(v + 8, MemoryUtil.memGetFloat(v + 8) + dz);
        }
        ((MeshGroups.Holder) (Object) built).middleearth$setGroups(groups);
    }

    private static boolean isPositive(int g) {
        return g == MeshGroups.UP || g == MeshGroups.EAST || g == MeshGroups.SOUTH;
    }

    private static float min4(float a, float b, float c, float d) {
        return Math.min(Math.min(a, b), Math.min(c, d));
    }

    private static float max4(float a, float b, float c, float d) {
        return Math.max(Math.max(a, b), Math.max(c, d));
    }
}
