package net.sevenstars.middleearth.features.regions;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.config.ClientConfigME;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class RegionsClient implements ClientFeature {
    // Time in a region before its title shows, so brushing past a border doesn't count
    private static final int SETTLE_TICKS = 30;
    // Time away from a region before its title can show again
    private static final int COOLDOWN_TICKS = 6000;

    private final Map<Region, Integer> lastVisited = new HashMap<>();
    @Nullable
    private ClientWorld world;
    @Nullable
    private Region current, entering, shown;
    private int ticks, enteredAt, shownAt;

    @Override
    public void registerClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.TITLE_AND_SUBTITLE, MiddleEarth.id("region_title"), this::render);
    }

    private void tick(MinecraftClient client) {
        // New dimension or server, so its title shows again on arrival
        if(client.world != world) {
            world = client.world;
            current = entering = shown = null;
            lastVisited.clear();
        }
        if(world == null || client.player == null || client.isPaused())
            return;
        ticks++;
        if(shown != null && ticks - shownAt >= RegionTitleRenderer.DURATION_TICKS)
            shown = null;

        Region region = Region.of(world.getBiome(client.player.getBlockPos()));
        if(region != null && region == current)
            lastVisited.put(region, ticks);
        // Not over menus or the loading screen, settling starts again after
        if(region == null || region == current || client.currentScreen != null) {
            entering = null;
            return;
        }
        if(region != entering) {
            entering = region;
            enteredAt = ticks;
        }
        // Lets the previous title finish
        if(shown != null || ticks - enteredAt < SETTLE_TICKS)
            return;

        current = region;
        entering = null;
        Integer last = lastVisited.put(region, ticks);
        if(last == null || ticks - last >= COOLDOWN_TICKS) {
            shown = region;
            shownAt = ticks;
        }
    }

    private void render(DrawContext context, RenderTickCounter tickCounter) {
        if(shown != null && ClientConfigME.ENABLE_REGION_TITLES)
            RegionTitleRenderer.render(context, shown, ticks - shownAt + tickCounter.getTickProgress(true));
    }
}
