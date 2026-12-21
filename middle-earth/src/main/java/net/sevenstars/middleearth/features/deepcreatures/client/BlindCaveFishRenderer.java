package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.render.entity.CodEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

public class BlindCaveFishRenderer extends CodEntityRenderer {
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/nameless/blind_cave_fish.png");

    public BlindCaveFishRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public Identifier getTexture(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
