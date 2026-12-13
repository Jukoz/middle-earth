package net.sevenstars.middleearth.registries;

import net.minecraft.util.Identifier;
import net.sevenstars.api.registries.AtlasRegistryiesAPI;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.TexturedRenderLayersME;

/**
 * Middle-earth mod atlases<br>
 */
public class AtlasesME {
    public static final Identifier CHARACTER_TEXTURES = MiddleEarth.id("character_textures");

    public static Identifier getAtlasPath(Identifier atlasIdentifier) {
        return MiddleEarth.idFilePath("textures", "atlas", String.format("%s.png", atlasIdentifier.getPath()));
    }

    public static void registerAtlas(){
        AtlasRegistryiesAPI.injectAtlas(TexturedRenderLayersME.CHARACTER_ATLAS_TEXTURES, CHARACTER_TEXTURES);
        AtlasRegistryiesAPI.injectAtlas(MiddleEarth.id("sprites"), MiddleEarth.id("sprites"));
    }
}
