package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.AbstractBlock;
import net.sevenstars.middleearth.perf.StateFlags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// storage for StateFlags; a racing write stores the same answer
@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class StateFlagsMixin implements StateFlags.Holder {
    @Unique private int middleearth$stateFlags;

    @Override
    public int middleearth$stateFlags() {
        return middleearth$stateFlags;
    }

    @Override
    public void middleearth$setStateFlags(int flags) {
        middleearth$stateFlags = flags;
    }
}
