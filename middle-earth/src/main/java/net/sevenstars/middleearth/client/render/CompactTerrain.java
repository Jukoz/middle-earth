package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gl.UniformType;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.settings.OptionsFile;
import org.lwjgl.system.MemoryUtil;

import java.util.concurrent.atomic.LongAdder;

/**
 * Opaque terrain packed into 16 bytes a vertex instead of vanilla's 32, drawn by its own vertex shader
 * (me_terrain_compact.vsh) in front of the vanilla terrain fragment shader. Only region-relative solid and cutout
 * meshes are packed; a section with any vertex the format can't hold stays in the block format and is drawn as before.
 *
 * One uvec4 a vertex:
 *   x: position x (16 bits) | position z (16) — section-local, (p + 8) * 2048
 *   y: position y (15) — (p + 8) * 1024 | section within the region (8: x 3, z 3, y 2) | face * 3 + sway (5) | light bits 8-11
 *   z: red | green | blue | light bits 0-7 — light is block / 4 (6 bits) | sky / 4 (6), rounded
 *   w: texture u (16) | v (16) — times 32768, exact for every texel and half-texel on atlases up to 16384
 * The face is the stored normal's main axis in Direction order, or 6 for cross-shaped plants; sway is 0 none, 1 half,
 * 2 full, read from the model's marks the same way terrain.vsh reads them.
 * Positions round to 1/4096 of a block across and 1/2048 up; a mesh with a vertex just off a pixel line, where that
 * rounding could close the gap between a face and an overlay, stays in the block format. The section bits assume
 * SectionDraws' 8 x 4 x 8 regions, as me_terrain_compact.vsh and me_shadow_caster_compact.vsh do.
 */
@Environment(EnvType.CLIENT)
public final class CompactTerrain {
    public static final VertexFormatElement ELEMENT = VertexFormatElement.register(freeElementId(), 0,
            VertexFormatElement.Type.UINT, VertexFormatElement.Usage.GENERIC, 4);
    public static final VertexFormat FORMAT = VertexFormat.builder().add("Packed", ELEMENT).build();
    public static final int STRIDE = FORMAT.getVertexSize();

    private static final boolean OVERDRAW_VIEW = Boolean.getBoolean("middleearth.overdrawView");
    public static final RenderPipeline SOLID = pipeline("compact_solid_terrain", false);
    public static final RenderPipeline CUTOUT = pipeline("compact_cutout_terrain", true);

    private static final boolean ACTIVE = SectionDraws.active()
            && OptionsFile.engineSwitch(FabricLoader.getInstance().getGameDir(), "compactVertices", "compact");

    private static final LongAdder PACKED = new LongAdder();
    private static final LongAdder KEPT = new LongAdder();
    private static final LongAdder PACKED_VERTICES = new LongAdder();
    private static final LongAdder KEPT_VERTICES = new LongAdder();

    // offsets in the 32-byte block format
    private static final int SRC_STRIDE = 32, COLOR = 12, UV = 16, LIGHT = 24, NORMAL = 28;

    static {
        if (SectionDraws.REGION_X != 8 || SectionDraws.REGION_Y != 4 || SectionDraws.REGION_Z != 8)
            throw new IllegalStateException("Compact terrain packs sections for 8 x 4 x 8 regions");
    }

    private CompactTerrain() {
    }

    private static int freeElementId() {
        for (int id = 31; id > 7; id--) if (VertexFormatElement.byId(id) == null) return id;
        throw new IllegalStateException("No free vertex element id for compact terrain");
    }

