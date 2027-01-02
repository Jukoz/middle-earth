package net.sevenstars.middleearth.features.titles;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.titles.network.TitleMessagePacket;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Queue;

public class TitleMessagesClient implements ClientFeature {
    // Static so any client code can show a title without holding the feature
    private static final Queue<TitleMessage> QUEUED = new ArrayDeque<>();
    @Nullable
    private static TitleMessage shown;
    private static int age;

    // Plays after any title already showing or queued
    public static void show(TitleMessage message) {
        QUEUED.add(message);
    }

    // Whether it is showing or still queued
    public static void remove(TitleMessage message) {
        QUEUED.remove(message);
        if(message.equals(shown))
            shown = null;
    }

    @Override
    public void registerClient() {
        ClientTickEvents.END_CLIENT_TICK.register(TitleMessagesClient::tick);
        SpecialGuiElementRegistry.register(context -> new TitleElementRenderer(context.vertexConsumers()));
        HudElementRegistry.attachElementBefore(VanillaHudElements.TITLE_AND_SUBTITLE, MiddleEarth.id("title_message"), TitleMessagesClient::render);
        ClientPlayNetworking.registerGlobalReceiver(TitleMessagePacket.ID, TitleMessagePacket::process);
    }

    private static void tick(MinecraftClient client) {
        if(client.world == null) {
            shown = null;
            QUEUED.clear();
            return;
        }
        if(client.isPaused())
            return;
        if(shown != null && ++age >= TitleMessageRenderer.DURATION_TICKS)
            shown = null;
        // Not over menus or the loading screen
        if(shown == null && client.currentScreen == null && !QUEUED.isEmpty()) {
            shown = QUEUED.poll();
            age = 0;
            // UI sounds would play on while the game is paused
            client.getSoundManager().play(PositionedSoundInstance.ambient(shown.sound()));
        }
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if(shown != null)
            TitleMessageRenderer.render(context, shown, age + tickCounter.getTickProgress(true));
    }
}
