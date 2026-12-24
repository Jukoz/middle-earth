package net.sevenstars.middleearth.common.weather;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.entity.BlockEntity;
import net.sevenstars.middleearth.block.special.SkeletonBlock;
import net.sevenstars.middleearth.config.WeatherConfigME;
import net.sevenstars.middleearth.block.special.remains.RemainsBlockEntity;
import net.sevenstars.middleearth.features.dunes.DesertRemains;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;

import java.util.List;
import java.util.Locale;

/**
 * What the desert does to a player out in it, checked once a second on the server.
 * Heat over the configured threshold drains hunger faster, half as fast under headwear; shade or a roof stops it.
 * Inside a sandstorm or haboob (WeatherFronts.dust) the wind slows and shoves the player,
 * and mobs further off than they can see lose their target. Desert remains near the player drift over or blow clear.
 * /weather sandstorm|haboob calls one in on the wind (DustStorms), and only works standing in the desert.
 */
public final class DesertWeather {
    private static final float HEAT_SPAN = 10;
    private static final float STORM_FROM = 0.3f, BLIND_FROM = 0.5f;
    private static final double LOSE_RANGE = 48;
    private static final int DRIFT_EVERY = 100, DRIFT_CHUNKS = 3;
    private static final float DRIFT_CHANCE = 0.012f;
    // a called storm's front starts this far upwind: about two minutes off
    private static final double CALL_LEAD = 150;

    private DesertWeather() {
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(DesertWeather::tick);
        PayloadTypeRegistry.playS2C().register(DustStorms.Payload.ID, DustStorms.Payload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> {
            if (ServerPlayNetworking.canSend(handler.player, DustStorms.Payload.ID)) sender.sendPacket(new DustStorms.Payload(DustStorms.forced()));
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
            var root = CommandManager.literal("weather").requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK));
            for (DustStorms.Kind k : DustStorms.Kind.values()) {
                String name = k.name().toLowerCase(Locale.ROOT);
                root.then(CommandManager.literal(name).executes(c -> call(c.getSource(), k, name)));
            }
            dispatcher.register(root);
        });
    }

    private static int call(ServerCommandSource src, DustStorms.Kind kind, String name) {
        ServerWorld w = src.getWorld();
        BlockPos pos = BlockPos.ofFloored(src.getPosition());
        if (!DimensionRegistryME.isInMiddleEarth(w) || !ClimateData.of(w.getBiome(pos).getKey().orElse(null)).desert()) {
            src.sendError(Text.literal("Unable to set weather"));
            return 0;
        }
        long tick = w.getTime();
        DustStorms.setForced(DustStorms.withForced(DustStorms.call(kind, pos.getX(), pos.getZ(), tick, CALL_LEAD), tick));
        sync(w.getServer());
        src.sendFeedback(() -> Text.literal("A " + name + " is coming in on the wind: it reaches you in about 2 minutes"), true);
        return 1;
    }

    /** /weather auto: drop the called storms */
    public static void clearCalled(MinecraftServer server) {
        DustStorms.setForced(List.of());
        sync(server);
    }

    private static void sync(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (ServerPlayNetworking.canSend(p, DustStorms.Payload.ID)) ServerPlayNetworking.send(p, new DustStorms.Payload(DustStorms.forced()));
        }
    }

    private static void tick(ServerWorld world) {
        if (world.getTime() % 20 != 0 || !DimensionRegistryME.isInMiddleEarth(world)) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || player.isCreative()) continue;
            BlockPos pos = player.getBlockPos();
            if (!world.isSkyVisible(pos.up())) continue;
            heat(world, player, pos);
            storm(world, player);
        }
    }

    private static void heat(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        if (!world.isDay() || player.hasStatusEffect(net.sevenstars.middleearth.features.entjars.EntJars.REFRESHED)) return;
        float over = (Climate.at(world, pos) - WeatherConfigME.DESERT_HEAT_FROM) / HEAT_SPAN;
        if (over <= 0) return;
        float drain = WeatherConfigME.DESERT_HEAT_HUNGER * Math.min(over, 1.5f);
        if (!player.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) drain *= 0.5f;
        player.addExhaustion(drain);
    }

    private static void storm(ServerWorld world, ServerPlayerEntity player) {
        float[] dust = WeatherFronts.dust(player.getX(), player.getZ(), world.getTime());
        float s = Math.max(dust[0], dust[1]);
        if (s < STORM_FROM) return;
        // buffeted: slowed, and gusts shove the player downwind now and then
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, s > 0.75f ? 1 : 0, true, false, true));
        if (world.random.nextFloat() < s * 0.5f) {
            Climate.Wind wind = Climate.wind(player.getX(), player.getZ(), world.getTime());
            double len = Math.max(1e-4, wind.speed());
            double push = WeatherConfigME.DUST_PUSH * s * (0.5 + world.random.nextDouble());
            player.addVelocity(wind.x() / len * push, 0, wind.z() / len * push);
            player.knockedBack = true;
        }
        if (world.getTime() % DRIFT_EVERY == 0) drift(world, player, s);
        if (s < BLIND_FROM) return;
        // lost in the dust: anything hunting the player from further than it can see gives up
        for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(LOSE_RANGE),
                m -> m.getTarget() == player && m.squaredDistanceTo(player) > WeatherConfigME.DUST_SIGHT * WeatherConfigME.DUST_SIGHT)) {
            mob.setTarget(null);
        }
    }

    // now and then the storm drifts sand over desert remains in loaded chunks around the player, or blows a mound away
    private static void drift(ServerWorld world, ServerPlayerEntity player, float s) {
        int cx = player.getChunkPos().x, cz = player.getChunkPos().z;
        for (int i = cx - DRIFT_CHUNKS; i <= cx + DRIFT_CHUNKS; i++)
            for (int k = cz - DRIFT_CHUNKS; k <= cz + DRIFT_CHUNKS; k++) {
                if (!world.isChunkLoaded(i, k)) continue;
                for (BlockEntity be : List.copyOf(world.getChunk(i, k).getBlockEntities().values())) {
                    if (!(be instanceof RemainsBlockEntity) || !(be.getCachedState().getBlock() instanceof SkeletonBlock)) continue;
                    if (world.random.nextFloat() >= DRIFT_CHANCE * s) continue;
                    BlockPos pos = be.getPos();
                    if (!ClimateData.of(world.getBiome(pos).getKey().orElse(null)).desert()) continue;
                    boolean buried = DesertRemains.buried(world, pos);
                    if (!world.isSkyVisible(buried ? pos.up(2) : pos.up())) continue;
                    if (buried) DesertRemains.uncover(world, pos);
                    else DesertRemains.bury(world, pos);
                }
            }
    }
}
