package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.util.collection.BoundedRegionArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BoundedRegionArray.class)
public interface BoundedRegionArrayAccessor {
    @Accessor("array")
    Object[] middleearth$getArray();
}
