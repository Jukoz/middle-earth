package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.entity.Entity;
import net.minecraft.server.network.PlayerAssociatedNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Every time a player crosses a chunk section, vanilla rechecks every entity in the world against them, working out
 * each one's tracking range (walking its riders) before the distance test. An entity beyond any view distance that the
 * player isn't watching can only come out "still not watched", so it is skipped before that work; and an entity with
 * no riders uses its own range directly. Results are unchanged. -Dmiddleearth.trackerRange=false keeps vanilla's checks.
 */
@Mixin(targets = "net.minecraft.server.world.ServerChunkLoadingManager$EntityTracker")
public abstract class EntityTrackerRangeMixin {
    private static final boolean MIDDLEEARTH$ON = net.sevenstars.middleearth.perf.PerfSettings.flag("trackerRange", true);

    @Shadow @Final Entity entity;
    @Shadow @Final private int maxDistance;
    @Shadow @Final Set<PlayerAssociatedNetworkHandler> listeners;

    @Shadow
    private int adjustTrackingDistance(int initialDistance) {
        throw new AssertionError();
    }

    @Inject(method = "updateTrackedStatus(Lnet/minecraft/server/network/ServerPlayerEntity;)V", at = @At("HEAD"), cancellable = true)
    private void middleearth$skipFarUnwatched(ServerPlayerEntity player, CallbackInfo ci) {
        if (!MIDDLEEARTH$ON || player == entity || !(entity.getEntityWorld() instanceof ServerWorld world)) return;
        // vanilla's range is at most the player's view distance (itself at most the server's, plus one) in blocks
        double reach = (world.getServer().getPlayerManager().getViewDistance() + 2) * 16.0;
        double dx = player.getX() - entity.getX(), dz = player.getZ() - entity.getZ();
        if (dx * dx + dz * dz > reach * reach && !listeners.contains(player.networkHandler)) ci.cancel();
    }

    @Inject(method = "getMaxTrackDistance", at = @At("HEAD"), cancellable = true)
    private void middleearth$noRiders(CallbackInfoReturnable<Integer> cir) {
        if (MIDDLEEARTH$ON && !entity.hasPassengers()) cir.setReturnValue(adjustTrackingDistance(maxDistance));
    }
}
