package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.entity.Entity;
import net.sevenstars.middleearth.client.render.EntityLodHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// an entity remembers last frame's detail tier, so tier bands have hysteresis (client only)
@Mixin(Entity.class)
public abstract class EntityLodHolderMixin implements EntityLodHolder {
    @Unique private int middleearth$lod;

    @Override
    public int middleearth$lod() {
        return middleearth$lod;
    }

    @Override
    public void middleearth$setLod(int tier) {
        middleearth$lod = tier;
    }
}
