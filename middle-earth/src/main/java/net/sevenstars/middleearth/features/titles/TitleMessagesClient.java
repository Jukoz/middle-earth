package net.sevenstars.middleearth.features.titles;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Queue;

public class TitleMessagesClient implements ClientFeature {
    // Static so any client code can show a title without holding the feature
    private static final Queue<QueuedTitle> QUEUED = new ArrayDeque<>();
    @Nullable
    private static TitleMessage shown;
    private static int age;

    // Plays after any title already showing or queued
    public static void show(TitleMessage message) {
        show(message, null);
    }

    // The sound starts with the title, not when it is queued
    public static void show(TitleMessage message, @Nullable SoundEvent sound) {
        QUEUED.add(new QueuedTitle(message, sound));
    }

    @Override
    public void registerClient() {
        ClientTickEvents.END_CLIENT_TICK.register(TitleMessagesClient::tick);
        SpecialGuiElementRegistry.register(context -> new TitleElementRenderer(context.vertexConsumers()));
        HudElementRegistry.attachElementBefore(VanillaHudElements.TITLE_AND_SUBTITLE, MiddleEarth.id("title_message"), TitleMessagesClient::render);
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
            QueuedTitle next = QUEUED.poll();
            shown = next.message();
            age = 0;
            // UI sounds would play on while the game is paused
            if(next.sound() != null)
                client.getSoundManager().play(PositionedSoundInstance.ambient(next.sound()));
        }
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if(shown != null)
            TitleMessageRenderer.render(context, shown, age + tickCounter.getTickProgress(true));
    }

    private record QueuedTitle(TitleMessage message, @Nullable SoundEvent sound) {}
}
