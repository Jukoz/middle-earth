package net.sevenstars.middleearth.features.titles;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Queue;

public class TitleMessagesClient implements ClientFeature {
    private record TitleMessage(Text title, Text subtitle, TitleDivider divider) {}

    // Static so any client code can show a title without holding the feature
    private static final Queue<TitleMessage> QUEUED = new ArrayDeque<>();
    @Nullable
    private static TitleMessage shown;
    private static int ticks, shownAt;

    // Plays after any title already showing or queued
    public static void show(Text title, Text subtitle, TitleDivider divider) {
        QUEUED.add(new TitleMessage(title, subtitle, divider));
    }

    @Override
    public void registerClient() {
        ClientTickEvents.END_CLIENT_TICK.register(TitleMessagesClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            shown = null;
            QUEUED.clear();
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.TITLE_AND_SUBTITLE, MiddleEarth.id("title_message"), TitleMessagesClient::render);
    }

    private static void tick(MinecraftClient client) {
        if(client.world == null || client.isPaused())
            return;
        ticks++;
        if(shown != null && ticks - shownAt >= TitleMessageRenderer.DURATION_TICKS)
            shown = null;
        // Not over menus or the loading screen
        if(shown == null && client.currentScreen == null && !QUEUED.isEmpty()) {
            shown = QUEUED.poll();
            shownAt = ticks;
        }
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if(shown != null)
            TitleMessageRenderer.render(context, shown.title(), shown.subtitle(), shown.divider(),
                    ticks - shownAt + tickCounter.getTickProgress(true));
    }
}
