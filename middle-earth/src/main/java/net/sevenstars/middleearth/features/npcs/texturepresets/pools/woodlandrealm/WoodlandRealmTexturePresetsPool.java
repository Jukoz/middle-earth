package net.sevenstars.middleearth.features.npcs.texturepresets.pools.woodlandrealm;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.ClothingPreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;

import java.util.List;
import java.util.Map;

public class WoodlandRealmTexturePresetsPool {
    private final static TexturePreset BASE_PRESET;
    private final static TexturePreset MALE_PRESET;
    private final static TexturePreset FEMALE_PRESET;
    private final static TexturePreset ELITE_PRESET;

    public final static TexturePresetDataPool COMMON;
    public final static TexturePresetDataPool SENTINEL;
    public final static TexturePresetDataPool NIGHTSHADE;
    public final static TexturePresetDataPool COMMANDER;
    public final static TexturePresetDataPool WARDEN_OF_THE_GLADE;

    public static List<TexturePresetsRegistry.RegisterableNpcTextureData> fetchAll() {
        return List.of(
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.WOODLAND_REALM_ELF, COMMON),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.WOODLAND_REALM_SENTINEL, SENTINEL),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.WOODLAND_REALM_NIGHTSHADE, NIGHTSHADE),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.WOODLAND_REALM_COMMANDER, COMMANDER),
                new TexturePresetsRegistry.RegisterableNpcTextureData(TexturePresetsRegistry.WOODLAND_REALM_WARDEN_OF_THE_GLADE, WARDEN_OF_THE_GLADE)
        );
    }

    //region [PRESETS]
    static {
        BASE_PRESET = TexturePreset.BLANK
                .withMaterials(CharacterMaterialTypes.SKIN, CharacterMaterialsRegistryME.Skin.PALE, CharacterMaterialsRegistryME.Skin.BEIGE)
                .withPatterns(NpcRenderedPart.EAR, CharacterPatternsRegistryME.Skins.Ear.SMALL)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.COMMON)
                .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.BROWN, CharacterMaterialsRegistryME.Eye.GREEN)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.RED_SILVER,
                    CharacterMaterialsRegistryME.Hair.DARK_BROWN_SILVER,
                    CharacterMaterialsRegistryME.Hair.BLACK_SILVER)
                .withPatterns(NpcRenderedPart.EYEBROW,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC,
                    CharacterPatternsRegistryME.Hairs.Eyebrow.SHORT);

        MALE_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.SLIM)
                .withPatterns(NpcRenderedPart.HAIR, CharacterPatternsRegistryME.Hairs.Hair.UNCUT, CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG)
                .withClothes(WeightedPool.of(new ClothingPreset(
                            TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_DARK_BROWN, CharacterClothesRegistryME.Base.PANTS_BROWN),
                            TexturePreset.even(
                                CharacterClothesRegistryME.Over.SHIRT_BEIGE,
                                CharacterClothesRegistryME.Over.SILVER_TUNIC,
                                CharacterClothesRegistryME.Over.TAN_TUNIC,
                                CharacterClothesRegistryME.Over.SHIRT_BURGUNDY), WeightedPool.empty()
                    )));

        FEMALE_PRESET = TexturePreset.BLANK
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.FEMALE)
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM, CharacterPatternsRegistryME.Skins.Body.FEMALE)
                .withPatterns(NpcRenderedPart.HAIR,
                    CharacterPatternsRegistryME.Hairs.Hair.LONG,
                    CharacterPatternsRegistryME.Hairs.Hair.FLAT_LONG,
                    CharacterPatternsRegistryME.Hairs.Hair.VERY_LONG)
                .withClothes(WeightedPool.of(new ClothingPreset(
                            TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_DARK_BROWN, CharacterClothesRegistryME.Base.PANTS_BROWN),
                            TexturePreset.even(
                                CharacterClothesRegistryME.Over.SHIRT_BEIGE,
                                CharacterClothesRegistryME.Over.SHIRT_BURGUNDY), WeightedPool.empty()
                    )));

        ELITE_PRESET = MALE_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
                .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR)
                .withMaterials(CharacterMaterialTypes.HAIR,
                    CharacterMaterialsRegistryME.Hair.RED_SILVER,
                    CharacterMaterialsRegistryME.Hair.BLACK_SILVER);
    }
    // endregion

    // region [DATAS]
    static {
        COMMON = TexturePresetDataPool.build(BASE_PRESET, Map.of(
            EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
            EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
        ));

        SENTINEL = TexturePresetDataPool.build(BASE_PRESET.withClothes(WeightedPool.of(new ClothingPreset(
                                 TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_DARK_BROWN, CharacterClothesRegistryME.Base.PANTS_BROWN),
                                    WeightedPool.of(CharacterClothesRegistryME.Over.SHIRT_BURGUNDY),
                                 TexturePreset.even(CharacterClothesRegistryME.Extra.SCARF_DARK_BROWN, CharacterClothesRegistryME.Extra.SCARF_BROWN)
                            ))), Map.of(
            EntityCategories.MALE, WeightedPool.of(MALE_PRESET.withClothes(WeightedPool.empty())),
            EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET.withClothes(WeightedPool.empty()))
        ));

        NIGHTSHADE = TexturePresetDataPool.build(BASE_PRESET.withClothes(WeightedPool.of(new ClothingPreset(
                                    WeightedPool.of(CharacterClothesRegistryME.Base.PANTS_NIGHTSHADE),
                                    WeightedPool.of(CharacterClothesRegistryME.Over.SHIRT_NIGHTSHADE),
                                   WeightedPool.of(
            new Weighted<>(TexturePreset.EMPTY, 2),
                                            new Weighted<>(CharacterClothesRegistryME.Extra.SCARF_NIGHTSHADE, 2),
                                            new Weighted<>(CharacterClothesRegistryME.Extra.SCARF_TEAL, 1),
                                            new Weighted<>(CharacterClothesRegistryME.Extra.SCARF_RED, 1)
                                    )
                            ))), Map.of(
            EntityCategories.MALE, WeightedPool.of(MALE_PRESET.withClothes(WeightedPool.empty())),
            EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET.withClothes(WeightedPool.empty()))
        ));

        COMMANDER = TexturePresetDataPool.build(BASE_PRESET
                               .withMaterials(CharacterMaterialTypes.HAIR, WeightedPool.empty()), Map.of(
            EntityCategories.MALE, WeightedPool.of(ELITE_PRESET.withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                            new Weighted<>(TexturePreset.EMPTY, 30),
                            new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                            new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
                    )))
        ));

        WARDEN_OF_THE_GLADE = TexturePresetDataPool.build(BASE_PRESET.withMaterials(CharacterMaterialTypes.HAIR, WeightedPool.empty()), Map.of(
            EntityCategories.MALE, WeightedPool.of(ELITE_PRESET.withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                            new Weighted<>(TexturePreset.EMPTY, 30),
                            new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                            new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
                    )))
        ));
    }
    // endregion
}
