package net.sevenstars.middleearth.client.lod;

import net.minecraft.util.math.MathHelper;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

/**
 * Far trees as cut-out impostors: each tree two crossed vertical cards through its trunk, textured from one atlas of
 * every silhouette view (one texel per block, nearest-filtered, alpha-tested), drawn by me_lod_tree in the same air as
 * the far land. Leaf texels marked in the atlas alpha take the tree's biome foliage colour from the vertex colour.
 * Vertex layout is POSITION_TEXTURE_COLOR; the colour's alpha packs the level (depth bias) and the tree's brightness.
 */
@Environment(EnvType.CLIENT)
final class LodTreeCards {
    static final int VERTEX_BYTES = 24;
    // vanilla's face shading, which the real leaves get: north/south faces 0.8, east/west 0.6, blended for a turned card
    // and lifted a little, as a card stands for both sides of a crown and its lit top
    private static float faceShade(float nx, float nz) {
        return 0.08f + 0.8f * nz * nz + 0.6f * nx * nx;
    }

    static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/me_lod_tree"))
            .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_lod_tree"))
            .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_lod_tree"))
            .withUniform("MeLod", UniformType.UNIFORM_BUFFER)
            .withUniform("MeFade", UniformType.UNIFORM_BUFFER)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .withSampler("LightSampler")
            .withSampler("MaskSampler")
            .withSampler("TreeAtlas")
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withDepthWrite(true)
            .withCull(false)
            .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS)
            .build();

    private static volatile NativeImage[] pixels;
    private static boolean started;
    private static GpuTexture atlas;
    private static GpuTextureView atlasView;

    private LodTreeCards() {
    }

    /** Render thread, each frame: the atlas view once it is built and uploaded, else null (the pixels build off-thread). */
    static GpuTextureView atlas() {
        if (atlasView != null) return atlasView;
        if (!LodTrees.ready()) return null;
        if (!started) {
            started = true;
            Thread t = new Thread(() -> {
                try {
                    int[][] levels = LodTrees.atlasPixels();
                    int w = LodTrees.atlasWidth(), h = LodTrees.atlasHeight();
                    NativeImage[] images = new NativeImage[levels.length];
                    for (int l = 0; l < levels.length; l++) {
                        int lw = w >> l, lh = h >> l;
                        images[l] = new NativeImage(lw, lh, false);
                        for (int y = 0; y < lh; y++) for (int x = 0; x < lw; x++) images[l].setColorArgb(x, y, levels[l][y * lw + x]);
                    }
                    pixels = images;
                } catch (Throwable e) {
                    org.slf4j.LoggerFactory.getLogger("ME long views").warn("Tree card atlas failed", e);
                }
            }, "ME long view tree atlas");
            t.setDaemon(true);
            t.start();
            return null;
        }
        NativeImage[] images = pixels;
        if (images == null) return null;
        pixels = null;
        int w = LodTrees.atlasWidth(), h = LodTrees.atlasHeight();
        atlas = RenderSystem.getDevice().createTexture(() -> "ME long view tree atlas", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                TextureFormat.RGBA8, w, h, 1, images.length);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        for (int l = 0; l < images.length; l++) {
            encoder.writeToTexture(atlas, images[l], l, 0, 0, 0, w >> l, h >> l, 0, 0);
            images[l].close();
        }
        atlasView = RenderSystem.getDevice().createTextureView(atlas);
        return atlasView;
    }

    /** Tree card vertices for one tile; LodTiles fills it off-thread, the caller uploads and frees the buffer. */
    static final class Mesh {
        private ByteBuffer buf;
        private final int level;
        private final float invW, invH;

        Mesh(int level) {
            this.level = level;
            this.invW = 1f / Math.max(1, LodTrees.atlasWidth());
            this.invH = 1f / Math.max(1, LodTrees.atlasHeight());
        }

        private void vert(float x, float y, float z, float u, float t, int tint, int alpha) {
            if (buf == null) buf = MemoryUtil.memAlloc(64 * 1024);
            if (buf.remaining() < VERTEX_BYTES) buf = MemoryUtil.memRealloc(buf, buf.capacity() * 2);
            buf.putFloat(x).putFloat(y).putFloat(z);
            buf.putFloat(u * invW).putFloat(t * invH);
            buf.put((byte) (tint >> 16)).put((byte) (tint >> 8)).put((byte) tint).put((byte) alpha);
        }

        // colour alpha: level * 51 + brightness step (0..50 for 0.5..1.0), unpacked by me_lod_tree.vsh
        private int pack(float bright) {
            int b = Math.round((Math.min(1, Math.max(0.5f, bright)) - 0.5f) * 100);
            return Math.min(4, level) * 51 + b;
        }

        /** A tree standing at block (px, pz) on ground top g: two crossed cards through the trunk turned by yaw (front
         *  along (cos, sin), side across it) and a flat top card at the crown's mean height for views from above.
         *  scale and spread shrink or stretch it up and across about the trunk's foot (a tree's real size, or stunting up
         *  high, see LodTiles.card). */
        void tree(LodTrees.View v, int px, float g, int pz, int foliage, float jitter, float scale, float spread, float yaw) {
            int[] r = v.atlas();
            float cx = px + 0.5f, cz = pz + 0.5f, fx = MathHelper.cos(yaw), fz = MathHelper.sin(yaw), sx = -fz, sz = fx;
            float yb = g + v.y0() * scale, yt = yb + v.h() * scale;
            // front: texel k spans x0 + k .. x0 + k + 1 blocks from the trunk block's corner, x0 - 0.5 from its centre
            float a = (v.x0() - 0.5f) * spread, b = a + v.w() * spread;
            int alpha = pack(faceShade(fz, fx) * jitter);
            int s = LodTrees.texelsPerBlock();
            float u0 = r[0], u1 = r[0] + v.w() * s, tTop = r[1], tBot = r[1] + v.h() * s;
            vert(cx + fx * a, yb, cz + fz * a, u0, tBot, foliage, alpha);
            vert(cx + fx * a, yt, cz + fz * a, u0, tTop, foliage, alpha);
            vert(cx + fx * b, yt, cz + fz * b, u1, tTop, foliage, alpha);
            vert(cx + fx * b, yb, cz + fz * b, u1, tBot, foliage, alpha);
            float c = (v.z0() - 0.5f) * spread, d = c + v.d() * spread;
            alpha = pack(faceShade(sz, sx) * jitter);
            u0 = r[2];
            u1 = r[2] + v.d() * s;
            tTop = r[3];
            tBot = r[3] + v.h() * s;
            vert(cx + sx * c, yb, cz + sz * c, u0, tBot, foliage, alpha);
            vert(cx + sx * c, yt, cz + sz * c, u0, tTop, foliage, alpha);
            vert(cx + sx * d, yt, cz + sz * d, u1, tTop, foliage, alpha);
            vert(cx + sx * d, yb, cz + sz * d, u1, tBot, foliage, alpha);
            // top: u along the front axis, t along the side axis, rows north to south as baked
            float yc = g + LodTrees.crownTop(v) * scale;
            alpha = pack(jitter);
            float tu0 = r[4], tu1 = r[4] + v.w() * s, tv0 = r[5], tv1 = r[5] + v.d() * s;
            vert(cx + fx * a + sx * c, yc, cz + fz * a + sz * c, tu0, tv0, foliage, alpha);
            vert(cx + fx * a + sx * d, yc, cz + fz * a + sz * d, tu0, tv1, foliage, alpha);
            vert(cx + fx * b + sx * d, yc, cz + fz * b + sz * d, tu1, tv1, foliage, alpha);
            vert(cx + fx * b + sx * c, yc, cz + fz * b + sz * c, tu1, tv0, foliage, alpha);
        }

        /** the filled buffer (flipped), or null when the tile has no trees */
        ByteBuffer finish() {
            if (buf == null) return null;
            buf.flip();
            if (!buf.hasRemaining()) {
                MemoryUtil.memFree(buf);
                return null;
            }
            return buf;
        }
    }
}