    private static RenderPipeline pipeline(String name, boolean cutout) {
        RenderPipeline.Builder b = RenderPipeline.builder()
                .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/" + name))
                .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_terrain_compact"))
                .withFragmentShader(Identifier.ofVanilla("core/terrain"))
                .withUniform("Fog", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withUniform("ChunkSection", UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                .withSampler("Sampler2")
                .withVertexFormat(FORMAT, VertexFormat.DrawMode.QUADS);
        if (cutout) b.withShaderDefine("ALPHA_CUTOUT", 0.5f);
        // developer view: each fragment shaded adds a little warmth, so pixels shaded many times over glow
        if (OVERDRAW_VIEW) b.withShaderDefine("ME_OVERDRAW").withBlend(BlendFunction.ADDITIVE);
        return b.build();
    }

    /** Fixed for the session; needs the batched region draws. Any thread. */
    public static boolean active() {
        return ACTIVE;
    }

    /** Lets a built buffer hand its upload only the packed front of its memory. */
    public interface Shrink {
        void middleearth$shrink(int bytes);
    }

    /** The allocator view a built buffer wraps; its length can be cut down once. */
    public interface Resizable {
        void middleearth$resize(int bytes);
    }

    /** Debug-screen line, or null when compact terrain is off or nothing was built yet. */
    public static String line() {
        if (!ACTIVE) return null;
        long packed = PACKED.sum(), all = packed + KEPT.sum();
        if (all == 0) return null;
        long pv = PACKED_VERTICES.sum(), av = pv + KEPT_VERTICES.sum();
        return "ME compact terrain: " + packed * 100 / all + "% of meshes, " + (av == 0 ? 0 : pv * 100 / av) + "% of vertices ("
                + pv / 1000 + "k of " + av / 1000 + "k)";
    }

    public static RenderPipeline pipeline(BlockRenderLayer layer) {
        return layer == BlockRenderLayer.CUTOUT ? CUTOUT : SOLID;
    }

    /**
     * Packs section-local block-format vertices from src into dst (which may be src itself: each vertex is read whole
     * before its smaller replacement is written). False, with dst partly written, when any vertex doesn't fit.
     */
    static boolean pack(long src, long dst, int vertices, int sectionX, int sectionY, int sectionZ) {
        if (sectionX < 0 || sectionX >= SectionDraws.REGION_X || sectionY < 0 || sectionY >= SectionDraws.REGION_Y
                || sectionZ < 0 || sectionZ >= SectionDraws.REGION_Z) {
            KEPT.increment();
            KEPT_VERTICES.add(vertices);
            return false;
        }
        boolean packed = packVertices(src, dst, vertices, sectionX, sectionY, sectionZ);
        (packed ? PACKED : KEPT).increment();
        (packed ? PACKED_VERTICES : KEPT_VERTICES).add(vertices);
        return packed;
    }

    // a vertex just off a pixel line (a decal or overlay nudged off a face) would round onto it and z-fight
    private static boolean nearGrid(float c) {
        float r = Math.abs(c * 16f - Math.round(c * 16f)) / 16f;
        return r > 1e-5f && r < 0.002f;
    }

    private static boolean packVertices(long src, long dst, int vertices, int sectionX, int sectionY, int sectionZ) {
        int section = sectionX | sectionZ << 3 | sectionY << 6;
        for (int i = 0; i < vertices; i++) {
            long v = src + (long) i * SRC_STRIDE;
            float x = MemoryUtil.memGetFloat(v), y = MemoryUtil.memGetFloat(v + 4), z = MemoryUtil.memGetFloat(v + 8);
            if (nearGrid(x) || nearGrid(y) || nearGrid(z)) return false;
            int qx = Math.round((x + 8f) * 2048f), qy = Math.round((y + 8f) * 1024f), qz = Math.round((z + 8f) * 2048f);
            if (qx < 0 || qx > 0xFFFF || qz < 0 || qz > 0xFFFF || qy < 0 || qy > 0x7FFF) return false;

            int rgba = MemoryUtil.memGetInt(v + COLOR);
            if ((rgba >>> 24) != 0xFF) return false;

            float fu = MemoryUtil.memGetFloat(v + UV) * 32768f, fv = MemoryUtil.memGetFloat(v + UV + 4) * 32768f;
            int qu = (int) fu, qv = (int) fv;
            if (qu != fu || qv != fv || qu < 0 || qu > 0xFFFF || qv < 0 || qv > 0xFFFF) return false;

            // smooth light blends to any value; a quarter step is far below what the lightmap shows
            int block = MemoryUtil.memGetShort(v + LIGHT), sky = MemoryUtil.memGetShort(v + LIGHT + 2);
            if (block < 0 || sky < 0) return false;
            int light = Math.min((block + 2) >> 2, 60) | Math.min((sky + 2) >> 2, 60) << 6;

            float nx = MemoryUtil.memGetByte(v + NORMAL) / 127f;
            float ny = MemoryUtil.memGetByte(v + NORMAL + 1) / 127f;
            float nz = MemoryUtil.memGetByte(v + NORMAL + 2) / 127f;
            float ax = Math.abs(nx), ay = Math.abs(ny), az = Math.abs(nz);
            int face;
            if (Math.max(ax, Math.max(ay, az)) < 0.9f) face = 6;
            else if (ay >= ax && ay >= az) face = ny > 0 ? 1 : 0;
            else if (az >= ax) face = nz > 0 ? 3 : 2;
            else face = nx > 0 ? 5 : 4;
            // the sway marks: a side face's vertex 0.005 of a block under a whole block sways fully, 0.003 under by half
            int sway = 0;
            if (ay <= 0.5f) {
                float under = (float) Math.floor(y + 0.5f) - y;
                if (Math.abs(under - 0.005f) < 0.0005f) sway = 2;
                else if (Math.abs(under - 0.003f) < 0.0005f) sway = 1;
            }

            long d = dst + (long) i * STRIDE;
            MemoryUtil.memPutInt(d, qx | qz << 16);
            MemoryUtil.memPutInt(d + 4, qy | section << 15 | (face * 3 + sway) << 23 | (light >>> 8) << 28);
            MemoryUtil.memPutInt(d + 8, (rgba & 0xFFFFFF) | (light & 0xFF) << 24);
            MemoryUtil.memPutInt(d + 12, qu | qv << 16);
        }
        return true;
    }
}
