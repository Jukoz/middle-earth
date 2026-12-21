package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.WorldProperties;
import net.sevenstars.middleearth.perf.GenTraffic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player who dies spends a few seconds on the death screen; the land around their respawn point starts loading
 * then, so a lost battle sending dozens of players to one camp at once doesn't land them all in cold chunks.
 */
@Mixin(ServerPlayerEntity.class)
public abstract class DeathPreloadMixin {
    @Inject(method = "onDeath", at = @At("TAIL"))
    private void middleearth$preloadRespawn(DamageSource source, CallbackInfo ci) {
        ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        ServerPlayerEntity.Respawn respawn = self.getRespawn();
        WorldProperties.SpawnPoint point = respawn != null ? respawn.respawnData() : self.getEntityWorld().getServer().getOverworld().getSpawnPoint();
        ServerWorld world = self.getEntityWorld().getServer().getWorld(point.getDimension());
        if (world != null) GenTraffic.preloadArrival(world, point.getPos());
    }
}
