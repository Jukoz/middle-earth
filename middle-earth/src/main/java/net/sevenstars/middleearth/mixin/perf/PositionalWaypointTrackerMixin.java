package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.waypoint.ServerWaypoint;
import net.sevenstars.middleearth.perf.ThrottledWaypoint;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Locator-bar dots for players within view distance were resent every block they moved, and the tracker was thrown
 * away and rebuilt whenever they moved two. Farther sources sweep across the bar more slowly, so updates now come
 * every 1-10 ticks by distance, and the tracker is only rebuilt when it should change kind.
 */
@Mixin(ServerWaypoint.PositionalWaypointTracker.class)
public abstract class PositionalWaypointTrackerMixin implements ThrottledWaypoint {
    @Shadow @Final private LivingEntity source;
    @Shadow @Final private ServerPlayerEntity receiver;
    @Unique private int middleearth$next;

    @Override
    public boolean middleearth$due() {
        int age = receiver.age;
        if (age < middleearth$next && age >= middleearth$next - 10) return false;
        middleearth$next = age + MathHelper.clamp((int) (source.distanceTo(receiver) / 32), 1, 10);
        return true;
    }

    @Inject(method = "isInvalid", at = @At("HEAD"), cancellable = true)
    private void middleearth$kindChanged(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(ServerWaypoint.cannotReceive(source, receiver) || !ServerWaypoint.canReceive(source.getChunkPos(), receiver)
                || ServerWaypoint.shouldUseAzimuth(source, receiver));
    }
}
