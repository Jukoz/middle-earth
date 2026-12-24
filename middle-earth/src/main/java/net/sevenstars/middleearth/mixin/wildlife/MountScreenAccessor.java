package net.sevenstars.middleearth.mixin.wildlife;

import net.minecraft.client.gui.screen.ingame.MountScreen;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The mount a mount screen belongs to, for the saddlebags button. */
@Mixin(MountScreen.class)
public interface MountScreenAccessor {
    @Accessor("mount")
    LivingEntity middleEarth$getMount();
}
