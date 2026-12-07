package net.sevenstars.middleearth.features.smithing.client;

import com.mojang.serialization.MapCodec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.SpriteHolder;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleRenderer;
import net.sevenstars.middleearth.features.smithing.block.crucible.FoundryGlow;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.features.smithing.item.CruciblePour;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Locking Crucible Tongs holding a crucible, in the hand: the closed tongs' extruded sprite with the Crucible block model
 * standing upright in their square loop at the tongs' own pixel size (half a model pixel per crucible pixel), gripped at
 * its dark band, lip to the right. The pot carries the Foundry's heat-glow faces and its molten surface. While a
 * CruciblePour runs, in first person the tongs are first raised level (the stance looks PITCH down, so they tilt up as
 * much about the handle end), then tongs and pot roll clockwise together about the handle, up to on its side, the
 * surface kept level about the lip and a molten sheet running over the lip's rim.
 */
@Environment(EnvType.CLIENT)
public class CrucibleTongsRenderer implements SpecialModelRenderer<CrucibleTongsRenderer.Held> {
    private static final SpriteIdentifier MOLTEN = new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, MiddleEarth.id("block/foundry_molten"));
    private static final SpriteIdentifier COOLED = new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, MiddleEarth.id("block/crucible_cooled"));
    private static final int FULL_BRIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    // the loop's middle on the held model (texel u 37.5, v 15.5 of the sprite), the crucible's grip height (its dark band)
    private static final float LOOP_X = 16.6F / 16, LOOP_Y = 8F / 16, SEAT = 9.5F / 16, POT_SCALE = 0.5F;
    // inside the pot, in its pixels: floor, rim, the inner walls, and the lip wall's inner face
    private static final float FLOOR = 4, RIM = 12, IN0 = 5, IN1 = 11;
    // the first-person raise: tilt up about the handle end, and lift, in model units
    private static final float RAISE_TILT = net.sevenstars.middleearth.features.smithing.item.PourStance.PITCH, RAISE_LIFT = 2F / 16;
    private static final boolean[] NO_BENCH = new boolean[256];
    // one glow texture per heat and fill step in use, the least recently used let go
    private static final Map<Integer, FoundryGlow> GLOWS = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, FoundryGlow> eldest) {
            if (size() <= 12) return false;
            eldest.getValue().close();
            return true;
        }
    };

    private final SpriteHolder sprites;

    public CrucibleTongsRenderer(SpriteHolder sprites) {
        this.sprites = sprites;
    }

    public record Held(ItemRenderState tongs, float roll, float raise, float metal, float heat, int tint, boolean streaming,
                       @Nullable FoundryGlow glow) {}

    @Override
    public void render(@Nullable Held held, ItemDisplayContext displayContext, MatrixStack matrices, OrderedRenderCommandQueue queue,
                       int light, int overlay, boolean glint, int outlineColor) {
        if (held == null) return;
        matrices.push();
        if (held.raise > 0 && displayContext.isFirstPerson()) {
            // model x runs forward and z up here, so tilting x toward z turns about -y
            matrices.translate(0, 0, 0.5F + RAISE_LIFT * held.raise);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-RAISE_TILT * held.raise));
            matrices.translate(0, 0, -0.5F);
        }
        // the roll, about the handle's line through the loop
        matrices.translate(0, LOOP_Y, 0.5F);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90 * held.roll));
        matrices.translate(0, -LOOP_Y, -0.5F);
        matrices.push();
        matrices.translate(0.5F, 0.5F, 0.5F);
        held.tongs.render(matrices, queue, light, overlay, outlineColor);
        matrices.pop();
        // the pot: its y up out of the sprite's plane, its +x (the lip) to the hand's right, pins along the handle
        matrices.translate(LOOP_X, LOOP_Y, 0.5F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-90));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
        matrices.scale(POT_SCALE, POT_SCALE, POT_SCALE);
        matrices.translate(-0.5F, -SEAT, -0.5F);
        // as the Foundry draws its pot: not the item layer, which is drawn last and would cover the glow
        queue.submitBlockStateModel(matrices, RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE),
            MinecraftClient.getInstance().getBlockRenderManager().getModel(SmithingBlocks.CRUCIBLE.getDefaultState()),
            1F, 1F, 1F, light, overlay, outlineColor);
        matrices.scale(1 / 16F, 1 / 16F, 1 / 16F);
        // the lip (the rim over the spout) as drawn in first person, so this client's stream leaves from it
        if (held.raise > 0 && displayContext.isFirstPerson()) PourClient.handLip(matrices.peek().getPositionMatrix().transformPosition(13, RIM, 8, new Vector3f()));
        if (held.glow != null) {
            FoundryGlow glow = held.glow;
            queue.getBatchingQueue(1).submitCustom(matrices, RenderLayers.beaconBeam(glow.id, true),
                (entry, buffer) -> CrucibleRenderer.potFaces(buffer, entry, 0));
        }
        if (held.metal > 0) {
            Sprite molten = sprites.getSprite(held.heat > 0 ? MOLTEN : COOLED);
            int color = held.heat > 0 ? 0xFFFFFFFF : held.tint;
            queue.submitCustom(matrices, RenderLayers.beaconBeam(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, false),
                (entry, buffer) -> surface(buffer, entry, molten, held, color));
        }
        matrices.pop();
    }

    /*
     * The metal's face in pot pixels. Upright it lies level at its fill height. Tipped by the roll's angle a about the
     * pot's z, it is kept level in the world by turning it back by a about a pivot just inside the lip wall, the pivot
     * rising to the rim as the pot tips and the face shortening as it drains; pouring, a sheet also runs over the rim.
     */
    private static void surface(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, Held held, int color) {
        float fill = Math.max(FLOOR + 0.15F, FLOOR + (RIM - FLOOR) * held.metal - 0.3F);
        float u0 = sprite.getFrameU(IN0 / 16), u1 = sprite.getFrameU(IN1 / 16), v0 = sprite.getFrameV(IN0 / 16), v1 = sprite.getFrameV(IN1 / 16);
        if (held.roll <= 0) {
            quad(buffer, entry, color, IN0, fill, IN0, u0, v0, IN1, fill, IN0, u1, v0, IN1, fill, IN1, u1, v1, IN0, fill, IN1, u0, v1);
            return;
        }
        float a = held.roll * MathHelper.HALF_PI, c = MathHelper.cos(a), s = MathHelper.sin(a);
        float px = IN1 - 0.1F, py = MathHelper.lerp(Math.min(1, held.roll * 3), fill, RIM - 0.3F);
        float len = (IN1 - IN0) * (1 - 0.5F * held.roll);
        // the face's far edge, turned back about the pivot
        float fx = px - len * c, fy = py - len * s;
        quad(buffer, entry, color, fx, fy, IN0, u0, v0, px, py, IN0, u1, v0, px, py, IN1, u1, v1, fx, fy, IN1, u0, v1);
        if (held.streaming) {
            float r0 = sprite.getFrameU(11 / 16F), r1 = sprite.getFrameU(13 / 16F), z0 = 6.3F, z1 = 9.7F;
            float w0 = sprite.getFrameV(z0 / 16), w1 = sprite.getFrameV(z1 / 16), y = RIM + 0.05F;
            quad(buffer, entry, color, 11, y, z0, r0, w0, 13, y, z0, r1, w0, 13, y, z1, r1, w1, 11, y, z1, r0, w1);
        }
    }

    // a quad drawn from both sides
    private static void quad(VertexConsumer buffer, MatrixStack.Entry entry, int color, float... p) {
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                int k = (side == 0 ? i : 3 - i) * 5;
                buffer.vertex(entry, p[k], p[k + 1], p[k + 2]).color(color).texture(p[k + 3], p[k + 4]).overlay(OverlayTexture.DEFAULT_UV)
                    .light(FULL_BRIGHT).normal(entry, 0, 1, 0);
            }
        }
    }

    @Override
    public void collectVertices(Consumer<Vector3fc> consumer) {
        consumer.accept(new Vector3f(-0.2F, -0.2F, 0F));
        consumer.accept(new Vector3f(1.4F, 1.2F, 1F));
    }

    @Override
    public @Nullable Held getData(ItemStack stack) {
        CrucibleLoad load = stack.get(DataComponentTypesME.CRUCIBLE_LOAD);
        MinecraftClient client = MinecraftClient.getInstance();
        World world = client.world;
        if (load == null || world == null) return null;
        ItemRenderState tongs = new ItemRenderState();
        client.getItemModelManager().clearAndUpdate(tongs, model("crucible_tongs_closed"), ItemDisplayContext.NONE, null, null, 0);
        float roll = 0, raise = 0;
        boolean streaming = false;
        CruciblePour pour = stack.get(DataComponentTypesME.CRUCIBLE_POUR);
        if (pour != null) {
            float age = world.getTime() - pour.start() + client.getRenderTickCounter().getTickProgress(true);
            if (age >= 0 && age <= CruciblePour.TICKS) {
                roll = CruciblePour.roll(age);
                raise = CruciblePour.raise(age);
                streaming = CruciblePour.streaming(age);
            }
        }
        float metal = Math.min(1, (float) load.storage() / CrucibleLoad.FULL), heat = load.heatAt(world.getTime());
        MetalTypes kind = MetalTypes.fromValue(load.metal());
        int tint = 0xFF000000 | (kind == null || kind == MetalTypes.EMPTY ? 0xFFFFFF : kind.getColor());
        return new Held(tongs, roll, raise, metal, heat, tint, streaming, glow(heat, load.fill()));
    }

    private static ItemStack model(String name) {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponentTypes.ITEM_MODEL, MiddleEarth.id(name));
        return stack;
    }

    // the Foundry's pot glow for this heat and fill as it shows sitting in the coals, its whole body lit, no lid
    public static @Nullable FoundryGlow glow(float heat, float fill) {
        if (heat <= 0) return null;
        int h = Math.max(1, Math.round(heat * 32)), f = Math.round(fill * 16);
        return GLOWS.computeIfAbsent(h * 32 + f, k -> {
            FoundryGlow glow = new FoundryGlow(SmithingStyle.STANDARD);
            glow.update(new FoundryGlow.Params(h / 32F, 0, 1, 0, f / 16F, 0, 0, 0, NO_BENCH));
            return glow;
        });
    }

    @Environment(EnvType.CLIENT)
    public record Unbaked() implements SpecialModelRenderer.Unbaked {
        public static final Unbaked INSTANCE = new Unbaked();
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(INSTANCE);

        @Override
        public MapCodec<Unbaked> getCodec() {
            return CODEC;
        }

        @Override
        public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakeContext context) {
            return new CrucibleTongsRenderer(context.spriteHolder());
        }
    }
}
