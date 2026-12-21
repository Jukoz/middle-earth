package net.sevenstars.middleearth.mixin.perf;

import net.sevenstars.middleearth.client.render.NpcOutfitHolder;
import net.sevenstars.middleearth.features.npcs.renderer.NpcEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = NpcEntityRenderState.class, remap = false)
public abstract class NpcOutfitStateMixin implements NpcOutfitHolder {
    @Unique private long middleearth$outfit;
    @Unique private int middleearth$entityId;

    @Override
    public long middleearth$outfit() {
        return middleearth$outfit;
    }

    @Override
    public int middleearth$entityId() {
        return middleearth$entityId;
    }

    @Override
    public void middleearth$setOutfit(long key, int entityId) {
        middleearth$outfit = key;
        middleearth$entityId = entityId;
    }
}
