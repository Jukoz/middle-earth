package net.sevenstars.middleearth.features.smithing.client;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteContents;
import net.minecraft.client.util.math.MatrixStack;
import net.sevenstars.middleearth.mixin.smithing.ItemRenderStateAccessor;
import net.sevenstars.middleearth.mixin.smithing.LayerRenderStateAccessor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

/**
 * Where tongs hold a piece: by an end of its long axis, one pixel in (a ring by its band, top or bottom). In hand
 * (TongsPieceModelRenderer) the down-left end, on the anvil (ShapingAnvilEntityRenderer) the end nearer the smith.
 * Worked out once per sprite.
 */
@Environment(EnvType.CLIENT)
public final class TongsGrip {
    private static final Map<SpriteContents, Vector2f[]> ENDS = new WeakHashMap<>();
    private static final Map<SpriteContents, float[]> TEXELS = new WeakHashMap<>();

    private TongsGrip() {}

    /** The grip spot in the space the piece's render state draws into (its display transform applied). */
    public static Vector3f point(ItemRenderState state) {
        Vector2f spot = ends(state)[0];
        return transform(state, false).transformPosition(new Vector3f(spot.x, spot.y, 0.5F));
    }

    /** A spot on the piece's sprite (model units, 0..1, y up) in the space its render state draws into. */
    public static Vector3f at(ItemRenderState state, float u, float v) {
        return transform(state, false).transformPosition(new Vector3f(u, v, 0.5F));
    }

    /** Both ends of the piece's long axis, the down-left one first, in the space its render state draws into. */
    public static Vector3f[] endPoints(ItemRenderState state) {
        Matrix4f transform = transform(state, false);
        Vector2f[] ends = ends(state);
        return new Vector3f[]{transform.transformPosition(new Vector3f(ends[0].x, ends[0].y, 0.5F)),
            transform.transformPosition(new Vector3f(ends[1].x, ends[1].y, 0.5F))};
    }

    /** The middle of the piece's pixels, in the space its render state draws into. */
    /** How far the piece's pixels lie from its centroid (root mean square), in the space its render state draws into. */
    public static float spread(ItemRenderState state) {
        float[] texels = texels(state);
        if (texels.length == 0) return 0F;
        Matrix4f transform = transform(state, false);
        Vector3f middle = centroid(state), at = new Vector3f();
        float sum = 0F;
        for (int i = 0; i < texels.length; i += 2) {
            sum += transform.transformPosition(at.set(texels[i], texels[i + 1], 0.5F)).distanceSquared(middle);
        }
        return (float) Math.sqrt(sum / (texels.length / 2F));
    }

    public static Vector3f centroid(ItemRenderState state) {
        float[] texels = texels(state);
        float x = 0.5F, y = 0.5F;
        if (texels.length > 0) {
            x = 0;
            y = 0;
            for (int i = 0; i < texels.length; i += 2) {
                x += texels[i];
                y += texels[i + 1];
            }
            x /= texels.length / 2F;
            y /= texels.length / 2F;
        }
        return transform(state, false).transformPosition(new Vector3f(x, y, 0.5F));
    }

