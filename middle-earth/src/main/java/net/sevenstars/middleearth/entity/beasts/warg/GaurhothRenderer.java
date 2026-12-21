package net.sevenstars.middleearth.entity.beasts.warg;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

// A warg's model in a near-black coat; the fell eyes always burn, day or night. Size comes from the entity's scale.
// A fallen one lies on its side and twitches until it rises or is salted.
public class GaurhothRenderer extends WargRenderer {
    private static final Identifier TEXTURE = Identifier.of(MiddleEarth.MOD_ID, "textures/entities/warg/gaurhoth.png");

    public GaurhothRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public Identifier getTexture(WargEntityRenderState state) {
        return TEXTURE;
    }

    @Override
    public void updateRenderState(WargEntity warg, WargEntityRenderState state, float f) {
        super.updateRenderState(warg, state, f);
        state.eyeVariant = WargEyeVariant.ORANGE;
        state.haveEmissiveEyes = true;
        if (state instanceof GaurhothRenderState gaurhoth && warg instanceof GaurhothEntity entity)
            gaurhoth.downed = entity.isDowned();
    }

    @Override
    public WargEntityRenderState createRenderState() {
        return new GaurhothRenderState();
    }

    @Override
    protected void setupTransforms(WargEntityRenderState state, MatrixStack matrices, float bodyYaw, float baseHeight) {
        super.setupTransforms(state, matrices, bodyYaw, baseHeight);
        if (state instanceof GaurhothRenderState gaurhoth && gaurhoth.downed && state.deathTime <= 0)
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90 + 4 * MathHelper.sin(state.age * 0.9f)));
    }
}
