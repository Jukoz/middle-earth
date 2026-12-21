package net.sevenstars.middleearth.client.wheel;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.event.KeyInputHandler;
import net.sevenstars.middleearth.network.packets.client2server.PacketActionWheelRequest;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.lwjgl.glfw.GLFW;

/** The wheel key: pressing it asks the server for the wheel of whatever the crosshair is on. */
@Environment(EnvType.CLIENT)
public final class ActionWheelClient {
    public static KeyBinding wheelKey;
    // set after a request is sent or the wheel closes; held-key repeats are ignored until the key goes up
    private static boolean waitForRelease;

    private ActionWheelClient() {
    }

    public static void register() {
        wheelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.%s.action_wheel".formatted(MiddleEarth.MOD_ID),
            InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, KeyInputHandler.ME_KEY_CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(ActionWheelClient::tick);
    }

    private static void tick(MinecraftClient client) {
        if (waitForRelease && !keyDown(client)) {
            waitForRelease = false;
        }
        while (wheelKey.wasPressed()) {
            if (!waitForRelease && client.player != null && client.currentScreen == null) {
                ClientPlayNetworking.send(new PacketActionWheelRequest(target(client)));
                waitForRelease = true;
            }
        }
    }

    static void waitForRelease() {
        waitForRelease = true;
    }

    private static WheelTarget target(MinecraftClient client) {
        HitResult hit = client.crosshairTarget;
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            return WheelTarget.block(block.getBlockPos(), block.getSide());
        }
        if (hit instanceof EntityHitResult entity) {
            return WheelTarget.entity(entity.getEntity().getId());
        }
        return WheelTarget.held();
    }

    /** Whether the wheel key is down right now (key bindings don't update while a screen is open). */
    static boolean keyDown(MinecraftClient client) {
        return keyDown(client, wheelKey);
    }

    static boolean keyDown(MinecraftClient client, KeyBinding binding) {
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(binding);
        long window = client.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getCode()) == GLFW.GLFW_PRESS;
        }
        return key.getCategory() == InputUtil.Type.KEYSYM && key.getCode() != InputUtil.UNKNOWN_KEY.getCode()
            && InputUtil.isKeyPressed(client.getWindow(), key.getCode());
    }
}
