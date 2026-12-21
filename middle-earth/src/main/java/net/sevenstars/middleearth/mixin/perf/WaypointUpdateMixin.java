package net.sevenstars.middleearth.mixin.perf;

import com.google.common.collect.Table;
import com.google.common.collect.Tables;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerWaypointHandler;
import net.minecraft.world.waypoint.ServerWaypoint;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;

/**
 * Vanilla's two update loops, with the tracker snapshot taken into a plain list instead of a hashed ImmutableSet.
 * Every player moving every tick made that copy a cost of its own. -Dmiddleearth.waypointLists=false for vanilla.
 */
@Mixin(ServerWaypointHandler.class)
public abstract class WaypointUpdateMixin {
    private static final boolean ENABLED = net.sevenstars.middleearth.perf.PerfSettings.flag("waypointLists", true);

    @Shadow @Final private Set<ServerWaypoint> waypoints;
    @Shadow @Final private Set<ServerPlayerEntity> players;
    @Shadow @Final private Table<ServerPlayerEntity, ServerWaypoint, ServerWaypoint.WaypointTracker> trackers;

    @Shadow protected abstract void refreshTracking(ServerPlayerEntity player, ServerWaypoint waypoint);

    @Shadow protected abstract void refreshTracking(ServerPlayerEntity player, ServerWaypoint waypoint, ServerWaypoint.WaypointTracker tracker);

    @Inject(method = "onUpdate(Lnet/minecraft/world/waypoint/ServerWaypoint;)V", at = @At("HEAD"), cancellable = true)
    private void middleearth$onUpdate(ServerWaypoint waypoint, CallbackInfo ci) {
        if (!ENABLED) return;
        ci.cancel();
        if (!waypoints.contains(waypoint)) return;
        Map<ServerPlayerEntity, ServerWaypoint.WaypointTracker> column = Tables.transpose(trackers).row(waypoint);
        ArrayList<Map.Entry<ServerPlayerEntity, ServerWaypoint.WaypointTracker>> tracked = new ArrayList<>(column.size());
        for (Map.Entry<ServerPlayerEntity, ServerWaypoint.WaypointTracker> entry : column.entrySet()) tracked.add(Map.entry(entry.getKey(), entry.getValue()));
        for (Map.Entry<ServerPlayerEntity, ServerWaypoint.WaypointTracker> entry : tracked) refreshTracking(entry.getKey(), waypoint, entry.getValue());
        // like vanilla's live set difference, checked after the first loop
        for (ServerPlayerEntity player : players) if (!column.containsKey(player)) refreshTracking(player, waypoint);
    }

    @Inject(method = "updatePlayerPos", at = @At("HEAD"), cancellable = true)
    private void middleearth$updatePlayerPos(ServerPlayerEntity player, CallbackInfo ci) {
        if (!ENABLED) return;
        ci.cancel();
        Map<ServerWaypoint, ServerWaypoint.WaypointTracker> row = trackers.row(player);
        ArrayList<Map.Entry<ServerWaypoint, ServerWaypoint.WaypointTracker>> tracked = new ArrayList<>(row.size());
        for (Map.Entry<ServerWaypoint, ServerWaypoint.WaypointTracker> entry : row.entrySet()) tracked.add(Map.entry(entry.getKey(), entry.getValue()));
        for (Map.Entry<ServerWaypoint, ServerWaypoint.WaypointTracker> entry : tracked) refreshTracking(player, entry.getKey(), entry.getValue());
        for (ServerWaypoint waypoint : waypoints) if (!row.containsKey(waypoint)) refreshTracking(player, waypoint);
    }
}
