package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.entity.Entity;
import net.minecraft.server.network.EntityTrackerEntry;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NPCs walking about change velocity nearly every update, and each change went to every watcher. Clients move NPCs
 * by interpolating positions, so velocity is now only sent for real impulses (knockback, jumps), as for item frames.
 */
@Mixin(EntityTrackerEntry.class)
public abstract class NpcTrackerEntryMixin {
    @Shadow @Final @Mutable private boolean alwaysUpdateVelocity;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void middleearth$npcVelocity(ServerWorld world, Entity entity, int tickInterval, boolean always, EntityTrackerEntry.TrackerPacketSender sender, CallbackInfo ci) {
        if (entity instanceof NpcEntity) alwaysUpdateVelocity = false;
    }
}
