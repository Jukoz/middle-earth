package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerWaypointHandler;
import net.minecraft.world.waypoint.ServerWaypoint;
import net.sevenstars.middleearth.perf.ThrottledWaypoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Skips a far waypoint's update until it is due; see PositionalWaypointTrackerMixin
@Mixin(ServerWaypointHandler.class)
public abstract class WaypointThrottleMixin {
    @Inject(method = "refreshTracking(Lnet/minecraft/server/network/ServerPlayerEntity;Lnet/minecraft/world/waypoint/ServerWaypoint;Lnet/minecraft/world/waypoint/ServerWaypoint$WaypointTracker;)V",
            at = @At("HEAD"), cancellable = true)
    private void middleearth$throttle(ServerPlayerEntity player, ServerWaypoint waypoint, ServerWaypoint.WaypointTracker tracker, CallbackInfo ci) {
        if (tracker instanceof ThrottledWaypoint throttled && !tracker.isInvalid() && !throttled.middleearth$due()) ci.cancel();
    }
}
