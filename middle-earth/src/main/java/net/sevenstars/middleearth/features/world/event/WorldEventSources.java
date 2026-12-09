package net.sevenstars.middleearth.features.world.event;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.registry.Regions;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Fires player action events from Fabric events, the world mixins and a once-a-second region check. */
public final class WorldEventSources {
    private static final int REGION_CHECK_INTERVAL = 20;
    private static final Map<UUID, Identifier> CURRENT_REGION = new HashMap<>();

    private WorldEventSources() {}

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getAttacker() instanceof ServerPlayerEntity player && WorldEventBus.wants(WorldEventType.KILL, player.getUuid()))
                WorldEventBus.fire(WorldEvent.kill(player, entity));
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayerEntity serverPlayer)
                block(WorldEventType.BLOCK_BREAK, serverPlayer, pos, state);
        });
        ServerTickEvents.END_SERVER_TICK.register(WorldEventSources::checkRegions);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            CURRENT_REGION.remove(handler.getPlayer().getUuid());
            WorldEventBus.forget(handler.getPlayer().getUuid());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            CURRENT_REGION.clear();
            WorldEventBus.clearPlayers();
        });
    }

    public static void pickup(ServerPlayerEntity player, Item item, int count) {
        if (count > 0 && WorldEventBus.wants(WorldEventType.PICKUP, player.getUuid()))
            WorldEventBus.fire(WorldEvent.item(WorldEventType.PICKUP, player, new ItemStack(item, count)));
    }

    public static void crafted(PlayerEntity player, ItemStack stack, int amount) {
        if (player instanceof ServerPlayerEntity serverPlayer && amount > 0 && WorldEventBus.wants(WorldEventType.CRAFT, player.getUuid()))
            WorldEventBus.fire(WorldEvent.item(WorldEventType.CRAFT, serverPlayer, stack.copyWithCount(amount)));
    }

    public static void block(WorldEventType type, ServerPlayerEntity player, BlockPos pos, BlockState state) {
        if (WorldEventBus.wants(type, player.getUuid()))
            WorldEventBus.fire(WorldEvent.block(type, player, pos, state));
    }

    public static void withNpc(WorldEventType type, ServerPlayerEntity player, Entity npc, ItemStack stack) {
        if (WorldEventBus.wants(type, player.getUuid()))
            WorldEventBus.fire(WorldEvent.withEntity(type, player, npc, stack));
    }

    private static void checkRegions(MinecraftServer server) {
        if (server.getTicks() % REGION_CHECK_INTERVAL != 0 || Regions.isEmpty())
            return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            Identifier region = player.getEntityWorld().getRegistryKey() == DimensionRegistryME.ME_WORLD_KEY
                    ? Regions.at(player.getBlockX(), player.getBlockZ()) : null;
            Identifier previous = region == null ? CURRENT_REGION.remove(player.getUuid()) : CURRENT_REGION.put(player.getUuid(), region);
            if (region != null && !Objects.equals(region, previous) && WorldEventBus.wants(WorldEventType.REGION_ENTER, player.getUuid()))
                WorldEventBus.fire(WorldEvent.region(player, region));
        }
    }
}
