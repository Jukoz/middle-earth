package net.sevenstars.middleearth.features.npcs.texturepresets.pools.woodlandrealm;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetPool;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.ClothingPreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;

import java.util.Map;

public class WoodlandRealmTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.WOODLAND_REALM);

    private static final TexturePreset BASE_PRESET = TexturePreset.BLANK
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

    private static final TexturePreset MALE_PRESET = BASE_PRESET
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

    private static final TexturePreset FEMALE_PRESET = BASE_PRESET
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

    private static final TexturePreset ELITE_PRESET = MALE_PRESET
            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.MALE)
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR)
            .withMaterials(CharacterMaterialTypes.HAIR,
                CharacterMaterialsRegistryME.Hair.RED_SILVER,
                CharacterMaterialsRegistryME.Hair.BLACK_SILVER);

    private static final WeightedPool<ClothingPreset> SENTINEL_CLOTHES = WeightedPool.of(new ClothingPreset(
            TexturePreset.even(CharacterClothesRegistryME.Base.PANTS_DARK_BROWN, CharacterClothesRegistryME.Base.PANTS_BROWN),
            WeightedPool.of(CharacterClothesRegistryME.Over.SHIRT_BURGUNDY),
            TexturePreset.even(CharacterClothesRegistryME.Extra.SCARF_DARK_BROWN, CharacterClothesRegistryME.Extra.SCARF_BROWN)));

    private static final WeightedPool<ClothingPreset> NIGHTSHADE_CLOTHES = WeightedPool.of(new ClothingPreset(
            WeightedPool.of(CharacterClothesRegistryME.Base.PANTS_NIGHTSHADE),
            WeightedPool.of(CharacterClothesRegistryME.Over.SHIRT_NIGHTSHADE),
            WeightedPool.of(
                    new Weighted<>(TexturePreset.EMPTY, 2),
                    new Weighted<>(CharacterClothesRegistryME.Extra.SCARF_NIGHTSHADE, 2),
                    new Weighted<>(CharacterClothesRegistryME.Extra.SCARF_TEAL, 1),
                    new Weighted<>(CharacterClothesRegistryME.Extra.SCARF_RED, 1))));

    public static final RegistryKey<TexturePresetDataPool> ELF = POOL.define("elf", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
        EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> SENTINEL = POOL.define("sentinel", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(MALE_PRESET.withClothes(SENTINEL_CLOTHES)),
        EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET.withClothes(SENTINEL_CLOTHES))
    )));

    public static final RegistryKey<TexturePresetDataPool> NIGHTSHADE = POOL.define("nightshade", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(MALE_PRESET.withClothes(NIGHTSHADE_CLOTHES)),
        EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET.withClothes(NIGHTSHADE_CLOTHES))
    )));

    public static final RegistryKey<TexturePresetDataPool> COMMANDER = POOL.define("commander", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(ELITE_PRESET.withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                        new Weighted<>(TexturePreset.EMPTY, 30),
                        new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                        new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
                )))
    )));

    public static final RegistryKey<TexturePresetDataPool> WARDEN_OF_THE_GLADE = POOL.define("warden_of_the_glade", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(ELITE_PRESET.withPatterns(NpcRenderedPart.SCAR, WeightedPool.of(
                        new Weighted<>(TexturePreset.EMPTY, 30),
                        new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT, 1),
                        new Weighted<>(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT, 1)
                )))
    )));
}
