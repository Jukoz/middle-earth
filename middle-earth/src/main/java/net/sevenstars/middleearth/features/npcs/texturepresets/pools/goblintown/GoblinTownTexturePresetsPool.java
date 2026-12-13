package net.sevenstars.middleearth.features.npcs.texturepresets.pools.goblintown;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.features.npcs.texturepresets.*;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.List;
import java.util.Map;

public class GoblinTownTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset WEAK_PRESET;
    private final static TexturePreset WARRIOR_PRESET;
    private final static TexturePreset BRUTE_PRESET;

    public final static TexturePresetDataPool WEAK;
    public final static TexturePresetDataPool WARRIOR;
    public final static TexturePresetDataPool BRUTE;

    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.GOBLIN_TOWN_GOBLIN, WEAK),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.GOBLIN_TOWN_WARRIOR, WARRIOR),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.GOBLIN_TOWN_BRUTE, BRUTE)
        );
    }

    //region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
            .withMaterials(CharacterMaterialTypes.SKIN,
                CharacterMaterialsRegistryME.Skin.BEIGE,
                CharacterMaterialsRegistryME.Skin.PALE,
                CharacterMaterialsRegistryME.Skin.DARK_BEIGE,
                CharacterMaterialsRegistryME.Skin.PINK,
                CharacterMaterialsRegistryME.Skin.TAN,
                CharacterMaterialsRegistryME.Skin.TAN_DESATURATED)
            .withPatterns(NpcRenderedPart.HEAD,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
            .withPatterns(NpcRenderedPart.EAR,
                CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY)
            .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.YELLOW)
            .withEmissiveEyes(true)
            .withMaterials(CharacterMaterialTypes.HAIR,
                CharacterMaterialsRegistryME.Hair.GREASY_COPPER,
                CharacterMaterialsRegistryME.Hair.GRAY_COPPER,
                CharacterMaterialsRegistryME.Hair.BLACK_COPPER)
            .withClothes(WeightedPool.of(new ClothingPreset(TexturePreset.even(CharacterClothesRegistryME.Base.THONG_BROWN, CharacterClothesRegistryME.Base.THONG_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty())));

        WEAK_PRESET = TexturePreset.BLANK
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
            .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 4),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
            ))
            .withClothes(WeightedPool.of(new ClothingPreset(TexturePreset.even(CharacterClothesRegistryME.Base.THONG_BROWN, CharacterClothesRegistryME.Base.THONG_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty())));

        WARRIOR_PRESET = TexturePreset.BLANK
            .withPatterns(NpcRenderedPart.HEAD,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW)
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM)
            .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                new Weighted<>(TexturePreset.EMPTY, 4),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
            ))
            .withClothes(WeightedPool.of(new ClothingPreset(TexturePreset.even(CharacterClothesRegistryME.Base.THONG_BROWN, CharacterClothesRegistryME.Base.THONG_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty())));

        BRUTE_PRESET = WARRIOR_PRESET
            .withPatterns(NpcRenderedPart.HEAD, WeightedPool.empty())
            .withPatterns(NpcRenderedPart.EYE, WeightedPool.empty())
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT)
            .withMaterials(CharacterMaterialTypes.HAIR,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_GOLD,
                CharacterMaterialsRegistryME.Hair.GREASY_GOLD,
                CharacterMaterialsRegistryME.Hair.BLACK_GOLD);
    }
    // endregion

    // region [DATAS]
    static {
        WEAK = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(
                new Weighted<>(WEAK_PRESET
                    .withPatterns(NpcRenderedPart.EYE,
                        CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                        CharacterPatternsRegistryME.Eyes.Eye.SMALL,
                        CharacterPatternsRegistryME.Eyes.Eye.COMMON), 1),
                new Weighted<>(WEAK_PRESET
                    .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL)
                    .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL), 1),
                new Weighted<>(WEAK_PRESET
                    .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
                    .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE), 1)
            )
        ));

        WARRIOR = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(
                new Weighted<>(WARRIOR_PRESET
                    .withPatterns(NpcRenderedPart.HEAD,
                        CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
                        CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW)
                    .withPatterns(NpcRenderedPart.EYE,
                        CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                        CharacterPatternsRegistryME.Eyes.Eye.COMMON), 1),
                new Weighted<>(WARRIOR_PRESET
                    .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL)
                    .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL), 1),
                new Weighted<>(WARRIOR_PRESET
                    .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
                    .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE), 1)
            )
        ));

        BRUTE = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(
                new Weighted<>(BRUTE_PRESET
                    .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB)
                    .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_VERY_HIGH_WIDE), 1),
                new Weighted<>(BRUTE_PRESET
                    .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_DUMB)
                    .withPatterns(NpcRenderedPart.EYE,
                        CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE,
                        CharacterPatternsRegistryME.Eyes.Eye.COMMON_HIGH), 1)
            )
        ));
    }
    // endregion
}
