package net.sevenstars.middleearth.features.smithing.block.forge;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlock;
import net.sevenstars.middleearth.features.smithing.heat.HeatSource;
import net.sevenstars.middleearth.features.smithing.item.ShapingProgressComponent;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.item.items.rings.RingItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Holding a piece in a forge's fire with tongs (holding right-click): fast heating to full while the fire burns,
 * faster still while a bellows blows on it, which the smith can pump with a left-click meanwhile. Like the anvil grip
 * it is this mod's own state, so the smith stands still and the other hand stays free. The client reports start and
 * end (PacketForgeHold); every hold is re-checked here each tick. Held at full heat a piece reaches welding heat, and
 * held too long past that it scales (see {@link #weld}). Server thread only.
 */
public final class ForgeHold {
    private static final Identifier MODIFIER = MiddleEarth.id("forge_hold");

    private record Hold(RegistryKey<World> world, BlockPos pos, Hand hand) {
    }

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();
    private static final Map<UUID, Float> HEAT = new HashMap<>();
    // welding heat: ticks held at full heat (or since scaling began), and the holds whose piece is scaling
    private static final Map<UUID, Integer> AT_WELD = new HashMap<>();
    private static final Set<UUID> SCALING = new HashSet<>();
    private static final int WELD_GRACE = 20, SCALE_EVERY = 10, SCALE_LOSS = 10, SCALED_HEAT = 100;
    private static final int SCALE_COLOUR = 0x2B2420;

    /** The forge (its block entity's block) a player holds a piece in, synced to everyone for the pose. Never saved. */
    public static final AttachmentType<BlockPos> HOLDING = AttachmentRegistry.<BlockPos>builder()
        .syncWith(BlockPos.PACKET_CODEC, AttachmentSyncPredicate.all())
        .buildAndRegister(MiddleEarth.id("forge_holding"));

    private ForgeHold() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ForgeHold::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> end(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            AT_WELD.clear();
            SCALING.clear();
        });
        // while holding, a left-click on a bellows pumps it instead of breaking it
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (player.getAttached(HOLDING) == null || !(world.getBlockState(pos).getBlock() instanceof BellowsBlock bellows)) {
                return ActionResult.PASS;
            }
            if (!world.isClient()) bellows.pump(world, pos, world.getBlockState(pos), player);
            return ActionResult.SUCCESS;
        });
    }

    /** The hand whose tongs would hold a piece here: the main hand's, else the off hand's. */
    public static @Nullable Hand tongsHand(PlayerEntity player) {
        if (RefineryTongsItem.isTongs(player.getMainHandStack())) return Hand.MAIN_HAND;
        return RefineryTongsItem.isTongs(player.getOffHandStack()) ? Hand.OFF_HAND : null;
    }

    /** Tongs with a piece that heats, on foot. */
    public static boolean canHold(PlayerEntity player, @Nullable Hand hand) {
        return hand != null && RefineryTongsItem.isTongs(player.getStackInHand(hand))
            && RefineryTongsItem.heatable(RefineryTongsItem.held(player.getStackInHand(hand)))
            && !player.getAbilities().flying && !player.hasVehicle() && player.isAlive();
    }

    public static boolean heldAt(World world, BlockPos pos) {
        for (Hold hold : HOLDS.values()) {
            if (hold.pos.equals(pos) && hold.world == world.getRegistryKey()) return true;
        }
        return false;
    }

    public static boolean holds(PlayerEntity player) {
        return HOLDS.containsKey(player.getUuid());
    }

    public static void start(ServerPlayerEntity player, BlockPos clicked) {
        end(player);
        ServerWorld world = player.getEntityWorld();
        if (!player.canInteractWithBlockAt(clicked, 1.0) || !world.isChunkLoaded(clicked)) return;
        Hand hand = tongsHand(player);
        if (!canHold(player, hand)) return;
        ForgeStation station = ForgeStation.at(world, clicked);
        if (station == null) return;
        BlockPos pos = station.self().getPos().toImmutable();
        HOLDS.put(player.getUuid(), new Hold(world.getRegistryKey(), pos, hand));
        HEAT.put(player.getUuid(), (float) RefineryTongsItem.temperature(RefineryTongsItem.held(player.getStackInHand(hand))));
        player.setAttached(HOLDING, pos);
        hold(player, EntityAttributes.MOVEMENT_SPEED);
        hold(player, EntityAttributes.JUMP_STRENGTH);
        world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.6F, 1.3F);
    }

    public static void end(ServerPlayerEntity player) {
        HEAT.remove(player.getUuid());
        AT_WELD.remove(player.getUuid());
        SCALING.remove(player.getUuid());
        if (HOLDS.remove(player.getUuid()) == null) return;
        player.removeAttached(HOLDING);
        release(player, EntityAttributes.MOVEMENT_SPEED);
        release(player, EntityAttributes.JUMP_STRENGTH);
    }

    private static void tick(MinecraftServer server) {
        if (HOLDS.isEmpty()) return;
        List<ServerPlayerEntity> ended = new ArrayList<>();
        for (Map.Entry<UUID, Hold> entry : HOLDS.entrySet()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            Hold hold = entry.getValue();
            if (player == null) continue; // the disconnect event already cleans up
            ForgeStation station = player.getEntityWorld().getRegistryKey() == hold.world ? ForgeStation.at(player.getEntityWorld(), hold.pos) : null;
            if (station == null || !canHold(player, hold.hand) || !player.canInteractWithBlockAt(hold.pos, 2.0)) {
                ended.add(player);
                continue;
            }
            if (station.burning()) {
                heat(player, hold.hand, ForgeStation.heldRate(station.bellowsBoosted()) * station.speed(), station.heldCap());
                weld(player, hold, station.self().getPos());
            }
            // a pump each time the bellows has sprung back
            BlockPos bellows = station.workedBellows();
            if (bellows != null && player.getEntityWorld().getBlockState(bellows).getBlock() instanceof BellowsBlock block) {
                block.pump(player.getEntityWorld(), bellows, player.getEntityWorld().getBlockState(bellows), player);
            }
        }
        ended.forEach(ForgeHold::end);
        HOLDS.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
    }

    /**
     * Welding heat: a piece held at full forge heat ({@link HeatSource#KEPT_MAX}) gets a grace of {@link #WELD_GRACE}
     * ticks, sparking white. Held on past that, it scales: dark flakes, smoke and a hiss, its heat falls back to
     * {@link #SCALED_HEAT} and every {@link #SCALE_EVERY} ticks it loses {@link #SCALE_LOSS} shaping progress until it
     * is taken out. A piece not yet struck only loses the extra heat. Rings never weld.
     */
    private static void weld(ServerPlayerEntity player, Hold hold, BlockPos forge) {
        ItemStack tongs = player.getStackInHand(hold.hand);
        ItemStack piece = RefineryTongsItem.held(tongs);
        UUID id = player.getUuid();
        boolean scaling = SCALING.contains(id);
        if (piece.getItem() instanceof RingItem || !scaling && RefineryTongsItem.temperature(piece) < HeatSource.KEPT_MAX) {
            AT_WELD.remove(id);
            return;
        }
        int ticks = AT_WELD.merge(id, 1, Integer::sum);
        ServerWorld world = player.getEntityWorld();
        double x = forge.getX() + 0.5, y = forge.getY() + 1.0, z = forge.getZ() + 0.5;
        if (!scaling) {
            if (ticks % 4 == 0) world.spawnParticles(ParticleTypes.FIREWORK, x, y, z, 2, 0.15, 0.1, 0.15, 0.04);
            if (ticks <= WELD_GRACE) return;
            SCALING.add(id);
            AT_WELD.put(id, 0);
            ticks = 0;
        }
        if (ticks % SCALE_EVERY != 0) return;
        var progress = piece.get(DataComponentTypesME.SHAPING_PROGRESS);
        if (progress != null && progress.done() > 0) {
            piece.set(DataComponentTypesME.SHAPING_PROGRESS, new ShapingProgressComponent(progress.target(), Math.max(0, progress.done() - SCALE_LOSS), progress.needed()));
        }
        piece.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(SCALED_HEAT));
        HEAT.put(id, (float) SCALED_HEAT);
        RefineryTongsItem.hold(tongs, piece);
        world.spawnParticles(new DustParticleEffect(SCALE_COLOUR, 1.2F), x, y, z, 10, 0.2, 0.1, 0.2, 0.02);
        world.spawnParticles(ParticleTypes.SMOKE, x, y, z, 6, 0.2, 0.1, 0.2, 0.02);
        world.playSound(null, forge, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.5F, 1.6F);
    }

    private static void heat(ServerPlayerEntity player, Hand hand, float rate, float cap) {
        ItemStack tongs = player.getStackInHand(hand);
        ItemStack piece = RefineryTongsItem.held(tongs);
        // a scaling piece is past its weld: it stays at the heat it fell back to until it is taken out
        if (SCALING.contains(player.getUuid())) return;
        float now = Math.max(HEAT.getOrDefault(player.getUuid(), 0F), RefineryTongsItem.temperature(piece));
        float heat = now >= cap ? now : Math.min(cap, now + rate);
        HEAT.put(player.getUuid(), heat);
        if ((int) heat != RefineryTongsItem.temperature(piece)) {
            piece.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent((int) heat));
            RefineryTongsItem.hold(tongs, piece);
        }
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
