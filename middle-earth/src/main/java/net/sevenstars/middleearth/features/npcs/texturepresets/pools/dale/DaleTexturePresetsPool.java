package net.sevenstars.middleearth.features.npcs.texturepresets.pools.dale;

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

public class DaleTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.DALE);

    private static final TexturePreset BASE_PRESET = TexturePreset.BLANK
            .withMaterials(CharacterMaterialTypes.SKIN, CharacterMaterialsRegistryME.Skin.PALE, CharacterMaterialsRegistryME.Skin.BEIGE)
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
                CharacterMaterialsRegistryME.Hair.GRAY_COPPER,
                CharacterMaterialsRegistryME.Hair.GREASY_COPPER,
                CharacterMaterialsRegistryME.Hair.BROWN_COPPER,
                CharacterMaterialsRegistryME.Hair.DARK_BROWN_COPPER)
            .withPatterns(NpcRenderedPart.EYEBROW, CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC)
            .withClothes(WeightedPool.of(new ClothingPreset(
                        TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_DARK_BROWN, CharacterClothesRegistryME.Base.PANTS_BROWN),
                        TexturePreset.even(
                            CharacterClothesRegistryME.Over.SHIRT_BEIGE,
                            CharacterClothesRegistryME.Over.SIMPLE_SHIRT,
                            CharacterClothesRegistryME.Over.SHORT_CHEMISE_RED,
                            CharacterClothesRegistryME.Over.SHIRT_BURGUNDY,
                            CharacterClothesRegistryME.Over.BROWN_TOWNSMAN_SHIRT),
                        TexturePreset.even(
                            CharacterClothesRegistryME.Extra.RED_HOUPPELANDE,
                            CharacterClothesRegistryME.Extra.PURPLE_HOUPPELANDE,
                            CharacterClothesRegistryME.Extra.RICH_HOUPPELANDE,
                            TexturePreset.EMPTY)
                )));

    private static final TexturePreset MALE_PRESET = BASE_PRESET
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
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES,
                CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING,
                CharacterPatternsRegistryME.Hairs.Hair.SIDE_BALDING,
                CharacterPatternsRegistryME.Hairs.Hair.BOWL)
            .withPatterns(NpcRenderedPart.BEARD, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 8),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Beard.SHORT, 2),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Beard.FANCY_MUSTACHE_ORNAMENTED, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Hairs.Beard.SEMI_LONG, 2),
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
                CharacterMaterialsRegistryME.Hair.BROWN_GOLD,
                CharacterMaterialsRegistryME.Hair.DARK_BROWN_GOLD,
                CharacterMaterialsRegistryME.Hair.BLACK_GOLD,
                CharacterMaterialsRegistryME.Hair.COLD_BLACK_GOLD,
                CharacterMaterialsRegistryME.Hair.GRAY_GOLD)
            .withPatterns(NpcRenderedPart.HAIR,
                CharacterPatternsRegistryME.Hairs.Hair.SHORT,
                CharacterPatternsRegistryME.Hairs.Hair.SHARP,
                CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES,
                CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING,
                CharacterPatternsRegistryME.Hairs.Hair.SIDE_BALDING)
            .withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 18),
                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                    new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
            ));

    public static final RegistryKey<TexturePresetDataPool> PEASANT = POOL.define("peasant", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
        EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> SOLDIER = POOL.define("soldier", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(
                new Weighted<>(MALE_PRESET, 38),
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