    /** Whichever end of the piece is nearer {@code target} once {@code toWorld} is applied; in the state's space. */
    public static Vector3f end(ItemRenderState state, Matrix4f toWorld, Vector3f target) {
        Matrix4f transform = transform(state, false);
        Vector3f best = null, at = new Vector3f();
        float bestDistance = Float.MAX_VALUE;
        for (Vector2f end : ends(state)) {
            Vector3f point = transform.transformPosition(new Vector3f(end.x, end.y, 0.5F));
            float distance = toWorld.transformPosition(point, at).distanceSquared(target);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = point;
            }
        }
        return best;
    }

    /** A random opaque texel of the piece, drawn where its render state draws it (for heat rising off all of it). */
    public static Vector3f randomPoint(ItemRenderState state, net.minecraft.util.math.random.Random random) {
        float[] texels = texels(state);
        if (texels.length == 0) return transform(state, false).transformPosition(new Vector3f(0.5F, 0.5F, 0.5F));
        int i = random.nextInt(texels.length / 2) * 2;
        return transform(state, false).transformPosition(new Vector3f(texels[i], texels[i + 1], 0.5F));
    }

    private static float[] texels(ItemRenderState state) {
        Sprite sprite = sprite(state);
        return sprite == null ? new float[0] : TEXELS.computeIfAbsent(sprite.getContents(), TongsGrip::opaque);
    }

    /** Every opaque texel's middle, in model units (0..1, y up), as x, y pairs. */
    private static float[] opaque(SpriteContents contents) {
        int w = contents.getWidth(), h = contents.getHeight();
        float[] all = new float[w * h * 2];
        int n = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (contents.isPixelTransparent(0, x, y)) continue;
                all[n++] = (x + 0.5F) / w;
                all[n++] = 1F - (y + 0.5F) / h;
            }
        }
        return java.util.Arrays.copyOf(all, n);
    }

    /**
     * The first layer's sprite: the piece itself. Vanilla's getParticleSprite picks a layer at random, and a hot piece
     * has several (its glow among them), so the grip would jump between them frame to frame.
     */
    private static @Nullable Sprite sprite(ItemRenderState state) {
        ItemRenderStateAccessor layers = (ItemRenderStateAccessor) state;
        return layers.middleearth$layerCount() == 0 ? null : ((LayerRenderStateAccessor) layers.middleearth$layers()[0]).middleearth$particle();
    }

    /** The display transform of the state's first layer, as vanilla applies it: it takes model units (0..1) and centres them. */
    public static Matrix4f transform(ItemRenderState state, boolean leftHand) {
        MatrixStack matrices = new MatrixStack();
        ItemRenderStateAccessor layers = (ItemRenderStateAccessor) state;
        if (layers.middleearth$layerCount() > 0) {
            Transformation transform = ((LayerRenderStateAccessor) layers.middleearth$layers()[0]).middleearth$transform();
            if (transform != null) transform.apply(leftHand, matrices.peek());
        }
        return new Matrix4f(matrices.peek().getPositionMatrix());
    }

    private static Vector2f[] ends(ItemRenderState state) {
        Sprite sprite = sprite(state);
        return sprite == null ? new Vector2f[]{new Vector2f(0.5F, 0.5F), new Vector2f(0.5F, 0.5F)}
            : ENDS.computeIfAbsent(sprite.getContents(), TongsGrip::ends);
    }

    /**
     * The two ends of the piece's long axis (from its pixels' spread), in model units (0..1, y up): the down-left end
     * first, the one hand tongs take. A round shape (a ring) has no long axis and is taken top and bottom.
     */
    private static Vector2f[] ends(SpriteContents contents) {
        int w = contents.getWidth(), h = contents.getHeight();
        double mx = 0, my = 0;
        int n = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (contents.isPixelTransparent(0, x, y)) continue;
                mx += x + 0.5;
                my += y + 0.5;
                n++;
            }
        }
        if (n == 0) return new Vector2f[]{new Vector2f(0.5F, 0.5F), new Vector2f(0.5F, 0.5F)};
        mx /= n;
        my /= n;
        double sxx = 0, syy = 0, sxy = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (contents.isPixelTransparent(0, x, y)) continue;
                double ox = x + 0.5 - mx, oy = y + 0.5 - my;
                sxx += ox * ox;
                syy += oy * oy;
                sxy += ox * oy;
            }
        }
        double half = (sxx + syy) / 2, spread = Math.sqrt(Math.max(0, half * half - (sxx * syy - sxy * sxy)));
        double major = half + spread, minor = half - spread, dx, dy;
        if (major < 1.5 * minor + 1.0E-6) {
            dx = 0;
            dy = 1;
        } else if (Math.abs(sxy) > 1.0E-9) {
            dx = major - syy;
            dy = sxy;
        } else {
            dx = sxx >= syy ? 1 : 0;
            dy = sxx >= syy ? 0 : 1;
        }
        double length = Math.hypot(dx, dy);
        dx /= length;
        dy /= length;
        if (dy - dx < 0) { // image y runs down: point the axis down-left
            dx = -dx;
            dy = -dy;
        }
        return new Vector2f[]{end(contents, mx, my, dx, dy), end(contents, mx, my, -dx, -dy)};
    }

    /** The opaque pixel farthest along (dx, dy) on the axis, then one pixel back in so the jaws bite on the piece. */
    private static Vector2f end(SpriteContents contents, double mx, double my, double dx, double dy) {
        int w = contents.getWidth(), h = contents.getHeight(), bx = -1, by = -1;
        double best = -Double.MAX_VALUE;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (contents.isPixelTransparent(0, x, y)) continue;
                double ox = x + 0.5 - mx, oy = y + 0.5 - my, along = ox * dx + oy * dy;
                if (Math.abs(ox * dy - oy * dx) <= 0.71 && along > best) {
                    best = along;
                    bx = x;
                    by = y;
                }
            }
        }
        if (bx < 0) return new Vector2f((float) mx / w, 1F - (float) my / h);
        int ix = (int) Math.floor(bx + 0.5 - dx), iy = (int) Math.floor(by + 0.5 - dy);
        if (ix >= 0 && iy >= 0 && ix < w && iy < h && !contents.isPixelTransparent(0, ix, iy)) {
            bx = ix;
            by = iy;
        }
        return new Vector2f((bx + 0.5F) / w, 1F - (by + 0.5F) / h);
    }
}
