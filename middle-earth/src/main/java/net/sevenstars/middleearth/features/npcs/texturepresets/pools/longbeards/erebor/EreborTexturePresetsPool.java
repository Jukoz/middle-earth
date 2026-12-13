package net.sevenstars.middleearth.features.npcs.texturepresets.pools.longbeards.erebor;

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

public class EreborTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset MALE_PRESET;
    private final static TexturePreset FEMALE_PRESET;
    private final static TexturePreset MIGHTY_PRESET;

    public final static TexturePresetDataPool COMMON;
    public final static TexturePresetDataPool SOLDIER;
    public final static TexturePresetDataPool MIGHTY;

    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.LONGBEARDS_EREBOR_DWARF, COMMON),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.LONGBEARDS_EREBOR_DWARF_SOLDIER, SOLDIER),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.LONGBEARDS_EREBOR_MIGHTY_DWARF, MIGHTY)
        );
    }

    //region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
            .withMaterials(CharacterMaterialTypes.SKIN, CharacterMaterialsRegistryME.Skin.PALE, CharacterMaterialsRegistryME.Skin.BEIGE)
            .withPatterns(NpcRenderedPart.NOSE, CharacterPatternsRegistryME.Skins.Nose.CUBE)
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
                CharacterMaterialsRegistryME.Hair.COLD_BLACK_COPPER,
                CharacterMaterialsRegistryME.Hair.BLACK_COPPER,
                CharacterMaterialsRegistryME.Hair.DARK_BROWN_COPPER,
                CharacterMaterialsRegistryME.Hair.BROWN_COPPER,
                CharacterMaterialsRegistryME.Hair.BROWN_BEADS,
                CharacterMaterialsRegistryME.Hair.GRAY_BEADS,
                CharacterMaterialsRegistryME.Hair.GRAY_COPPER)
            .withPatterns(NpcRenderedPart.EYEBROW,
                CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC,
                CharacterPatternsRegistryME.Hairs.Eyebrow.SHORT,
                CharacterPatternsRegistryME.Hairs.Eyebrow.THICK,
                CharacterPatternsRegistryME.Hairs.Eyebrow.LONG)
            .withPatterns(NpcRenderedPart.HAIR,
                CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.SHARP)
            .withPatterns(NpcRenderedPart.BEARD,
                CharacterPatternsRegistryME.Hairs.Beard.UNCLEAN_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Beard.DUAL_LARGE_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Beard.DUAL_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Beard.LONG_SINGLE_ORNAMENTED)
            .withClothes(WeightedPool.of(new ClothingPreset(
                        TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_DARK_BROWN, CharacterClothesRegistryME.Base.PANTS_BROWN),
                        WeightedPool.of(
                                new Weighted<>(CharacterClothesRegistryME.Over.BLUE_TUNIC, 1),
                                new Weighted<>(CharacterClothesRegistryME.Over.PALE_BLUE_TUNIC, 2),
                                new Weighted<>(CharacterClothesRegistryME.Over.SHORT_CHEMISE_RED, 1),
                                new Weighted<>(CharacterClothesRegistryME.Over.SHIRT_BURGUNDY, 1)
                        ), WeightedPool.empty()
                )));

        MALE_PRESET = TexturePreset.BLANK
            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT)
            .withPatterns(NpcRenderedPart.EYEBROW, CharacterPatternsRegistryME.Hairs.Eyebrow.UNI)
            .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                new Weighted<>(TexturePreset.EMPTY, 2),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SHORT, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SIDE_BALDING, 1)
            ))
            .withPatterns(NpcRenderedPart.BEARD,
                CharacterPatternsRegistryME.Hairs.Beard.BROAD,
                CharacterPatternsRegistryME.Hairs.Beard.LARGE,
                CharacterPatternsRegistryME.Hairs.Beard.VERY_LARGE_MUSTACHE,
                CharacterPatternsRegistryME.Hairs.Beard.VERY_LONG);

        FEMALE_PRESET = TexturePreset.BLANK
            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.FEMALE)
            .withPatterns(NpcRenderedPart.BODY,
                CharacterPatternsRegistryME.Skins.Body.FEMALE,
                CharacterPatternsRegistryME.Skins.Body.SLIM,
                CharacterPatternsRegistryME.Skins.Body.FAT);

        MIGHTY_PRESET = MALE_PRESET
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT)
            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
            .withMaterials(CharacterMaterialTypes.HAIR,
                CharacterMaterialsRegistryME.Hair.COLD_BLACK_GOLD,
                CharacterMaterialsRegistryME.Hair.BLACK_GOLD,
                CharacterMaterialsRegistryME.Hair.DARK_BROWN_GOLD,
                CharacterMaterialsRegistryME.Hair.BROWN_GOLD,
                CharacterMaterialsRegistryME.Hair.GRAY_GOLD,
                CharacterMaterialsRegistryME.Hair.WHITE_GOLD)
            .withPatterns(NpcRenderedPart.BEARD,
                CharacterPatternsRegistryME.Hairs.Beard.CLEAN,
                CharacterPatternsRegistryME.Hairs.Beard.VERY_LONG,
                CharacterPatternsRegistryME.Hairs.Beard.VERY_BROAD,
                CharacterPatternsRegistryME.Hairs.Beard.DUAL_LARGE_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Beard.VERY_LARGE_MUSTACHE,
                CharacterPatternsRegistryME.Hairs.Beard.FANCY_MUSTACHE_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Beard.LONG_BRAIDS_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Beard.CHUNKY_BRAIDS)
            .withClothes(WeightedPool.of(
                new Weighted<>(new ClothingPreset(
                    TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_BROWN, CharacterClothesRegistryME.Base.PANTS_DARK_BROWN),
                    TexturePreset.even(
                        CharacterClothesRegistryME.Over.SHIRT_BEIGE,
                        CharacterClothesRegistryME.Over.SHIRT_BURGUNDY), WeightedPool.empty()), 3),
                new Weighted<>(new ClothingPreset(
                    TexturePreset.even(
                        CharacterClothesRegistryME.Base.PANTS_BROWN,
                        CharacterClothesRegistryME.Base.PANTS_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty()
                ), 1)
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

        MIGHTY = TexturePresetDataPool.build(BASE_PRESET.withMaterials(CharacterMaterialTypes.HAIR, WeightedPool.empty()), Map.of(
            EntityCategories.MALE, WeightedPool.of(MIGHTY_PRESET)
        ));
    }
    // endregion
}
