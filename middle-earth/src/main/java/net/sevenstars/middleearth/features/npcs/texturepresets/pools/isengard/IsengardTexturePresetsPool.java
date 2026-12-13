package net.sevenstars.middleearth.features.npcs.texturepresets.pools.isengard;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.ClothingPreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.List;
import java.util.Map;

public class IsengardTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset BLACK_NUMENOREAN_PRESET;
    private final static TexturePreset ORC_PRESET;
    private final static TexturePreset BLACK_URUK_PRESET;

    public final static TexturePresetDataPool HUMAN;
    public final static TexturePresetDataPool ORC;
    public final static TexturePresetDataPool URUK_HAI;


    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.ISENGARD_ORC, ORC),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.ISENGARD_URUK_HAI, URUK_HAI),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.ISENGARD_HUMAN, HUMAN)
        );
    }

    //region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
                .withMaterials(CharacterMaterialTypes.SKIN,
                    CharacterMaterialsRegistryME.Skin.RUST,
                    CharacterMaterialsRegistryME.Skin.RED,
                    CharacterMaterialsRegistryME.Skin.WINE)
                .withPatterns(NpcRenderedPart.EAR,
                    CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                    CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                    CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY)
                .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.YELLOW)
                .withEmissiveEyes(true)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.DARK_BROWN_ALMANDINE,
                    CharacterMaterialsRegistryME.Hair.GREASY_ALMANDINE,
                    CharacterMaterialsRegistryME.Hair.BLACK_ALMANDINE)
                .withClothes(WeightedPool.of(new ClothingPreset(
                            TexturePreset.even(
                                CharacterClothesRegistryME.Base.PANTS_DARK_BROWN,
                                CharacterClothesRegistryME.Base.PANTS_BROWN,
                                CharacterClothesRegistryME.Base.PANTS_BEIGE),
                            TexturePreset.even(CharacterClothesRegistryME.Over.SHIRT_BURGUNDY, CharacterClothesRegistryME.Over.SHIRT_BEIGE),
                            TexturePreset.even(CharacterClothesRegistryME.Extra.SCARF_DARK_BROWN, CharacterClothesRegistryME.Extra.SCARF_BROWN)
                    )));


        BLACK_NUMENOREAN_PRESET = TexturePreset.BLANK
                .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.BROWN)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.COMMON)
                .withMaterials(CharacterMaterialTypes.SKIN, CharacterMaterialsRegistryME.Skin.TAN, CharacterMaterialsRegistryME.Skin.TAN_DESATURATED)
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.SLIM)
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
                .withPatterns(NpcRenderedPart.EAR, CharacterPatternsRegistryME.Skins.Ear.POINTY)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.GREASY_GOLD,
                    CharacterMaterialsRegistryME.Hair.BLACK_GOLD)
                .withPatterns(NpcRenderedPart.HAIR,
                    CharacterPatternsRegistryME.Hairs.Hair.SHARP,
                    CharacterPatternsRegistryME.Hairs.Hair.BOWL,
                    CharacterPatternsRegistryME.Hairs.Hair.LONG,
                    CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG)
                .withPatterns(NpcRenderedPart.EYEBROW,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.SHORT)
                .withPatterns(NpcRenderedPart.BEARD, WeightedPool.of(
                        new Weighted<>(TexturePreset.EMPTY, 3),
                        new Weighted<>(CharacterPatternsRegistryME.Hairs.Beard.SHORT, 1)
                ));

        ORC_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM)
                .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 2),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
                ))
                .withClothes(WeightedPool.of(new ClothingPreset(TexturePreset.even(CharacterClothesRegistryME.Base.THONG_BROWN, CharacterClothesRegistryME.Base.THONG_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty())));

        BLACK_URUK_PRESET = ORC_PRESET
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
        HUMAN  = TexturePresetDataPool.build(BLACK_NUMENOREAN_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(BLACK_NUMENOREAN_PRESET)
        ));

        ORC = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(
                new Weighted<>(ORC_PRESET
                    .withPatterns(NpcRenderedPart.HEAD,
                        CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
                        CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW)
                    .withPatterns(NpcRenderedPart.EYE,
                        CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                        CharacterPatternsRegistryME.Eyes.Eye.COMMON), 1),
            new Weighted<>(ORC_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL), 1),
            new Weighted<>(ORC_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE), 1)
            )
        ));

        URUK_HAI = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(
            new Weighted<>(BLACK_URUK_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_VERY_HIGH_WIDE), 1),

            new Weighted<>(BLACK_URUK_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_DUMB)
                .withPatterns(NpcRenderedPart.EYE,
                    CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE,
                    CharacterPatternsRegistryME.Eyes.Eye.COMMON_HIGH), 1)
            )
        ));
    }
    // endregion
}
