package net.sevenstars.middleearth.features.smithing.block.shapingAnvil;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.item.SmithingHammerItem;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelTarget;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gripping a piece on an anvil with tongs in the off hand (holding right-click) while the main hand hammers. The grip
 * is this mod's own state, not vanilla item use, so hammer strikes still go through; gripped strikes need less charge
 * and the smith stands still. Tongs that bring a piece to an empty anvil lay it on the face for the grip and take it
 * back on release. The client reports start and end (PacketAnvilGrip); every grip is re-checked here each tick.
 * Server thread only.
 */
public final class AnvilGrip {
    private static final Identifier MODIFIER = MiddleEarth.id("anvil_grip");
    /** Hammer charge a gripped strike needs, against 0.9 otherwise: about 25% sooner. */
    public static final float GRIPPED_CHARGE = 0.675F;

    private record Grip(RegistryKey<World> world, BlockPos pos, boolean brought) {
    }

    private static final Map<UUID, Grip> GRIPS = new HashMap<>();

    /** The anvil a player grips at, synced to everyone so the pose shows (TongsPose). Never saved. */
    public static final AttachmentType<BlockPos> GRIPPING = AttachmentRegistry.<BlockPos>builder()
        .syncWith(BlockPos.PACKET_CODEC, AttachmentSyncPredicate.all())
        .buildAndRegister(MiddleEarth.id("anvil_gripping"));

    private AnvilGrip() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(AnvilGrip::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> end(handler.player));
    }

    public static boolean grips(PlayerEntity player, BlockPos pos) {
        Grip grip = GRIPS.get(player.getUuid());
        return grip != null && grip.pos.equals(pos) && grip.world == player.getEntityWorld().getRegistryKey();
    }

    /** Another smith holds the piece on this anvil. */
    public static boolean heldByOther(PlayerEntity player, World world, BlockPos pos) {
        for (Map.Entry<UUID, Grip> entry : GRIPS.entrySet()) {
            Grip grip = entry.getValue();
            if (!entry.getKey().equals(player.getUuid()) && grip.pos.equals(pos) && grip.world == world.getRegistryKey()) return true;
        }
        return false;
    }

    /** Off-hand tongs, a free or hammer hand, on foot and within reach. */
    public static boolean canGrip(PlayerEntity player) {
        ItemStack main = player.getMainHandStack();
        return RefineryTongsItem.isTongs(player.getOffHandStack()) && !RefineryTongsItem.isTongs(main)
            && (main.isEmpty() || main.getItem() instanceof SmithingHammerItem)
            && !player.getAbilities().flying && !player.hasVehicle() && player.isAlive();
    }

    public static void start(ServerPlayerEntity player, BlockPos pos) {
        end(player);
        ServerWorld world = player.getEntityWorld();
        if (!canGrip(player) || !player.canInteractWithBlockAt(pos, 1.0)
            || !(world.getBlockEntity(pos) instanceof ShapingAnvilBlockEntity anvil)) {
            return;
        }
        if (heldByOther(player, world, pos)) {
            player.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.in_use"), true);
            return;
        }
        ItemStack tongs = player.getOffHandStack();
        ItemStack held = RefineryTongsItem.held(tongs);
        ItemStack on = anvil.getStack(0);
        boolean brought;
        if (on.isEmpty() && !held.isEmpty()) {
            if (!AnvilClicks.mayGrip(player, tongs, held)) return;
            anvil.setStack(0, held.copy());
            tongs.remove(DataComponentTypes.CONTAINER);
            brought = true;
        } else if (!on.isEmpty() && held.isEmpty()) {
            // a cold stack is held where it lies, like a single piece
            if (!AnvilClicks.mayGrip(player, tongs, on)) return;
            brought = false;
        } else {
            if (!on.isEmpty()) player.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.full"), true);
            return;
        }
        GRIPS.put(player.getUuid(), new Grip(world.getRegistryKey(), pos.toImmutable(), brought));
        player.setAttached(GRIPPING, pos.toImmutable());
        hold(player, EntityAttributes.MOVEMENT_SPEED);
        hold(player, EntityAttributes.JUMP_STRENGTH);
        world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.6F, 1.3F);
        if (anvil.needsShape(world)) {
            ActionWheels.open(player, WheelTarget.block(pos, Direction.UP));
        }
    }

    public static void end(ServerPlayerEntity player) {
        Grip grip = GRIPS.remove(player.getUuid());
        if (grip == null) return;
        player.removeAttached(GRIPPING);
        release(player, EntityAttributes.MOVEMENT_SPEED);
        release(player, EntityAttributes.JUMP_STRENGTH);
        if (!grip.brought || player.getEntityWorld().getRegistryKey() != grip.world) return;
        // the piece goes back into the tongs that brought it, if they are still there and free; else it stays put
        ItemStack tongs = player.getOffHandStack();
        if (player.getEntityWorld().getBlockEntity(grip.pos) instanceof ShapingAnvilBlockEntity anvil
            && anvil.getStack(0).getCount() == 1 && RefineryTongsItem.isTongs(tongs) && RefineryTongsItem.held(tongs).isEmpty()) {
            RefineryTongsItem.hold(tongs, anvil.removeStack(0));
            anvil.update();
        }
    }

    private static void tick(MinecraftServer server) {
        if (GRIPS.isEmpty()) return;
        List<ServerPlayerEntity> ended = new ArrayList<>();
        for (Map.Entry<UUID, Grip> entry : GRIPS.entrySet()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            Grip grip = entry.getValue();
            if (player == null) continue; // the disconnect event already cleans up
            if (player.getEntityWorld().getRegistryKey() != grip.world || !canGrip(player)
                || !player.canInteractWithBlockAt(grip.pos, 1.0)
                || !(player.getEntityWorld().getBlockEntity(grip.pos) instanceof ShapingAnvilBlockEntity anvil)
                || anvil.getStack(0).isEmpty()) {
                ended.add(player);
            }
        }
        ended.forEach(AnvilGrip::end);
        GRIPS.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
    }

    private static void hold(PlayerEntity player, RegistryEntry<EntityAttribute> attribute) {
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);
        if (instance != null && !instance.hasModifier(MODIFIER)) {
            instance.addTemporaryModifier(new EntityAttributeModifier(MODIFIER, -1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void release(PlayerEntity player, RegistryEntry<EntityAttribute> attribute) {
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);
        if (instance != null) instance.removeModifier(MODIFIER);
    }
}
