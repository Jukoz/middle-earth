package net.sevenstars.middleearth.features.npcs.texturepresets.pools.moria;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;

import java.util.List;
import java.util.Map;

public class MoriaTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset GOBLIN_PRESET;

    public final static TexturePresetDataPool GOBLIN;


    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.MORIA_GOBLIN, GOBLIN)
        );
    }

    //region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
                .withMaterials(CharacterMaterialTypes.SKIN,
                    CharacterMaterialsRegistryME.Skin.SWAMPY_GREEN,
                    CharacterMaterialsRegistryME.Skin.PALE_GREEN,
                    CharacterMaterialsRegistryME.Skin.MURKY_GREEN,
                    CharacterMaterialsRegistryME.Skin.GREEN,
                    CharacterMaterialsRegistryME.Skin.DARK_GREEN)
                .withPatterns(NpcRenderedPart.EAR,
                    CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                    CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                    CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY)
                .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.PALE, CharacterMaterialsRegistryME.Eye.YELLOW)
                .withEmissiveEyes(true)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.GREASY_ALMANDINE,
                    CharacterMaterialsRegistryME.Hair.GRAY_BEADS,
                    CharacterMaterialsRegistryME.Hair.BLACK_ALMANDINE);

        GOBLIN_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM)
                .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 3),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
                ));
    }
    // endregion

    // region [DATAS]
    static {
        GOBLIN = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(
                    new Weighted<>(GOBLIN_PRESET
                            .withPatterns(NpcRenderedPart.HEAD,
                                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
                                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW)
                            .withPatterns(NpcRenderedPart.EYE,
                                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                                CharacterPatternsRegistryME.Eyes.Eye.COMMON), 1),
                    new Weighted<>(GOBLIN_PRESET
                            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL)
                            .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL), 1),
                    new Weighted<>(GOBLIN_PRESET
                            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
                            .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE), 1)
            )
        ));
    }
    // endregion
}
