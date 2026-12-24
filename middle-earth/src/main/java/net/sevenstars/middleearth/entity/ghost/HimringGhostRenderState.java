package net.sevenstars.middleearth.entity.ghost;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;

@Environment(EnvType.CLIENT)
public class HimringGhostRenderState extends BipedEntityRenderState {
    public boolean roused;
}
