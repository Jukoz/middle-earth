package net.sevenstars.middleearth.features.smithing.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AnvilClicks;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AnvilGrip;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlockEntity;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.network.packets.client2server.PacketAnvilGrip;
import net.sevenstars.middleearth.network.packets.client2server.PacketForgeHold;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeClicks;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeHold;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeStation;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.util.InputUtil;

/**
 * The client half of anvil and forge clicks. Vanilla repeats a held right-click every 4 ticks; here each press does one
 * action at most. With tongs that could grip (an anvil) or hold a piece in the fire (a forge) a press waits TAP_TICKS:
 * let go sooner and it is the normal click, hold on and it becomes the grip (AnvilGrip) or hold (ForgeHold). Meanwhile
 * the smith stands still, after stepping to working distance (StepIn).
 */
@Environment(EnvType.CLIENT)
public final class AnvilGripClient {
    private static final int TAP_TICKS = 5;

    private static boolean pressUsed;
    private static boolean replaying;
    private static @Nullable BlockHitResult pending;
    private static int pendingTicks;
    private static @Nullable BlockPos gripping;
    private static boolean pendingForge, forge;

    private AnvilGripClient() {}

    /** The anvil or forge this client is gripping or holding at, or null. */
    public static @Nullable BlockPos grippedAt() {
        return gripping;
    }

    public static boolean gripping() {
        return gripping != null;
    }

    public static @Nullable BlockPos grippedAnvil() {
        return forge ? null : gripping;
    }

    /** The forge (its block entity's block) the piece is held in. */
    public static @Nullable BlockPos heldForge() {
        return forge ? gripping : null;
    }

    public static void register() {
        AnvilClicks.clientUse = AnvilGripClient::use;
        ForgeClicks.clientUse = AnvilGripClient::forgeUse;
        ClientTickEvents.END_CLIENT_TICK.register(AnvilGripClient::tick);
        StepIn.register();
        TongsHolds.register();
    }

    private static ActionResult use(PlayerEntity player, BlockHitResult hit) {
        if (replaying) return RefineryTongsItem.swingOffHand(player.getEntityWorld(), player);
        if (pressUsed || pending != null || gripping != null) return ActionResult.FAIL;
        pressUsed = true;
        if (AnvilGrip.canGrip(player) && grippable(player, hit.getBlockPos())) {
            pending = hit;
            pendingForge = false;
            pendingTicks = 0;
            return ActionResult.FAIL; // decided in tick: a tap replays the click, a hold grips
        }
        return AnvilClicks.offHandTongs(player) ? RefineryTongsItem.swingOffHand(player.getEntityWorld(), player) : ActionResult.SUCCESS;
    }

    private static ActionResult forgeUse(PlayerEntity player, BlockHitResult hit) {
        World world = player.getEntityWorld();
        if (replaying) return ForgeClicks.swing(world, player);
        if (pressUsed || pending != null || gripping != null) return ActionResult.FAIL;
        pressUsed = true;
        if (ForgeClicks.tapOrHold(world, player, hit)) {
            pending = hit;
            pendingForge = true;
            pendingTicks = 0;
            return ActionResult.FAIL;
        }
        return ForgeClicks.act(world, player, hit) ? ForgeClicks.swing(world, player) : ActionResult.FAIL;
    }

    /** What to hold: the piece or cold stack on the anvil with the tongs empty, or the tongs' piece over an empty anvil. */
    private static boolean grippable(PlayerEntity player, BlockPos pos) {
        if (!(player.getEntityWorld().getBlockEntity(pos) instanceof ShapingAnvilBlockEntity anvil)) return false;
        ItemStack on = anvil.getStack(0);
        ItemStack held = RefineryTongsItem.held(player.getOffHandStack());
        return on.isEmpty() ? !held.isEmpty() : held.isEmpty();
    }

    private static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null) {
            pending = null;
            gripping = null;
            forge = false;
            return;
        }
        boolean held = client.options.useKey.isPressed();
        if (!held) pressUsed = false;
        // a screen (the shape wheel) unpresses key bindings; a grip follows the physical button instead
        boolean holding = held || physicallyHeld(client);

        if (pending != null) {
            if (!held) {
                BlockHitResult hit = pending;
                pending = null;
                replaying = true;
                try {
                    client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
                } finally {
                    replaying = false;
                }
            } else if (++pendingTicks >= TAP_TICKS) {
                forge = pendingForge;
                gripping = pending.getBlockPos();
                pending = null;
                if (forge) {
                    ForgeStation station = ForgeStation.at(player.getEntityWorld(), gripping);
                    ClientPlayNetworking.send(new PacketForgeHold(gripping, true));
                    if (station == null) {
                        gripping = null;
                    } else {
                        gripping = station.self().getPos();
                        Vec3d anchor = station.holdAnchor();
                        StepIn.start(player, new Vec3d(anchor.x, gripping.getY() + 0.5, anchor.z), StepIn.STAND_AT_FIRE, anchor, false);
                    }
                } else {
                    ClientPlayNetworking.send(new PacketAnvilGrip(gripping, true));
                    Vec3d top = Vec3d.ofCenter(gripping).add(0, 0.5, 0);
                    StepIn.start(player, Vec3d.ofCenter(gripping), StepIn.STAND_AT_ANVIL, top, true);
                }
            }
        }

        if (gripping != null) {
            boolean can = forge ? ForgeHold.canHold(player, ForgeHold.tongsHand(player)) : AnvilGrip.canGrip(player);
            if (!holding || !can) {
                ClientPlayNetworking.send(forge ? new PacketForgeHold(gripping, false) : new PacketAnvilGrip(gripping, false));
                // a shape wheel opened during the grip and left without a pick goes with it
                if (!forge && client.currentScreen instanceof net.sevenstars.middleearth.client.wheel.ActionWheelScreen wheel) wheel.close();
                gripping = null;
                forge = false;
                StepIn.stop();
                return;
            }
            Vec3d velocity = player.getVelocity();
            player.setVelocity(0, velocity.y, 0);
        }
    }

    private static boolean physicallyHeld(MinecraftClient client) {
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(client.options.useKey);
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            return org.lwjgl.glfw.GLFW.glfwGetMouseButton(client.getWindow().getHandle(), key.getCode()) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        }
        return key.getCategory() == InputUtil.Type.KEYSYM
            && InputUtil.isKeyPressed(client.getWindow(), key.getCode());
    }
}
