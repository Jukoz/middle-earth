package net.sevenstars.middleearth.features.npcs.texturepresets.pools.shire;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.registries.SimplifiedTexturesME;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.texturepresets.*;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.List;
import java.util.Map;

public class ShireTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset MALE_PRESET;
    private final static TexturePreset FEMALE_PRESET;
    private final static TexturePreset SHIRRIFF_PRESET;

    public final static TexturePresetDataPool COMMON;
    public final static TexturePresetDataPool SOLDIER;
    public final static TexturePresetDataPool SHIRRIFF;

    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.SHIRE_PEASANT, COMMON),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.SHIRE_MILITIA, SOLDIER),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.SHIRE_SHIRRIFF, SHIRRIFF)
        );
    }

    //region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
            .withMaterials(CharacterMaterialTypes.SKIN,
                CharacterMaterialsRegistryME.Skin.PALE,
                CharacterMaterialsRegistryME.Skin.BEIGE,
                CharacterMaterialsRegistryME.Skin.TAN)
            .withPatterns(NpcRenderedPart.EAR, CharacterPatternsRegistryME.Skins.Ear.SQUARE, CharacterPatternsRegistryME.Skins.Ear.NORMAL)
            .withPatterns(NpcRenderedPart.FEET, CharacterPatternsRegistryME.Skins.Feet.NORMAL)
            .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.COMMON)
            .withMaterials(CharacterMaterialTypes.EYE,
                CharacterMaterialsRegistryME.Eye.BLUE,
                CharacterMaterialsRegistryME.Eye.NAVY,
                CharacterMaterialsRegistryME.Eye.GREEN,
                CharacterMaterialsRegistryME.Eye.DARK_GREEN,
                CharacterMaterialsRegistryME.Eye.BLACK,
                CharacterMaterialsRegistryME.Eye.BROWN)
            .withMaterials(CharacterMaterialTypes.HAIR,
                CharacterMaterialsRegistryME.Hair.BROWN_BEADS,
                CharacterMaterialsRegistryME.Hair.DARK_BROWN_BEADS,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_BEADS,
                CharacterMaterialsRegistryME.Hair.GREASY_BEADS,
                CharacterMaterialsRegistryME.Hair.DIRTY_BLONDE_BEADS,
                CharacterMaterialsRegistryME.Hair.BLONDE_BEADS,
                CharacterMaterialsRegistryME.Hair.GRAY_BEADS)
            .withPatterns(NpcRenderedPart.EYEBROW, CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC);

        MALE_PRESET = TexturePreset.BLANK
            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
            .withPatterns(NpcRenderedPart.FEET, CharacterPatternsRegistryME.Skins.Feet.NORMAL)
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.FAT, CharacterPatternsRegistryME.Skins.Body.SLIM)
            .withPatterns(NpcRenderedPart.EYEBROW,
                CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC,
                CharacterPatternsRegistryME.Hairs.Eyebrow.LONG,
                CharacterPatternsRegistryME.Hairs.Eyebrow.THICK)
            .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SHORT, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BOWL, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SHARP, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SHIRE_SHAG, 3)
            ))
            .withClothes(WeightedPool.of(new ClothingPreset(
                        TexturePreset.even(CharacterClothesRegistryME.Base.SHORT_PANTS_BROWN, CharacterClothesRegistryME.Base.SHORT_PANTS_TAN),
                        TexturePreset.even(CharacterClothesRegistryME.Over.SHORT_CHEMISE_WHITE, CharacterClothesRegistryME.Over.SHORT_CHEMISE_BEIGE),
                        WeightedPool.of(
                                new Weighted<>(CharacterClothesRegistryME.Extra.OVERALLS_BROWN, 2),
                                new Weighted<>(CharacterClothesRegistryME.Extra.OVERALLS_TAN, 2),
                                new Weighted<>(CharacterClothesRegistryME.Extra.BROWN_TOWNSMAN_SHIRT_SHORT, 1),
                                new Weighted<>(CharacterClothesRegistryME.Extra.GREEN_TOWNSMAN_SHIRT_SHORT, 1),
                                new Weighted<>(CharacterClothesRegistryME.Extra.SHORT_RED_COTTE, 1),
                                new Weighted<>(CharacterClothesRegistryME.Extra.YELLOW_TOWNSMAN_SHIRT_SHORT, 1),
                                new Weighted<>(CharacterClothesRegistryME.Over.SHIRT_BEIGE, 3),
                                new Weighted<>(TexturePreset.EMPTY, 1)
                        ))))
            .withSimplified(WeightedPool.of(
                    
                            new Weighted<>(Map.of(
                                    NpcRenderedPart.SIMPLIFIED_SKIN, SimplifiedTexturesME.Shire.MALE_A,
                                    NpcRenderedPart.SIMPLIFIED_EAR, SimplifiedTexturesME.Shire.MALE_A_EAR,
                                    NpcRenderedPart.SIMPLIFIED_FEET, SimplifiedTexturesME.Shire.MALE_A_FEET
                            ), 2),
                    
                            new Weighted<>(Map.of(
                                    NpcRenderedPart.SIMPLIFIED_SKIN, SimplifiedTexturesME.Shire.MALE_B,
                                    NpcRenderedPart.SIMPLIFIED_EAR, SimplifiedTexturesME.Shire.MALE_B_EAR,
                                    NpcRenderedPart.SIMPLIFIED_FEET, SimplifiedTexturesME.Shire.MALE_B_FEET
                            ), 1)
            ));

        FEMALE_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.FEMALE)
                .withPatterns(NpcRenderedPart.FEET, CharacterPatternsRegistryME.Skins.Feet.NORMAL)
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.FEMALE)
                .withPatterns(NpcRenderedPart.HAIR,
                    CharacterPatternsRegistryME.Hairs.Hair.SHIRE_SHAG,
                    CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG)
                .withClothes(WeightedPool.of(new ClothingPreset(
                            TexturePreset.even(CharacterClothesRegistryME.Base.SHORT_PANTS_BROWN, CharacterClothesRegistryME.Base.SHORT_PANTS_TAN),
                            TexturePreset.even(
                                CharacterClothesRegistryME.Over.SHORT_CHEMISE_WHITE,
                                CharacterClothesRegistryME.Over.SHORT_CHEMISE_BEIGE),
                            WeightedPool.of(
                                    new Weighted<>(CharacterClothesRegistryME.Extra.OVERALLS_BROWN, 2),
                                    new Weighted<>(CharacterClothesRegistryME.Extra.OVERALLS_TAN, 2),
                                    new Weighted<>(CharacterClothesRegistryME.Extra.BROWN_TOWNSMAN_SHIRT_SHORT, 1),
                                    new Weighted<>(CharacterClothesRegistryME.Extra.GREEN_TOWNSMAN_SHIRT_SHORT, 1),
                                    new Weighted<>(CharacterClothesRegistryME.Extra.SHORT_RED_COTTE, 1),
                                    new Weighted<>(CharacterClothesRegistryME.Extra.YELLOW_TOWNSMAN_SHIRT_SHORT, 1),
                                    new Weighted<>(CharacterClothesRegistryME.Over.SHIRT_BEIGE, 3),
                                    new Weighted<>(TexturePreset.EMPTY, 1)
                            ))))
                .withSimplified(WeightedPool.of(
                        
                                new Weighted<>(Map.of(
                                        NpcRenderedPart.SIMPLIFIED_SKIN, SimplifiedTexturesME.Shire.FEMALE_A,
                                        NpcRenderedPart.SIMPLIFIED_EAR, SimplifiedTexturesME.Shire.FEMALE_A_EAR,
                                        NpcRenderedPart.SIMPLIFIED_FEET, SimplifiedTexturesME.Shire.FEMALE_A_FEET,
                                        NpcRenderedPart.SIMPLIFIED_HAIR, SimplifiedTexturesME.Shire.FEMALE_A_HAIR
                                ), 1),
                        
                                new Weighted<>(Map.of(
                                        NpcRenderedPart.SIMPLIFIED_SKIN, SimplifiedTexturesME.Shire.FEMALE_B,
                                        NpcRenderedPart.SIMPLIFIED_EAR, SimplifiedTexturesME.Shire.FEMALE_B_EAR,
                                        NpcRenderedPart.SIMPLIFIED_FEET, SimplifiedTexturesME.Shire.FEMALE_B_FEET,
                                        NpcRenderedPart.SIMPLIFIED_HAIR, SimplifiedTexturesME.Shire.FEMALE_B_HAIR
                                ), 2)
                ));

        SHIRRIFF_PRESET = MALE_PRESET
            .withClothes(WeightedPool.of(new ClothingPreset(
                        TexturePreset.even(CharacterClothesRegistryME.Base.SHORT_PANTS_BROWN, CharacterClothesRegistryME.Base.SHORT_PANTS_TAN),
                        TexturePreset.even(CharacterClothesRegistryME.Over.SHORT_CHEMISE_WHITE, CharacterClothesRegistryME.Over.SHORT_CHEMISE_BEIGE),
                        TexturePreset.even(
                            CharacterClothesRegistryME.Extra.BROWN_TOWNSMAN_SHIRT_SHORT,
                            CharacterClothesRegistryME.Extra.GREEN_TOWNSMAN_SHIRT_SHORT,
                            CharacterClothesRegistryME.Extra.YELLOW_TOWNSMAN_SHIRT_SHORT))))
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.FAT);
    }
    // endregion

    // region [DATAS]
    static {
        COMMON = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
            EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
        ));

        SOLDIER = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(MALE_PRESET)
        ));

        SHIRRIFF = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(SHIRRIFF_PRESET)
        ));
    }
    // endregion
}
