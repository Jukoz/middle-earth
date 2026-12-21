package net.sevenstars.middleearth.features.cooking.pot;

import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.SpriteHolder;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

import java.util.Map;

/**
 * Draws what is in a cooking pot at the current origin (the pot's block, in model pixels): the liquid's surface,
 * tinted for water or the dish, and the ingredients floating and slowly turning on it.
 */
public final class PotContents {
    private static final SpriteIdentifier WATER = new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, Identifier.ofVanilla("block/water_still"));
    private static final float IN0 = 5, IN1 = 11;
    private static final int WATER_COLOR = 0xD03F76E4, STEW_COLOR = 0xF0835830;
    private static final Map<Item, Integer> DISH_COLORS = Map.of(Items.BEETROOT_SOUP, 0xF08E1F2A, Items.MUSHROOM_STEW, 0xF0B08A60,
        Items.RABBIT_STEW, 0xF09A6A3A);

    /** What a renderer keeps between update and render. */
    public static final class Look {
        public boolean liquid;
        public float liquidY;
        public int color;
        public int count;
        public final ItemRenderState[] items = new ItemRenderState[CookPot.MAX_INGREDIENTS];
        public float time;

        public Look() {
            for (int i = 0; i < items.length; i++) items[i] = new ItemRenderState();
        }
    }

    private PotContents() {}

    public static void update(Look look, CookPot pot, PotKind kind, float lift, ItemModelManager models, World world, float tickProgress, int seed) {
        boolean empty = pot.water() == 0 && pot.dish().isEmpty();
        look.liquid = !empty;
        look.liquidY = lift + CookingPotBlockEntity.liquidY(kind, pot.fill());
        look.color = pot.dish().isEmpty() ? liquidColor(pot, world) : DISH_COLORS.getOrDefault(pot.dish().getItem(), dishColor(pot.dish()));
        look.count = Math.min(pot.ingredients().size(), look.items.length);
        for (int i = 0; i < look.count; i++) {
            models.clearAndUpdate(look.items[i], pot.ingredients().get(i), ItemDisplayContext.FIXED, world, null, seed + i);
        }
        look.time = world == null ? 0 : (world.getTime() % 24000) + tickProgress;
    }

    private static int liquidColor(CookPot pot, World world) {
        if (pot.liquid() == null || world == null) return WATER_COLOR;
        return net.sevenstars.middleearth.features.cooking.brew.Brew.get(world, pot.liquid().brew()).map(brew -> 0xF0000000 | brew.color() & 0xFFFFFF).orElse(WATER_COLOR);
    }

    // brews and hot drinks by their colour, ME's dishes by name: anything else is a stew's brown
    private static int dishColor(ItemStack dish) {
        var dyed = dish.get(net.minecraft.component.DataComponentTypes.DYED_COLOR);
        if (dyed != null) return 0xF0000000 | dyed.rgb() & 0xFFFFFF;
        String path = Registries.ITEM.getId(dish.getItem()).getPath();
        if (path.contains("fish")) return 0xF0C9B38A;
        if (path.contains("vegetable")) return 0xF09A8A2E;
        if (path.contains("meat")) return 0xF06E3B22;
        return STEW_COLOR;
    }

    public static void render(Look look, MatrixStack matrices, OrderedRenderCommandQueue queue, SpriteHolder sprites, int light) {
        float y = look.liquidY;
        if (look.liquid) {
            matrices.push();
            matrices.scale(1 / 16F, 1 / 16F, 1 / 16F);
            Sprite sprite = sprites.getSprite(WATER);
            queue.submitCustom(matrices, RenderLayers.entityTranslucent(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE),
                (entry, buffer) -> surface(buffer, entry, sprite, y, look.color, light));
            matrices.pop();
        }
        float floatY = (look.liquid ? y : look.liquidY) / 16;
        for (int i = 0; i < look.count; i++) {
            if (look.items[i].isEmpty()) continue;
            float angle = look.time * 0.6F + i * 360F / look.count;
            float r = look.count == 1 ? 0 : 1.6F / 16;
            matrices.push();
            matrices.translate(0.5 + r * MathHelper.cos(angle * MathHelper.RADIANS_PER_DEGREE), floatY + 0.01 * MathHelper.sin(look.time * 0.1F + i),
                0.5 + r * MathHelper.sin(angle * MathHelper.RADIANS_PER_DEGREE));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-angle));
            matrices.scale(0.2F, 0.2F, 0.2F);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            look.items[i].render(matrices, queue, light, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
    }

    private static void surface(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, float y, int color, int light) {
        float u0 = sprite.getFrameU(IN0 / 16), u1 = sprite.getFrameU(IN1 / 16), v0 = sprite.getFrameV(IN0 / 16), v1 = sprite.getFrameV(IN1 / 16);
        vertex(buffer, entry, IN0, y, IN0, u0, v0, color, light);
        vertex(buffer, entry, IN0, y, IN1, u0, v1, color, light);
        vertex(buffer, entry, IN1, y, IN1, u1, v1, color, light);
        vertex(buffer, entry, IN1, y, IN0, u1, v0, color, light);
    }

    private static void vertex(VertexConsumer buffer, MatrixStack.Entry entry, float x, float y, float z, float u, float v, int color, int light) {
        buffer.vertex(entry, x, y, z).color(color).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
    }
}
