package net.sevenstars.middleearth.features.world.fellowship.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.event.KeyInputHandler;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipSyncPayload;
import org.lwjgl.glfw.GLFW;

/** Client side of fellowships: the sync receiver, the O key for the screen, and the health panel. */
@Environment(EnvType.CLIENT)
public final class FellowshipClient {
    public static KeyBinding screenKey;

    private FellowshipClient() {}

    public static void register() {
        screenKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.%s.fellowship".formatted(MiddleEarth.MOD_ID),
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, KeyInputHandler.ME_KEY_CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (screenKey.wasPressed())
                if (client.player != null && client.currentScreen == null)
                    client.setScreen(new FellowshipScreen());
        });
        ClientPlayNetworking.registerGlobalReceiver(FellowshipSyncPayload.ID, (payload, context) -> {
            ClientFellowship.set(payload);
            if (MinecraftClient.getInstance().currentScreen instanceof FellowshipScreen screen)
                screen.refresh();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientFellowship.clear());
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, MiddleEarth.id("fellowship_panel"), FellowshipHud::render);
    }
}
