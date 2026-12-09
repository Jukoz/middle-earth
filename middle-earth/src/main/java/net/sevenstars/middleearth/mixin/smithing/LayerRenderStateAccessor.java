package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.texture.Sprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to a render layer's display transform and particle sprite, for TongsGrip. */
@Mixin(ItemRenderState.LayerRenderState.class)
public interface LayerRenderStateAccessor {
    @Accessor("transform")
    Transformation middleearth$transform();

    @Accessor("particle")
    Sprite middleearth$particle();
}
