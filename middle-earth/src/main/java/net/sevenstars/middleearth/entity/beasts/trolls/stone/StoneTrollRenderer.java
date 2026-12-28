package net.sevenstars.middleearth.entity.beasts.trolls.stone;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import net.sevenstars.middleearth.entity.beasts.trolls.TrollEntityRenderState;

public class StoneTrollRenderer extends MobEntityRenderer<StoneTrollEntity, TrollEntityRenderState, StoneTrollModel> {
    private static final String PATH = "textures/entities/trolls/stone/stone_troll1.png";

    public StoneTrollRenderer(EntityRendererFactory.Context context) {
        super(context, new StoneTrollModel(context.getPart(EntityModelLayersME.STONE_TROLL)), 1.1f);
    }

    @Override
    public TrollEntityRenderState createRenderState() {
        return new TrollEntityRenderState();
    }

    @Override
    public void updateRenderState(StoneTrollEntity troll, TrollEntityRenderState state, float tickProgress) {
        super.updateRenderState(troll, state, tickProgress);
        state.copyAnimationStates(troll);
    }

    @Override
    public Identifier getTexture(TrollEntityRenderState state) {
        return Identifier.of(MiddleEarth.MOD_ID, PATH);
    }
}
