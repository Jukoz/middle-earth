package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.render.item.ItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to an item's render layers, for TongsGrip. */
@Mixin(ItemRenderState.class)
public interface ItemRenderStateAccessor {
    @Accessor("layers")
    ItemRenderState.LayerRenderState[] middleearth$layers();

    @Accessor("layerCount")
    int middleearth$layerCount();
}
