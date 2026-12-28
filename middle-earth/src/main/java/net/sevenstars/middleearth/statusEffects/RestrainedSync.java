package net.sevenstars.middleearth.statusEffects;

import net.fabricmc.fabric.api.entity.event.v1.effect.ServerMobEffectEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import net.minecraft.network.packet.s2c.play.RemoveEntityStatusEffectS2CPacket;
import net.minecraft.server.world.ServerWorld;

// Vanilla only tells the affected player and riders, but everybody nearby needs this effect for the restrained pose
public class RestrainedSync {
    public static void register() {
        ServerMobEffectEvents.AFTER_ADD.register((effect, entity, context) -> {
            if(isRestrained(effect))
                sendToOthers(entity, new EntityStatusEffectS2CPacket(entity.getId(), effect, false));
        });

        ServerMobEffectEvents.AFTER_REMOVE.register((effect, entity, context) -> {
            if(isRestrained(effect))
                sendToOthers(entity, new RemoveEntityStatusEffectS2CPacket(entity.getId(), effect.getEffectType()));
        });

        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if(entity instanceof LivingEntity livingEntity) {
                StatusEffectInstance restrained = livingEntity.getStatusEffect(StatusEffectRegistryME.RESTRAINED);
                if(restrained != null)
                    player.networkHandler.sendPacket(new EntityStatusEffectS2CPacket(entity.getId(), restrained, false));
            }
        });
    }

    private static boolean isRestrained(StatusEffectInstance effect) {
        return effect.getEffectType().equals(StatusEffectRegistryME.RESTRAINED);
    }

    private static void sendToOthers(LivingEntity entity, Packet<? super ClientPlayPacketListener> packet) {
        ((ServerWorld) entity.getEntityWorld()).getChunkManager().sendToOtherNearbyPlayers(entity, packet);
    }
}
