package net.sevenstars.middleearth.features.npcs.texturepresets.pools.brigand;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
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

public class BrigandTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset MALE_PRESET;
    private final static TexturePreset FEMALE_PRESET;
    private final static TexturePreset CHIEF_PRESET;

    public final static TexturePresetDataPool THUG;
    public final static TexturePresetDataPool MERCENARY;
    public final static TexturePresetDataPool CHIEF;

    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.BRIGAND_THUG, THUG),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.BRIGAND_MERCENARY, MERCENARY),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.BRIGAND_CHIEF, CHIEF)
        );
    }

    //region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
                .withMaterials(CharacterMaterialTypes.SKIN,
                    CharacterMaterialsRegistryME.Skin.PALE,
                    CharacterMaterialsRegistryME.Skin.BEIGE,
                    CharacterMaterialsRegistryME.Skin.TAN_DESATURATED,
                    CharacterMaterialsRegistryME.Skin.DARK_BEIGE)
                .withPatterns(NpcRenderedPart.EAR, CharacterPatternsRegistryME.Skins.Ear.SQUARE, CharacterPatternsRegistryME.Skins.Ear.NORMAL)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.COMMON)
                .withMaterials(CharacterMaterialTypes.EYE,
                    CharacterMaterialsRegistryME.Eye.GREEN,
                    CharacterMaterialsRegistryME.Eye.DARK_GREEN,
                    CharacterMaterialsRegistryME.Eye.BLACK,
                    CharacterMaterialsRegistryME.Eye.BROWN)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_SILVER,
                    CharacterMaterialsRegistryME.Hair.GREASY_SILVER,
                    CharacterMaterialsRegistryME.Hair.GRAY_BEADS,
                    CharacterMaterialsRegistryME.Hair.BROWN_SILVER,
                    CharacterMaterialsRegistryME.Hair.BROWN_BEADS,
                    CharacterMaterialsRegistryME.Hair.DARK_BROWN_SILVER,
                    CharacterMaterialsRegistryME.Hair.BLACK_SILVER,
                    CharacterMaterialsRegistryME.Hair.COLD_BLACK_SILVER)
                .withPatterns(NpcRenderedPart.EYEBROW, CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC)
                .withClothes(WeightedPool.of(new ClothingPreset(
                            TexturePreset.even(
                                CharacterClothesRegistryME.Base.PANTS_DARK_BROWN,
                                CharacterClothesRegistryME.Base.PANTS_BROWN,
                                CharacterClothesRegistryME.Base.PANTS_BEIGE),
                            TexturePreset.even(CharacterClothesRegistryME.Over.SHIRT_BURGUNDY, CharacterClothesRegistryME.Over.SHIRT_BEIGE),
                            TexturePreset.even(CharacterClothesRegistryME.Extra.SCARF_DARK_BROWN, CharacterClothesRegistryME.Extra.SCARF_BROWN)
                    )));

        MALE_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
                .withPatterns(NpcRenderedPart.BODY,
                    CharacterPatternsRegistryME.Skins.Body.MUSCULAR,
                    CharacterPatternsRegistryME.Skins.Body.FAT,
                    CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
                .withPatterns(NpcRenderedPart.EYEBROW,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.UNI,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.LONG,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.THICK)
                .withPatterns(NpcRenderedPart.HAIR,
                    TexturePreset.EMPTY,
                    CharacterPatternsRegistryME.Hairs.Hair.SHORT,
                    CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES,
                    CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING,
                    CharacterPatternsRegistryME.Hairs.Hair.SIDE_BALDING,
                    CharacterPatternsRegistryME.Hairs.Hair.BOWL)
                .withPatterns(NpcRenderedPart.BEARD, WeightedPool.of(
                        new Weighted<>(TexturePreset.EMPTY, 3),
                        new Weighted<>(CharacterPatternsRegistryME.Hairs.Beard.SHORT, 1)
                ));

        FEMALE_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.FEMALE)
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM, CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
                .withPatterns(NpcRenderedPart.HAIR,
                    CharacterPatternsRegistryME.Hairs.Hair.LONG,
                    CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
                    CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG);

        CHIEF_PRESET = MALE_PRESET
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT)
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_GOLD,
                    CharacterMaterialsRegistryME.Hair.GREASY_GOLD,
                    CharacterMaterialsRegistryME.Hair.GRAY_GOLD,
                    CharacterMaterialsRegistryME.Hair.BROWN_GOLD,
                    CharacterMaterialsRegistryME.Hair.DARK_BROWN_GOLD,
                    CharacterMaterialsRegistryME.Hair.BLACK_GOLD,
                    CharacterMaterialsRegistryME.Hair.COLD_BLACK_GOLD,
                    CharacterMaterialsRegistryME.Hair.WHITE_GOLD)
                .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 5),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SHORT, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.SIDE_BALDING, 1)
                ))
                .withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 2),
                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
                ));
    }
    // endregion

    // region [DATAS]
    static {
        THUG = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
            EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
        ));

        MERCENARY = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
            EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
        ));

        CHIEF = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(
                    new Weighted<>(CHIEF_PRESET, 1),
                    new Weighted<>(CHIEF_PRESET
                            .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.BLIND_LEFT)
                            .withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                                    new Weighted<>(TexturePreset.EMPTY, 2),
                                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 2),
                                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1))), 1),
                    new Weighted<>(CHIEF_PRESET
                            .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.BLIND_RIGHT)
                            .withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                                    new Weighted<>(TexturePreset.EMPTY, 2),
                                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 2))), 1)
            )
        ));
    }
    // endregion
}
