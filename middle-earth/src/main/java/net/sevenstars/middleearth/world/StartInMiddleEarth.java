package net.sevenstars.middleearth.world;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTask;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.gen.WorldPreset;
import net.minecraft.world.rule.GameRule;
import net.minecraft.world.rule.GameRuleCategory;
import net.minecraft.world.rule.GameRules;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.network.packets.server2client.PacketForceOnboardingScreen;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

import java.util.List;
import java.util.Optional;

public class StartInMiddleEarth {
    public static final Identifier PRESET_ID = Identifier.of(MiddleEarth.MOD_ID, "middle_earth");
    public static final RegistryKey<WorldPreset> PRESET_KEY = RegistryKey.of(RegistryKeys.WORLD_PRESET, PRESET_ID);

    private static GameRule<Boolean> RULE;

    public static void register() {
        RULE = GameRuleBuilder.forBoolean(false)
                .category(GameRuleCategory.SPAWNING)
                .buildAndRegister(Identifier.of(MiddleEarth.MOD_ID, "start_in_middle_earth"));

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayerEntity && DimensionRegistryME.isInLimbo(entity.getEntityWorld())));

        // Someone who joined dead still has to pick
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if(!alive) startOnboarding(newPlayer);
        });
        ServerTickEvents.END_SERVER_TICK.register(StartInMiddleEarth::releaseFromLimbo);
    }

    // No server yet, the world is still being created
    public static void enableIfPreset(GameRules rules, boolean isPreset) {
        if(isPreset)
            rules.setValue(RULE, true, null);
    }

    public static boolean isEnabled(MinecraftServer server) {
        return server.getOverworld().getGameRules().getValue(RULE);
    }

    // Only players who have never been in the world, the rest are moved once they have joined
    public static ServerPlayerEntity.SavePos startInLimbo(MinecraftServer server, ServerPlayerEntity.SavePos saved) {
        if(saved.dimension().isPresent() || !isEnabled(server))
            return saved;
        return new ServerPlayerEntity.SavePos(Optional.of(DimensionRegistryME.LIMBO_WORLD_KEY), Optional.of(DimensionRegistryME.LIMBO_POS), Optional.of(Vec2f.ZERO));
    }

    public static void startOnboarding(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if(!isEnabled(server) || PlayerDataService.playerPassedOnboarding(player)) return;
        // Next task, since a saved mount is only loaded after the join event and would follow them into limbo
        server.send(new ServerTask(server.getTicks(), () -> {
            if(player.isDisconnected() || player.isDead()) return;
            if(!DimensionRegistryME.isInLimbo(player.getEntityWorld())) {
                PlayerDataService.saveOrigin(player);
                player.teleportTo(new TeleportTarget(server.getWorld(DimensionRegistryME.LIMBO_WORLD_KEY), DimensionRegistryME.LIMBO_POS, Vec3d.ZERO, 0, 0, TeleportTarget.NO_OP));
            }
            PacketForceOnboardingScreen.send(player);
        }));
    }

    // Given a faction by command, or the rule was turned off
    private static void releaseFromLimbo(MinecraftServer server) {
        for(ServerPlayerEntity player : List.copyOf(server.getWorld(DimensionRegistryME.LIMBO_WORLD_KEY).getPlayers())) {
            if(isEnabled(server) && !PlayerDataService.playerPassedOnboarding(player)) continue;
            if(FactionUtil.teleportToFactionSpawn(player) == null)
                DimensionRegistryME.teleportPlayerToOverworld(player);
        }
    }
}
