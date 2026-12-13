package net.sevenstars.middleearth.features.npcs.texturepresets.pools.gondor;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.sevenstars.middleearth.registries.SimplifiedTexturesME;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.texturepresets.*;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.List;
import java.util.Map;

public class GondorTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset MALE_PRESET;
    private final static TexturePreset FEMALE_PRESET;
    private final static TexturePreset LORD_PRESET;

    public final static TexturePresetDataPool COMMON;
    public final static TexturePresetDataPool SOLDIER;
    public final static TexturePresetDataPool LORD;

    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.GONDOR_PEASANT, COMMON),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.GONDOR_SOLDIER, SOLDIER),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.GONDOR_LORD, LORD)
        );
    }
    // region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
                .withMaterials(CharacterMaterialTypes.SKIN,
                    CharacterMaterialsRegistryME.Skin.PALE,
                    CharacterMaterialsRegistryME.Skin.BEIGE,
                    CharacterMaterialsRegistryME.Skin.TAN,
                    CharacterMaterialsRegistryME.Skin.TAN_DESATURATED)
                .withPatterns(NpcRenderedPart.EAR, CharacterPatternsRegistryME.Skins.Ear.SQUARE, CharacterPatternsRegistryME.Skins.Ear.NORMAL)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.COMMON)
                .withMaterials(CharacterMaterialTypes.EYE,
                    CharacterMaterialsRegistryME.Eye.BLUE,
                    CharacterMaterialsRegistryME.Eye.GREEN,
                    CharacterMaterialsRegistryME.Eye.DARK_GREEN,
                    CharacterMaterialsRegistryME.Eye.BLACK,
                    CharacterMaterialsRegistryME.Eye.NAVY,
                    CharacterMaterialsRegistryME.Eye.BROWN)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.GREASY_SILVER,
                    CharacterMaterialsRegistryME.Hair.GRAY_BEADS,
                    CharacterMaterialsRegistryME.Hair.BLACK_SILVER,
                    CharacterMaterialsRegistryME.Hair.DARK_BROWN_SILVER,
                    CharacterMaterialsRegistryME.Hair.COLD_BLACK_SILVER)
                .withPatterns(NpcRenderedPart.EYEBROW, CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC)
                .withClothes(WeightedPool.of(new ClothingPreset(
                            TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_DARK_BROWN, CharacterClothesRegistryME.Base.PANTS_BROWN),
                            WeightedPool.of(
                                    new Weighted<>(CharacterClothesRegistryME.Over.SHIRT_BEIGE, 1),
                                    new Weighted<>(CharacterClothesRegistryME.Over.SHORT_CHEMISE_GRAY, 2),
                                    new Weighted<>(CharacterClothesRegistryME.Over.SHORT_CHEMISE_RED, 1),
                                    new Weighted<>(CharacterClothesRegistryME.Over.SHIRT_BURGUNDY, 1),
                                    new Weighted<>(CharacterClothesRegistryME.Over.BROWN_TOWNSMAN_SHIRT, 1)
                            ),
                            TexturePreset.even(
                                CharacterClothesRegistryME.Extra.RED_HOUPPELANDE,
                                CharacterClothesRegistryME.Extra.GONDORIAN_TABBARD,
                                CharacterClothesRegistryME.Extra.GONDORIAN_TABBARD_OPEN,
                                TexturePreset.EMPTY)
                    )));

        MALE_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
                .withPatterns(NpcRenderedPart.BODY,
                    CharacterPatternsRegistryME.Skins.Body.MUSCULAR,
                    CharacterPatternsRegistryME.Skins.Body.FAT,
                    CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
                .withPatterns(NpcRenderedPart.EYEBROW,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.LONG,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.THICK)
                .withPatterns(NpcRenderedPart.HAIR,
                    TexturePreset.EMPTY,
                    CharacterPatternsRegistryME.Hairs.Hair.SHORT,
                    CharacterPatternsRegistryME.Hairs.Hair.SHARP,
                    CharacterPatternsRegistryME.Hairs.Hair.BOWL,
                    CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG,
                    CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING,
                    CharacterPatternsRegistryME.Hairs.Hair.FLAT_LONG)
                .withPatterns(NpcRenderedPart.BEARD, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 7),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Beard.SHORT, 1)
                ))
                .withSimplified(WeightedPool.of(
                        
                                new Weighted<>(Map.of(
                                        NpcRenderedPart.SIMPLIFIED_SKIN, SimplifiedTexturesME.Gondor.MALE_A
                                ), 1),
                        
                                new Weighted<>(Map.of(
                                        NpcRenderedPart.SIMPLIFIED_SKIN, SimplifiedTexturesME.Gondor.MALE_B
                                ), 1)
                ));

        FEMALE_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.FEMALE)
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM, CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
                .withPatterns(NpcRenderedPart.HAIR,
                    CharacterPatternsRegistryME.Hairs.Hair.LONG,
                    CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
                    CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG)
                .withSimplified(WeightedPool.of(
                        
                                new Weighted<>(Map.of(
                                        NpcRenderedPart.SIMPLIFIED_SKIN, SimplifiedTexturesME.Gondor.FEMALE_A,
                                        NpcRenderedPart.SIMPLIFIED_HAIR, SimplifiedTexturesME.Gondor.FEMALE_A_HAIR
                                ), 1),
                        
                                new Weighted<>(Map.of(
                                        NpcRenderedPart.SIMPLIFIED_SKIN, SimplifiedTexturesME.Gondor.FEMALE_B,
                                        NpcRenderedPart.SIMPLIFIED_HAIR, SimplifiedTexturesME.Gondor.FEMALE_B_HAIR
                                ), 1)
                ))
                .withClothes(WeightedPool.of(new ClothingPreset(
                            TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_BEIGE, CharacterClothesRegistryME.Base.PANTS_BROWN),
                            TexturePreset.even(
                                CharacterClothesRegistryME.Over.SHIRT_BURGUNDY,
                                CharacterClothesRegistryME.Over.SHORT_CHEMISE_BEIGE,
                                CharacterClothesRegistryME.Over.SHORT_CHEMISE_RED,
                                CharacterClothesRegistryME.Over.DRESS_BURGUNDY_AND_WHITE), WeightedPool.empty()
                    )))
        ;

        LORD_PRESET = MALE_PRESET
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT)
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.WHITE_GOLD,
                    CharacterMaterialsRegistryME.Hair.BLACK_GOLD,
                    CharacterMaterialsRegistryME.Hair.COLD_BLACK_GOLD)
                .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 5),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SHORT, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SHARP, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SIDE_BALDING, 1)
                ))
                .withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 18),
                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
                ));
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

        LORD = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(LORD_PRESET)
        ));
    }
    // endregion
}
