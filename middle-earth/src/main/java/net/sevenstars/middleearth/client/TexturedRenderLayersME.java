package net.sevenstars.middleearth.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.registries.AtlasesME;

public class TexturedRenderLayersME extends TexturedRenderLayers {
    public static final Identifier CHARACTER_ATLAS_TEXTURES = AtlasesME.getAtlasPath(AtlasesME.CHARACTER_TEXTURES);
    public static final RenderLayer CHARACTER_TEXTURES_RENDER_LAYER;
    public static final RenderLayer CHARACTER_TEXTURES_EMISSIVE_RENDER_LAYER;

    static {
        CHARACTER_TEXTURES_RENDER_LAYER = RenderLayers.entityCutoutNoCull(CHARACTER_ATLAS_TEXTURES);
        CHARACTER_TEXTURES_EMISSIVE_RENDER_LAYER = RenderLayers.entityTranslucentEmissive(CHARACTER_ATLAS_TEXTURES);
    }

    public static RenderLayer getCharacterTexturesRenderLayer() {
        return CHARACTER_TEXTURES_RENDER_LAYER;
    }

    public static RenderLayer getCharacterTexturesEmissiveRenderLayer() {
        return CHARACTER_TEXTURES_EMISSIVE_RENDER_LAYER;
    }
}
