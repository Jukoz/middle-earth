package net.sevenstars.middleearth.features.regions;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.config.ClientConfigME;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class RegionsClient implements ClientFeature {
    // The divider line, on a soft shadow that keeps the text readable against a bright sky
    private static final Identifier BACKGROUND = MiddleEarth.id("hud/region_title");
    private static final int BACKGROUND_WIDTH = 321;
    private static final int BACKGROUND_HEIGHT = 101;
    private static final int NAME_COLOR = 0xF2D9A0;
    private static final int SUBTITLE_COLOR = 0xEFE6D2;
    private static final float NAME_SCALE = 2;

    // In ticks
    private static final int FADE = 20;
    private static final int DURATION = 100;
    // How long to stay in a region before its title shows, so that borders don't flicker
    private static final int SETTLE = 30;
    private static final int REPEAT_DELAY = 6000;

    private final Map<Region, Integer> lastShown = new HashMap<>();
    @Nullable
    private Region current, entering, shown;
    private int ticks, enteredAt, shownAt;

    @Override
    public void registerClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.TITLE_AND_SUBTITLE, MiddleEarth.id("region_title"), this::render);
    }

    private void tick(MinecraftClient client) {
        if(client.player == null || client.world == null) {
            current = entering = shown = null;
            lastShown.clear();
            return;
        }
        ticks++;
        if(shown != null && ticks - shownAt >= DURATION)
            shown = null;

        Region region = Region.of(client.world.getBiome(client.player.getBlockPos()));
        // Also waits for the loading screen to close
        if(region == null || region == current || client.currentScreen != null) {
            entering = null;
            return;
        }
        if(region != entering) {
            entering = region;
            enteredAt = ticks;
        }
        if(ticks - enteredAt < SETTLE)
            return;

        current = region;
        Integer last = lastShown.get(region);
        if(ClientConfigME.ENABLE_REGION_TITLES && (last == null || ticks - last >= REPEAT_DELAY)) {
            lastShown.put(region, ticks);
            shown = region;
            shownAt = ticks;
        }
    }

    private void render(DrawContext context, RenderTickCounter tickCounter) {
        if(shown == null)
            return;
        float age = ticks - shownAt + tickCounter.getTickProgress(false);
        float alpha = MathHelper.clamp(Math.min(age, DURATION - age) / FADE, 0, 1);

        TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
        int centerX = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 4;

        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND, centerX - BACKGROUND_WIDTH / 2, y - 30, BACKGROUND_WIDTH, BACKGROUND_HEIGHT, alpha);

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(centerX, y);
        context.getMatrices().scale(NAME_SCALE, NAME_SCALE);
        context.drawCenteredTextWithShadow(textRenderer, shown.name(), 0, 0, ColorHelper.withAlpha(alpha, NAME_COLOR));
        context.getMatrices().popMatrix();

        context.drawCenteredTextWithShadow(textRenderer, shown.subtitle(), centerX, y + 31, ColorHelper.withAlpha(alpha, SUBTITLE_COLOR));
    }
}
