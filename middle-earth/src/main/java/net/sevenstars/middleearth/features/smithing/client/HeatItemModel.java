package net.sevenstars.middleearth.features.smithing.client;

import com.google.common.base.Suppliers;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.item.model.BasicItemModel;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.item.model.ItemModelTypes;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BakedSimpleModel;
import net.minecraft.client.render.model.Baker;
import net.minecraft.client.render.model.ModelRotation;
import net.minecraft.client.render.model.ModelSettings;
import net.minecraft.client.render.model.ModelTextures;
import net.minecraft.client.render.model.ResolvableModel;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.SpriteContents;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.Vector2f;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HeldItemContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Item model type {@code middle-earth:heat}: the cold {@code model} as usual, with the shape's {@code hot} model faded
 * over it by heat. The hot layer lights itself, brighter as heat rises to 120. From {@link #FULL} a one-pixel halo of
 * flat glow squares rings the shape; past 100 the shape's white-hot palette swap (atlas {@code heat_palettes}) fades in
 * over it and the halo breathes. Halo squares sample one white texel, so their tints alone set their colour. The halo
 * and the pixel particles ({@link Sparks}) are inventory only; in hand and in the world the self-lit layers carry the
 * glow and HeatParticles the rest.
 */
public record HeatItemModel(ItemModel cold, List<List<BakedQuad>> hotByLight, List<List<BakedQuad>> whiteByLight, List<BakedQuad> halo,
                            @Nullable Sparks sparks, ModelSettings settings, Supplier<org.joml.Vector3fc[]> vertices) implements ItemModel {
    public static final int FULL = 85;
    private static final int GOLD_FROM = 100, MAX = 120;
    private static final Identifier GLOW_TEXEL = MiddleEarth.id("item/heat_glow");

    @Override
    public void update(ItemRenderState state, ItemStack stack, ItemModelManager resolver, ItemDisplayContext displayContext,
                       @Nullable ClientWorld world, @Nullable HeldItemContext heldItemContext, int seed) {
        cold.update(state, stack, resolver, displayContext, world, heldItemContext, seed);
        TemperatureDataComponent temperature = stack.get(DataComponentTypesME.TEMPERATURE_DATA);
        int heat = temperature == null ? 0 : MathHelper.clamp(temperature.temperature(), 0, MAX);
        if (heat <= 0) return;
        state.addModelKey(this);
        state.addModelKey(heat);

        // steep ease-out, so the first bands read as heating metal rather than a pale wash
        float fade = 1F - Math.min(1F, heat / (float) FULL);
        int alpha = Math.round(255 * (1F - fade * fade * fade));
        int light = Math.round(15F * heat / MAX);
        layer(state, displayContext, hotByLight.get(light))
                .initTints(1)[0] = ColorHelper.getArgb(alpha, 255, 255, 255);
        if (sparks != null && displayContext == ItemDisplayContext.GUI) sparks.add(this, state, displayContext, heat, seed);
        if (heat < FULL) return;

        float gold = Math.max(0F, (heat - GOLD_FROM) / (float) (MAX - GOLD_FROM));
        float breathe = 1F;
        if (gold > 0) {
            state.markAnimated();
            float phase = (Util.getMeasuringTimeMs() % 1600L) / 1600F;
            breathe = 1F - 0.14F * gold * (0.5F + 0.5F * MathHelper.sin(phase * MathHelper.TAU));
            layer(state, displayContext, whiteByLight.get(light)).initTints(1)[0] = ColorHelper.getArgb(Math.round(255 * gold), 255, 255, 255);
        }
        if (displayContext != ItemDisplayContext.GUI) return;
        int green = Math.round(MathHelper.lerp(gold, 110, 195)), blue = Math.round(MathHelper.lerp(gold, 25, 80));
        int[] tints = layer(state, displayContext, halo).initTints(2);
        tints[0] = ColorHelper.getArgb(Math.round(255 * 0.55F * breathe), 255, green, blue);
        tints[1] = ColorHelper.getArgb(Math.round(255 * 0.35F * breathe), 255, green, blue);
    }

    private ItemRenderState.LayerRenderState layer(ItemRenderState state, ItemDisplayContext displayContext, List<BakedQuad> quads) {
        ItemRenderState.LayerRenderState layer = state.newLayer();
        layer.setRenderLayer(TexturedRenderLayers.getItemTranslucentCull());
        settings.addSettings(layer, displayContext);
        layer.setVertices(vertices);
        layer.getQuads().addAll(quads);
        return layer;
    }

    /**
     * Pixel particles inside the item's inventory square, at HeatParticles' rates and colours: whole texels, one per
     * texel (the strongest wins), each rising from the top of the shape. Worked out from the clock alone: births fall in fixed slots at
     * the band's top rate, and each slot is kept, placed and timed by a hash of its number and the item's seed.
     */
    record Sparks(int[] topX, int[] topY, int w, int h, float front, long uv, Sprite glow) {
        void add(HeatItemModel model, ItemRenderState state, ItemDisplayContext displayContext, int heat, int seed) {
            float smoke = HeatParticles.smokeRate(heat), spark = HeatParticles.sparkRate(heat);
            if (smoke <= 0 && spark <= 0 || topX.length == 0) return;
            state.markAnimated();
            double now = Util.getMeasuringTimeMs() / 1000.0;
            float[] alpha = new float[w * h];
            int[] color = new int[w * h];
            lane(now, seed, false, smoke, HeatParticles.SMOKE_MAX, 1.4, 2.2, HeatParticles.SMOKE_COLOR, alpha, color);
            lane(now, seed, true, spark, HeatParticles.SPARK_MAX, 0.6, 1.3, HeatParticles.sparkColor(heat), alpha, color);
            List<BakedQuad> quads = new ArrayList<>();
            List<Integer> tints = new ArrayList<>();
            for (int i = 0; i < alpha.length; i++) {
                if (alpha[i] <= 0) continue;
                int x = i % w, y = i / w;
                float x0 = x / (float) w, x1 = (x + 1) / (float) w, y0 = 1F - (y + 1) / (float) h, y1 = 1F - y / (float) h;
                quads.add(new BakedQuad(new Vector3f(x0, y1, front), new Vector3f(x0, y0, front), new Vector3f(x1, y0, front),
                        new Vector3f(x1, y1, front), uv, uv, uv, uv, tints.size(), Direction.SOUTH, glow, false, 15));
                tints.add(ColorHelper.withAlpha(Math.round(255 * alpha[i]), color[i]));
            }
            if (quads.isEmpty()) return;
            int[] layerTints = model.layer(state, displayContext, quads).initTints(tints.size());
            for (int i = 0; i < layerTints.length; i++) layerTints[i] = tints.get(i);
        }

        private void lane(double now, int seed, boolean spark, float rate, float max, double lifeMin, double lifeMax, int rgb,
                          float[] alpha, int[] color) {
            if (rate <= 0) return;
            double slot = 1.0 / max;
            long last = (long) Math.floor(now / slot);
            int back = (int) Math.ceil(lifeMax / slot) + 1;
            for (long n = last - back; n <= last; n++) {
                long hash = mix(n * 2 + (spark ? 1 : 0) ^ (long) seed * 0x9E3779B97F4A7C15L);
                if (unit(hash, 0) >= rate / max) continue;
                double age = now - (n + unit(hash, 1)) * slot, life = lifeMin + unit(hash, 2) * (lifeMax - lifeMin);
                if (age < 0 || age >= life) continue;
                int c = (int) (unit(hash, 3) * topX.length);
                double vx = (unit(hash, 4) - 0.5) * (spark ? 2.5 : 1.2), vy = -(spark ? 6 + 5 * unit(hash, 5) : 2 + 1.5 * unit(hash, 5));
                int px = (int) Math.floor(topX[c] + 0.5 + vx * age), py = (int) Math.floor(topY[c] - (spark ? 0 : 1) + 0.5 + vy * age);
                if (px < 0 || py < 0 || px >= w || py >= h) continue;
                float a = (float) (1 - age / life) * (spark ? 1F : 0.5F);
                if (a > alpha[py * w + px]) {
                    alpha[py * w + px] = a;
                    color[py * w + px] = rgb;
                }
            }
        }

        private static long mix(long z) {
            z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
            z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
            return z ^ (z >>> 31);
        }

        private static double unit(long hash, int i) {
            return (mix(hash + i * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53;
        }

        /** The top texel of every column the shape has, the front face's depth and the glow texel. */
        static Sparks of(List<BakedQuad> quads, Sprite glow) {
            SpriteContents shape = quads.getFirst().sprite().getContents();
            int w = shape.getWidth(), h = shape.getHeight();
            List<int[]> tops = new ArrayList<>();
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    if (!shape.isPixelTransparent(0, x, y)) {
                        tops.add(new int[]{x, y});
                        break;
                    }
                }
            }
            float front = -Float.MAX_VALUE;
            for (BakedQuad q : quads) {
                for (int v = 0; v < 4; v++) front = Math.max(front, q.getPosition(v).z());
            }
            return new Sparks(tops.stream().mapToInt(t -> t[0]).toArray(), tops.stream().mapToInt(t -> t[1]).toArray(), w, h, front,
                    Vector2f.toLong((glow.getMinU() + glow.getMaxU()) / 2, (glow.getMinV() + glow.getMaxV()) / 2), glow);
        }
    }

    public record Unbaked(ItemModel.Unbaked model, Identifier hot) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ItemModelTypes.CODEC.fieldOf("model").forGetter(Unbaked::model),
            Identifier.CODEC.fieldOf("hot").forGetter(Unbaked::hot)
        ).apply(i, Unbaked::new));

        @Override
        public MapCodec<Unbaked> getCodec() {
            return CODEC;
        }

        @Override
        public void resolve(ResolvableModel.Resolver resolver) {
            model.resolve(resolver);
            resolver.markDependency(hot);
        }

        @Override
        public ItemModel bake(ItemModel.BakeContext context) {
            Baker baker = context.blockModelBaker();
            BakedSimpleModel hotModel = baker.getModel(hot);
            ModelTextures textures = hotModel.getTextures();
            List<BakedQuad> quads = hotModel.bakeGeometry(textures, baker, ModelRotation.IDENTITY).getAllQuads();
            List<BakedQuad> halo = new ArrayList<>();
            List<List<BakedQuad>> byLight = List.of(), whiteByLight = List.of();
            Sparks sparks = null;
            if (!quads.isEmpty()) {
                Sprite hotSprite = quads.getFirst().sprite();
                Sprite whiteHot = baker.getSpriteGetter().get(new SpriteIdentifier(SpriteAtlasTexture.ITEMS_ATLAS_TEXTURE,
                        hotSprite.getContents().getId().withSuffixedPath("_white_hot")), hotModel);
                byLight = byLight(quads, hotSprite, hotSprite);
                whiteByLight = byLight(quads, hotSprite, whiteHot);
                Sprite glow = baker.getSpriteGetter().get(new SpriteIdentifier(SpriteAtlasTexture.ITEMS_ATLAS_TEXTURE, GLOW_TEXEL), hotModel);
                halo(quads, glow, halo);
                sparks = Sparks.of(quads, glow);
            }
            return new HeatItemModel(model.bake(context), byLight, whiteByLight, List.copyOf(halo), sparks,
                    ModelSettings.resolveSettings(baker, hotModel, textures), Suppliers.memoize(() -> BasicItemModel.bakeQuads(quads)));
        }

        /** The quads once per light level 0-15, drawn with {@code to}, a sprite the same size as {@code from}. */
        private static List<List<BakedQuad>> byLight(List<BakedQuad> quads, Sprite from, Sprite to) {
            List<List<BakedQuad>> byLight = new ArrayList<>(16);
            for (int light = 0; light <= 15; light++) {
                List<BakedQuad> lit = new ArrayList<>(quads.size());
                for (BakedQuad q : quads) {
                    lit.add(new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(), move(q.packedUV0(), from, to),
                            move(q.packedUV1(), from, to), move(q.packedUV2(), from, to), move(q.packedUV3(), from, to), 0,
                            q.face(), to, q.shade(), light));
                }
                byLight.add(List.copyOf(lit));
            }
            return List.copyOf(byLight);
        }

        private static long move(long uv, Sprite from, Sprite to) {
            if (from == to) return uv;
            float u = (Vector2f.getX(uv) - from.getMinU()) / (from.getMaxU() - from.getMinU());
            float v = (Vector2f.getY(uv) - from.getMinV()) / (from.getMaxV() - from.getMinV());
            return Vector2f.toLong(MathHelper.lerp(u, to.getMinU(), to.getMaxU()), MathHelper.lerp(v, to.getMinV(), to.getMaxV()));
        }

        /**
         * The halo as a slab as thick as the item: a square on both faces of every empty texel around the shape (tint 0
         * beside it, tint 1 only at a corner), walled on its outer sides so the rim glows edge-on in hand and in the world.
         */
        private static void halo(List<BakedQuad> quads, Sprite glow, List<BakedQuad> halo) {
            SpriteContents shape = quads.getFirst().sprite().getContents();
            int w = shape.getWidth(), h = shape.getHeight();
            float back = Float.MAX_VALUE, front = -Float.MAX_VALUE;
            for (BakedQuad q : quads) {
                for (int v = 0; v < 4; v++) {
                    back = Math.min(back, q.getPosition(v).z());
                    front = Math.max(front, q.getPosition(v).z());
                }
            }
            int[][] tint = new int[w][h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    tint[x][y] = solid(shape, w, h, x, y) ? -2
                        : solid(shape, w, h, x + 1, y) || solid(shape, w, h, x - 1, y) || solid(shape, w, h, x, y + 1) || solid(shape, w, h, x, y - 1) ? 0
                        : solid(shape, w, h, x + 1, y + 1) || solid(shape, w, h, x - 1, y - 1) || solid(shape, w, h, x + 1, y - 1) || solid(shape, w, h, x - 1, y + 1) ? 1
                        : -1;
                }
            }
            long uv = Vector2f.toLong((glow.getMinU() + glow.getMaxU()) / 2, (glow.getMinV() + glow.getMaxV()) / 2);
            float f = front, b = back;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int t = tint[x][y];
                    if (t < 0) continue;
                    float x0 = x / (float) w, x1 = (x + 1) / (float) w, y0 = 1F - (y + 1) / (float) h, y1 = 1F - y / (float) h;
                    halo.add(quad(x0, y1, f, x0, y0, f, x1, y0, f, x1, y1, f, uv, t, Direction.SOUTH, glow));
                    halo.add(quad(x1, y1, b, x1, y0, b, x0, y0, b, x0, y1, b, uv, t, Direction.NORTH, glow));
                    // walls only where the slab ends; against the shape the item's own sides are there
                    if (open(tint, w, h, x - 1, y)) halo.add(quad(x0, y1, b, x0, y0, b, x0, y0, f, x0, y1, f, uv, t, Direction.WEST, glow));
                    if (open(tint, w, h, x + 1, y)) halo.add(quad(x1, y1, f, x1, y0, f, x1, y0, b, x1, y1, b, uv, t, Direction.EAST, glow));
                    if (open(tint, w, h, x, y - 1)) halo.add(quad(x0, y1, b, x0, y1, f, x1, y1, f, x1, y1, b, uv, t, Direction.UP, glow));
                    if (open(tint, w, h, x, y + 1)) halo.add(quad(x0, y0, f, x0, y0, b, x1, y0, b, x1, y0, f, uv, t, Direction.DOWN, glow));
                }
            }
        }

        private static boolean open(int[][] tint, int w, int h, int x, int y) {
            return x < 0 || y < 0 || x >= w || y >= h || tint[x][y] == -1;
        }

        private static BakedQuad quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                                      float dx, float dy, float dz, long uv, int tint, Direction face, Sprite glow) {
            return new BakedQuad(new Vector3f(ax, ay, az), new Vector3f(bx, by, bz), new Vector3f(cx, cy, cz), new Vector3f(dx, dy, dz),
                uv, uv, uv, uv, tint, face, glow, false, 15);
        }

        private static boolean solid(SpriteContents shape, int w, int h, int x, int y) {
            return x >= 0 && y >= 0 && x < w && y < h && !shape.isPixelTransparent(0, x, y);
        }
    }
}
