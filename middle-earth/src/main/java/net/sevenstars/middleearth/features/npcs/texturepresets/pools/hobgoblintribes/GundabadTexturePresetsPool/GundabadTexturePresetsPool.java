package net.sevenstars.middleearth.features.npcs.texturepresets.pools.hobgoblintribes.GundabadTexturePresetsPool;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.List;
import java.util.Map;

public class GundabadTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset GOBLIN_PRESET;
    private final static TexturePreset HOBGOBLIN_PRESET;

    public final static TexturePresetDataPool GOBLIN;
    public final static TexturePresetDataPool HOBGOBLIN;


    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.GUNDABAD_GOBLIN, GOBLIN),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.GUNDABAD_HOBGOBLIN, HOBGOBLIN)
        );
    }

    //region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
                .withMaterials(CharacterMaterialTypes.SKIN,
                    CharacterMaterialsRegistryME.Skin.PALE_WHITE,
                    CharacterMaterialsRegistryME.Skin.LIGHT_GREY)
                .withPatterns(NpcRenderedPart.EAR,
                    CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                    CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                    CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY)
                .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.ICE)
                .withEmissiveEyes(true)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.GREASY_COPPER,
                    CharacterMaterialsRegistryME.Hair.GRAY_BEADS,
                    CharacterMaterialsRegistryME.Hair.GRAY_COPPER);

        GOBLIN_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM)
                .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 3),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
                ));

        HOBGOBLIN_PRESET = GOBLIN_PRESET
                .withPatterns(NpcRenderedPart.HEAD, WeightedPool.empty())
                .withPatterns(NpcRenderedPart.EYE, WeightedPool.empty())
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT);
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

        HOBGOBLIN = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(
                    new Weighted<>(HOBGOBLIN_PRESET
                            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB)
                            .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_VERY_HIGH_WIDE), 1),
                    new Weighted<>(HOBGOBLIN_PRESET
                            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_DUMB)
                            .withPatterns(NpcRenderedPart.EYE,
                                CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE,
                                CharacterPatternsRegistryME.Eyes.Eye.COMMON_HIGH), 1)
            )
        ));
    }
    // endregion
}
