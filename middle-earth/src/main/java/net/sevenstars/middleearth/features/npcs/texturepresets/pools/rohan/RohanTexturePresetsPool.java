package net.sevenstars.middleearth.features.npcs.texturepresets.pools.rohan;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetPool;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.ClothingPreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.Map;

public class RohanTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.ROHAN);

    private static final TexturePreset BASE_PRESET = TexturePreset.BLANK
        .withMaterials(CharacterMaterialTypes.SKIN,
            CharacterMaterialsRegistryME.Skin.PALE,
            CharacterMaterialsRegistryME.Skin.BEIGE,
            CharacterMaterialsRegistryME.Skin.TAN)
        .withPatterns(NpcRenderedPart.EAR, CharacterPatternsRegistryME.Skins.Ear.SQUARE, CharacterPatternsRegistryME.Skins.Ear.NORMAL)
        .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.COMMON)
        .withMaterials(CharacterMaterialTypes.EYE,
            CharacterMaterialsRegistryME.Eye.BLUE,
            CharacterMaterialsRegistryME.Eye.NAVY,
            CharacterMaterialsRegistryME.Eye.GREEN,
            CharacterMaterialsRegistryME.Eye.DARK_GREEN,
            CharacterMaterialsRegistryME.Eye.BLACK,
            CharacterMaterialsRegistryME.Eye.BROWN)
        .withMaterials(CharacterMaterialTypes.HAIR,
            CharacterMaterialsRegistryME.Hair.STRAW_ALMANDINE,
            CharacterMaterialsRegistryME.Hair.STRAW_COPPER,
            CharacterMaterialsRegistryME.Hair.BLONDE_ALMANDINE,
            CharacterMaterialsRegistryME.Hair.BLONDE_COPPER,
            CharacterMaterialsRegistryME.Hair.DIRTY_BLONDE_ALMANDINE,
            CharacterMaterialsRegistryME.Hair.DIRTY_BLONDE_COPPER,
            CharacterMaterialsRegistryME.Hair.GINGER_ALMANDINE,
            CharacterMaterialsRegistryME.Hair.GINGER_COPPER)
        .withPatterns(NpcRenderedPart.EYEBROW, CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC)
        .withClothes(WeightedPool.of(

                        new Weighted<>(new ClothingPreset(
                                TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_BEIGE, CharacterClothesRegistryME.Base.PANTS_BROWN),
                                TexturePreset.even(
                                    CharacterClothesRegistryME.Over.SHIRT_BEIGE,
                                    CharacterClothesRegistryME.Over.SHORT_CHEMISE_BEIGE,
                                    CharacterClothesRegistryME.Over.SIMPLE_SHIRT,
                                    CharacterClothesRegistryME.Over.SHIRT_BURGUNDY,
                                    CharacterClothesRegistryME.Over.BROWN_TOWNSMAN_SHIRT),
                                WeightedPool.of(
                                        new Weighted<>(CharacterClothesRegistryME.Extra.RED_HOUPPELANDE, 1),
                                        new Weighted<>(TexturePreset.EMPTY, 4)
                                )), 2),
                        new Weighted<>(new ClothingPreset(
                                TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_BEIGE, CharacterClothesRegistryME.Base.PANTS_BROWN),
                                TexturePreset.even(
                                    CharacterClothesRegistryME.Over.SHIRT_BEIGE,
                                    CharacterClothesRegistryME.Over.SIMPLE_SHIRT,
                                    CharacterClothesRegistryME.Over.SHIRT_BURGUNDY),
                                TexturePreset.even(CharacterClothesRegistryME.Extra.GREEN_COTTE, TexturePreset.EMPTY)
                        ), 1)

        ));

    private static final TexturePreset MALE_PRESET = BASE_PRESET
        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
        .withPatterns(NpcRenderedPart.BODY,
            CharacterPatternsRegistryME.Skins.Body.MUSCULAR,
            CharacterPatternsRegistryME.Skins.Body.FAT,
            CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
        .withPatterns(NpcRenderedPart.EYEBROW,
            CharacterPatternsRegistryME.Hairs.Eyebrow.UNI,
            CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC,
            CharacterPatternsRegistryME.Hairs.Eyebrow.LONG,
            CharacterPatternsRegistryME.Hairs.Eyebrow.THICK)
        .withPatterns(NpcRenderedPart.HAIR,
            CharacterPatternsRegistryME.Hairs.Hair.SHORT,
            CharacterPatternsRegistryME.Hairs.Hair.LONG,
            CharacterPatternsRegistryME.Hairs.Hair.UNCUT)
        .withPatterns(NpcRenderedPart.BEARD, WeightedPool.of(
            new Weighted<>(TexturePreset.EMPTY, 2),
            new Weighted<>(CharacterPatternsRegistryME.Hairs.Beard.SHORT, 1),
            new Weighted<>(CharacterPatternsRegistryME.Hairs.Beard.SINGLE, 1)
        ));

    private static final TexturePreset FEMALE_PRESET = BASE_PRESET
        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.FEMALE)
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM, CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
        .withPatterns(NpcRenderedPart.HAIR,
            CharacterPatternsRegistryME.Hairs.Hair.LONG,
            CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
            CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG);

    private static final TexturePreset LORD_PRESET = MALE_PRESET
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT)
        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
        .withMaterials(CharacterMaterialTypes.HAIR,
            CharacterMaterialsRegistryME.Hair.STRAW_SILVER,
            CharacterMaterialsRegistryME.Hair.STRAW_GOLD,
            CharacterMaterialsRegistryME.Hair.BLONDE_SILVER,
            CharacterMaterialsRegistryME.Hair.BLONDE_GOLD,
            CharacterMaterialsRegistryME.Hair.DIRTY_BLONDE_SILVER,
            CharacterMaterialsRegistryME.Hair.DIRTY_BLONDE_GOLD,
            CharacterMaterialsRegistryME.Hair.GINGER_SILVER,
            CharacterMaterialsRegistryME.Hair.GINGER_GOLD)
        .withPatterns(NpcRenderedPart.HAIR,
            CharacterPatternsRegistryME.Hairs.Hair.SHORT,
            CharacterPatternsRegistryME.Hairs.Hair.LONG,
            CharacterPatternsRegistryME.Hairs.Hair.UNCUT)
        .withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
            new Weighted<>(TexturePreset.EMPTY, 2),
            new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
            new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
        ));

    public static final RegistryKey<TexturePresetDataPool> PEASANT = POOL.define("peasant", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
        EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> SOLDIER = POOL.define("soldier", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(
                new Weighted<>(MALE_PRESET, 18),
                new Weighted<>(MALE_PRESET
                        .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.BLIND_LEFT)
                        .withPatterns(NpcRenderedPart.SCAR, CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT), 1),
                new Weighted<>(MALE_PRESET
                        .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.BLIND_RIGHT)
                        .withPatterns(NpcRenderedPart.SCAR, CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT), 1)
        )
    )));

    public static final RegistryKey<TexturePresetDataPool> LORD = POOL.define("lord", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(LORD_PRESET)
    )));
}
