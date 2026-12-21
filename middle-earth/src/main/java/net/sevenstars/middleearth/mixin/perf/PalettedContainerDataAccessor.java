package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.world.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PalettedContainer.class)
public interface PalettedContainerDataAccessor {
    @Accessor("data")
    PalettedContainer.Data<?> middleearth$data();
}
