package net.sevenstars.middleearth.features.regions;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.config.ClientConfigME;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class RegionsClient implements ClientFeature {
    // Require a stable region before announcing a border crossing.
    private static final int SETTLE_TICKS = 30;
    private static final int REPEAT_DELAY_TICKS = 6000;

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
        if(shown != null && ticks - shownAt >= RegionTitleRenderer.DURATION_TICKS)
            shown = null;

        Region region = Region.of(client.world.getBiome(client.player.getBlockPos()));
        if(region == null || region == current || client.currentScreen != null) {
            entering = null;
            return;
        }
        if(region != entering) {
            entering = region;
            enteredAt = ticks;
        }
        if(ticks - enteredAt < SETTLE_TICKS)
            return;

        current = region;
        entering = null;
        if(!ClientConfigME.ENABLE_REGION_TITLES)
            return;

        Integer last = lastShown.get(region);
        if(last != null && ticks - last < REPEAT_DELAY_TICKS)
            return;

        lastShown.put(region, ticks);
        shown = region;
        shownAt = ticks;
    }

    private void render(DrawContext context, RenderTickCounter tickCounter) {
        if(shown != null)
            RegionTitleRenderer.render(context, shown, ticks - shownAt + tickCounter.getTickProgress(false));
    }
}
