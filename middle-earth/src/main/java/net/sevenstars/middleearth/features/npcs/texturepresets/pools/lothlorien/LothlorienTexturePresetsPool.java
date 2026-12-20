package net.sevenstars.middleearth.features.npcs.texturepresets.pools.lothlorien;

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

public class LothlorienTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.LOTHLORIEN);

    private static final TexturePreset BASE_PRESET = TexturePreset.BLANK
        .withMaterials(CharacterMaterialTypes.SKIN, CharacterMaterialsRegistryME.Skin.PALE, CharacterMaterialsRegistryME.Skin.BEIGE)
        .withPatterns(NpcRenderedPart.EAR, CharacterPatternsRegistryME.Skins.Ear.POINTY, CharacterPatternsRegistryME.Skins.Ear.SMALL_POINTY)
        .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.COMMON)
        .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.DEEP_BLUE, CharacterMaterialsRegistryME.Eye.BLACK)
        .withMaterials(CharacterMaterialTypes.HAIR,
            CharacterMaterialsRegistryME.Hair.BLACK_SILVER,
            CharacterMaterialsRegistryME.Hair.DARK_BROWN_SILVER,
            CharacterMaterialsRegistryME.Hair.BLONDE_SILVER,
            CharacterMaterialsRegistryME.Hair.GRAY_BEADS,
            CharacterMaterialsRegistryME.Hair.STRAW_SILVER)
        .withPatterns(NpcRenderedPart.EYEBROW, CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC)
        .withClothes(WeightedPool.of(new ClothingPreset(
                    TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_BEIGE, CharacterClothesRegistryME.Base.PANTS_BROWN),
                    WeightedPool.of(
                            new Weighted<>(CharacterClothesRegistryME.Over.SILVER_TUNIC, 1),
                            new Weighted<>(CharacterClothesRegistryME.Over.TAN_TUNIC, 2)
                    ),
                    TexturePreset.even(CharacterClothesRegistryME.Extra.RED_HOUPPELANDE, TexturePreset.EMPTY)
            )));

    private static final TexturePreset MALE_PRESET = BASE_PRESET
        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.SLIM)
        .withPatterns(NpcRenderedPart.HAIR, CharacterPatternsRegistryME.Hairs.Hair.UNCUT, CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG);

    private static final TexturePreset FEMALE_PRESET = BASE_PRESET
        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.FEMALE)
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM, CharacterPatternsRegistryME.Skins.Body.FEMALE)
        .withPatterns(NpcRenderedPart.HAIR,
            CharacterPatternsRegistryME.Hairs.Hair.LONG,
            CharacterPatternsRegistryME.Hairs.Hair.FLAT_LONG,
            CharacterPatternsRegistryME.Hairs.Hair.VERY_LONG);

    private static final TexturePreset LORD_PRESET = MALE_PRESET
        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR)
        .withMaterials(CharacterMaterialTypes.HAIR,
            CharacterMaterialsRegistryME.Hair.BLONDE_GOLD,
            CharacterMaterialsRegistryME.Hair.GRAY_GOLD,
            CharacterMaterialsRegistryME.Hair.STRAW_GOLD);

    public static final RegistryKey<TexturePresetDataPool> ELF = POOL.define("elf", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
        EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> LORD = POOL.define("lord", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(LORD_PRESET.withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                        new Weighted<>(TexturePreset.EMPTY, 30),
                        new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                        new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
                )))
    )));
}
