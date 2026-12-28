package net.sevenstars.middleearth.event;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.network.packets.client2server.HoodStateTogglePacket;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class KeyInputHandler {

    public static final KeyBinding.Category ME_KEY_CATEGORY = KeyBinding.Category.create(Identifier.of(MiddleEarth.MOD_ID, "me"));
    public static final String ME_KEY_HOOD_STATE_TOGGLE = "key.%s.hood_state_toggle".formatted(MiddleEarth.MOD_ID);
    public static final String ME_KEY_MAP_TELEPORT = "key.%s.map_teleport".formatted(MiddleEarth.MOD_ID);
    public static final String ME_KEY_MAP_FULLSCREEN_TOGGLE = "key.%s.map_fullscreen_toggle".formatted(MiddleEarth.MOD_ID);

    public static KeyBinding hoodStateToggleKey;
    // Used in MapScreen
    public static KeyBinding mapTeleportKey;
    public static KeyBinding mapFullscreenToggle;
    private static boolean hoodKeyHeld;

    public static void registerKeyInputs(){
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean tapped = false;
            while(hoodStateToggleKey.wasPressed())
                tapped = true;
            // Holding the key down repeats its presses
            if(tapped && !hoodKeyHeld) {
                assert client.player != null;
                ClientPlayNetworking.send(HoodStateTogglePacket.INSTANCE);
            }
            hoodKeyHeld = hoodStateToggleKey.isPressed();
        });
    }

    public static void register(){
        hoodStateToggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                ME_KEY_HOOD_STATE_TOGGLE,
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                ME_KEY_CATEGORY
        ));

        mapTeleportKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                ME_KEY_MAP_TELEPORT,
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_N,
                ME_KEY_CATEGORY
        ));

        mapFullscreenToggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                ME_KEY_MAP_FULLSCREEN_TOGGLE,
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                ME_KEY_CATEGORY
        ));

        registerKeyInputs();
    }
}
