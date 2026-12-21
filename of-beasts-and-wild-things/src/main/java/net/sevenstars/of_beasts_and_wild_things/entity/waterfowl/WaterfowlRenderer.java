package net.sevenstars.of_beasts_and_wild_things.entity.waterfowl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.sevenstars.of_beasts_and_wild_things.OfBeastsAndWildThings;

/** Babies are the adult model at half size with the adult skin. */
@Environment(EnvType.CLIENT)
public class WaterfowlRenderer extends MobEntityRenderer<WaterfowlEntity, WaterfowlRenderState, WaterfowlModel> {
    private final Identifier[] textures;

    public WaterfowlRenderer(EntityRendererFactory.Context context, EntityModelLayer layer, float shadow, String species, String... variants) {
        super(context, new WaterfowlModel(context.getPart(layer)), shadow);
        textures = new Identifier[variants.length];
        for (int i = 0; i < variants.length; i++)
            textures[i] = OfBeastsAndWildThings.id("textures/entity/" + species + "/" + variants[i] + ".png");
    }

    @Override
    public Identifier getTexture(WaterfowlRenderState state) {
        return textures[Math.floorMod(state.variant, textures.length)];
    }

    // ageScale is set but never applied by LivingEntityRenderer; there is no separate baby model to do it
    @Override
    protected void scale(WaterfowlRenderState state, MatrixStack matrices) {
        matrices.scale(state.ageScale, state.ageScale, state.ageScale);
    }

    @Override
    protected float getShadowRadius(WaterfowlRenderState state) {
        return super.getShadowRadius(state) * state.ageScale;
    }

    @Override
    public WaterfowlRenderState createRenderState() {
        return new WaterfowlRenderState();
    }

    @Override
    public void updateRenderState(WaterfowlEntity bird, WaterfowlRenderState state, float tickProgress) {
        super.updateRenderState(bird, state, tickProgress);
        state.variant = bird.getVariant();
        state.swimState = bird.swimState;
        state.eatState = bird.eatState;
        state.waterEatState = bird.waterEatState;
        state.preenState = bird.preenState;
        state.ruffleState = bird.ruffleState;
        state.attackState = bird.attackState;
    }
}
