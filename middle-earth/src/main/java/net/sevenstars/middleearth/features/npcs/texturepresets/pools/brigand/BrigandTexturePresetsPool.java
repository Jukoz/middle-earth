package net.sevenstars.middleearth.features.npcs.texturepresets.pools.brigand;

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

public class BrigandTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.BRIGAND);

    private static final TexturePreset BASE_PRESET = TexturePreset.BLANK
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

    private static final TexturePreset MALE_PRESET = BASE_PRESET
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

    private static final TexturePreset FEMALE_PRESET = BASE_PRESET
            .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.FEMALE)
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM, CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
            .withPatterns(NpcRenderedPart.HAIR,
                CharacterPatternsRegistryME.Hairs.Hair.LONG,
                CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
                CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG);

    private static final TexturePreset CHIEF_PRESET = MALE_PRESET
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

    public static final RegistryKey<TexturePresetDataPool> THUG = POOL.define("thug", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
        EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> MERCENARY = POOL.define("mercenary", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(MALE_PRESET),
        EntityCategories.FEMALE, WeightedPool.of(FEMALE_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> CHIEF = POOL.define("chief", new TexturePresetDataPool(Map.of(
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
    )));
}
