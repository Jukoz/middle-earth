package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.entity.LightningEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import net.sevenstars.middleearth.client.clouds.MeLightning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

// a vanilla bolt's thunder arrives after the time its sound takes to reach the player, like the clouds' own
@Mixin(LightningEntity.class)
public abstract class LightningThunderMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;playSoundClient(DDDLnet/minecraft/sound/SoundEvent;Lnet/minecraft/sound/SoundCategory;FFZ)V"))
    private void middleearth$delayedThunder(World world, double x, double y, double z, SoundEvent sound, SoundCategory category, float volume, float pitch,
                                            boolean useDistance, Operation<Void> original) {
        // only while the ME clouds run, which play the queue; elsewhere vanilla's own thunder
        if (!MeLightning.active()) original.call(world, x, y, z, sound, category, volume, pitch, useDistance);
        else if (sound == SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER) MeLightning.vanillaBolt(x, y, z);
        else if (sound != SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT) original.call(world, x, y, z, sound, category, volume, pitch, useDistance);
    }
}
