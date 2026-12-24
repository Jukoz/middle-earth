package net.sevenstars.middleearth.mixin.wildlife;

import net.minecraft.entity.LivingEntity;
import net.minecraft.screen.MountScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The mount an open mount screen belongs to, so the saddlebags button only works from that mount's own screen. */
@Mixin(MountScreenHandler.class)
public interface MountScreenHandlerAccessor {
    @Accessor("mount")
    LivingEntity middleEarth$getMount();
}
