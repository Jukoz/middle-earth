package net.sevenstars.middleearth.client.wheel;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.network.packets.client2server.PacketCrosshairHudRequest;
import net.sevenstars.middleearth.wheel.HudView;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.jetbrains.annotations.Nullable;

/**
 * Asks the server about the block or entity under the crosshair (at once when it changes, then every REFRESH_TICKS) and
 * draws the answer right of the crosshair on a faint ME panel. Hidden while any screen, the action wheel included, is open.
 */
@Environment(EnvType.CLIENT)
public final class CrosshairHudClient {
    private static final int REFRESH_TICKS = 6, GAP = 10, PAD = 3, ICON_GAP = 1;
    private static final int BAR_WIDTH = 50, BAR_HEIGHT = 3, BAR_BACK = 0xA0202020, BAR_FILL = 0xFFE0A040;
    private static final int FACE = 0x30C6C6C6, LIGHT = 0x40FFFFFF, SHADOW = 0x40555555, OUTLINE = 0x60000000, TEXT = 0xFFFFFFFF;
    private static final String ARROW = "→";

    private static @Nullable WheelTarget looking;
    private static @Nullable HudView view;
    private static int sinceRequest;

    private CrosshairHudClient() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CrosshairHudClient::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, MiddleEarth.id("crosshair_hud"), CrosshairHudClient::render);
    }

    public static void receive(WheelTarget target, @Nullable HudView received) {
        MinecraftClient.getInstance().execute(() -> {
            if (same(target, looking)) {
                view = received;
            }
        });
    }

    private static void tick(MinecraftClient client) {
        WheelTarget target = client.player == null || client.currentScreen != null ? null : target(client);
        if (!same(target, looking)) {
            looking = target;
            view = null;
            sinceRequest = REFRESH_TICKS;
        }
        if (looking != null && ++sinceRequest >= REFRESH_TICKS) {
            sinceRequest = 0;
            ClientPlayNetworking.send(new PacketCrosshairHudRequest(looking));
        }
    }

    // the face looked at doesn't matter: moving across a block's faces keeps its hud
    private static boolean same(@Nullable WheelTarget a, @Nullable WheelTarget b) {
        return a == null || b == null ? a == b
            : a.kind() == b.kind() && a.pos().equals(b.pos()) && a.entityId() == b.entityId();
    }

    private static @Nullable WheelTarget target(MinecraftClient client) {
        HitResult hit = client.crosshairTarget;
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            return WheelTarget.block(block.getBlockPos(), block.getSide());
        }
        if (hit instanceof EntityHitResult entity) {
            return WheelTarget.entity(entity.getEntity().getId());
        }
        return null;
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        HudView shown = view;
        if (shown == null || client.currentScreen != null || client.options.hudHidden) {
            return;
        }
        TextRenderer font = client.textRenderer;
        boolean hasOutcome = !shown.outcome().isEmpty() || shown.outcomeSprite() != null;
        int outcomeWidth = shown.outcomeSprite() != null ? 16 : row(shown.outcome().size());
        int rowWidth = row(shown.items().size()) + (hasOutcome ? (shown.items().isEmpty() ? 0 : font.getWidth(ARROW) + 4) + outcomeWidth : 0);
        boolean hasRow = rowWidth > 0, hasText = !shown.text().getString().isEmpty(), hasBar = shown.hasProgress();
        int width = Math.max(Math.max(rowWidth, hasBar ? BAR_WIDTH : 0), hasText ? font.getWidth(shown.text()) : 0) + 2 * PAD;
        // sections stack top down: icon row, progress bar, text, two pixels apart
        int bottom = hasRow ? 16 : 0;
        int barTop = hasRow ? bottom + 2 : bottom;
        if (hasBar) bottom = barTop + BAR_HEIGHT;
        int textTop = hasRow || hasBar ? bottom + 2 : bottom;
        if (hasText) bottom = textTop + font.fontHeight;
        int height = bottom + 2 * PAD;
        int left = context.getScaledWindowWidth() / 2 + GAP, top = context.getScaledWindowHeight() / 2 - height / 2;
        panel(context, left, top, width, height);

        int x = left + PAD, y = top + PAD;
        for (ItemStack stack : shown.items()) {
            context.drawItem(stack, x, y);
            context.drawStackOverlay(font, stack, x, y);
            x += 16 + ICON_GAP;
        }
        if (hasOutcome) {
            if (!shown.items().isEmpty()) {
                context.drawTextWithShadow(font, ARROW, x + 1, y + 4, TEXT);
                x += font.getWidth(ARROW) + 4;
            }
            if (shown.outcomeSprite() != null) {
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, shown.outcomeSprite(), x, y, 16, 16);
            } else {
                for (ItemStack stack : shown.outcome()) {
                    context.drawItem(stack, x, y);
                    x += 16 + ICON_GAP;
                }
            }
        }
        if (hasBar) {
            int barWidth = width - 2 * PAD, bx = left + PAD, by = top + PAD + barTop;
            context.fill(bx, by, bx + barWidth, by + BAR_HEIGHT, BAR_BACK);
            context.fill(bx, by, bx + Math.round(barWidth * shown.progress()), by + BAR_HEIGHT, BAR_FILL);
        }
        if (hasText) {
            context.drawTextWithShadow(font, shown.text(), left + PAD, top + PAD + textTop, TEXT);
        }
    }

    private static int row(int icons) {
        return icons == 0 ? 0 : icons * 16 + (icons - 1) * ICON_GAP;
    }

    // ME's panel, faint: black outline with its corners cut, a light edge top left and a dark one bottom right
    private static void panel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x + 1, y, x + w - 1, y + 1, OUTLINE);
        context.fill(x + 1, y + h - 1, x + w - 1, y + h, OUTLINE);
        context.fill(x, y + 1, x + 1, y + h - 1, OUTLINE);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, OUTLINE);
        context.fill(x + 1, y + 1, x + w - 2, y + 2, LIGHT);
        context.fill(x + 1, y + 2, x + 2, y + h - 2, LIGHT);
        context.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, SHADOW);
        context.fill(x + w - 2, y + 1, x + w - 1, y + h - 2, SHADOW);
        context.fill(x + 2, y + 2, x + w - 2, y + h - 2, FACE);
    }
}
