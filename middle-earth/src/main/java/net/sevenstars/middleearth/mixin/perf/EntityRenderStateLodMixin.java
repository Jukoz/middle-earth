package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.entity.state.EntityRenderState;
import net.sevenstars.middleearth.client.render.EntityLodHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// this frame's detail tier, read by the armour renderers
@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateLodMixin implements EntityLodHolder {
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
