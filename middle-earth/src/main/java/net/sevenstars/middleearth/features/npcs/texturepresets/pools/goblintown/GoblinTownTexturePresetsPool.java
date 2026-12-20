package net.sevenstars.middleearth.features.npcs.texturepresets.pools.goblintown;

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
import net.sevenstars.middleearth.features.npcs.texturepresets.*;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.Map;

public class GoblinTownTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.GOBLIN_TOWN);

    private static final TexturePreset BASE_PRESET = TexturePreset.BLANK
        .withMaterials(CharacterMaterialTypes.SKIN,
            CharacterMaterialsRegistryME.Skin.BEIGE,
            CharacterMaterialsRegistryME.Skin.PALE,
            CharacterMaterialsRegistryME.Skin.DARK_BEIGE,
            CharacterMaterialsRegistryME.Skin.PINK,
            CharacterMaterialsRegistryME.Skin.TAN,
            CharacterMaterialsRegistryME.Skin.TAN_DESATURATED)
        .withPatterns(NpcRenderedPart.HEAD,
            CharacterPatternsRegistryME.Skins.Head.GOBLIN,
            CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
            CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
        .withPatterns(NpcRenderedPart.EAR,
            CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
            CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
            CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY)
        .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.YELLOW)
        .withEmissiveEyes(true)
        .withMaterials(CharacterMaterialTypes.HAIR,
            CharacterMaterialsRegistryME.Hair.GREASY_COPPER,
            CharacterMaterialsRegistryME.Hair.GRAY_COPPER,
            CharacterMaterialsRegistryME.Hair.BLACK_COPPER)
        .withClothes(WeightedPool.of(new ClothingPreset(TexturePreset.even(CharacterClothesRegistryME.Base.THONG_BROWN, CharacterClothesRegistryME.Base.THONG_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty())));

    private static final TexturePreset WEAK_PRESET = BASE_PRESET
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE)
        .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                new Weighted<>(TexturePreset.EMPTY, 4),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
        ))
        .withClothes(WeightedPool.of(new ClothingPreset(TexturePreset.even(CharacterClothesRegistryME.Base.THONG_BROWN, CharacterClothesRegistryME.Base.THONG_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty())));

    private static final TexturePreset WARRIOR_PRESET = BASE_PRESET
        .withPatterns(NpcRenderedPart.HEAD,
            CharacterPatternsRegistryME.Skins.Head.GOBLIN,
            CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
            CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE,
            CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW)
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM)
        .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
            new Weighted<>(TexturePreset.EMPTY, 4),
            new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
            new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
            new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
        ))
        .withClothes(WeightedPool.of(new ClothingPreset(TexturePreset.even(CharacterClothesRegistryME.Base.THONG_BROWN, CharacterClothesRegistryME.Base.THONG_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty())));

    private static final TexturePreset BRUTE_PRESET = WARRIOR_PRESET
        .withPatterns(NpcRenderedPart.HEAD, WeightedPool.empty())
        .withPatterns(NpcRenderedPart.EYE, WeightedPool.empty())
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT)
        .withMaterials(CharacterMaterialTypes.HAIR,
            CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_GOLD,
            CharacterMaterialsRegistryME.Hair.GREASY_GOLD,
            CharacterMaterialsRegistryME.Hair.BLACK_GOLD);

    public static final RegistryKey<TexturePresetDataPool> GOBLIN = POOL.define("goblin", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(
            new Weighted<>(WEAK_PRESET
                .withPatterns(NpcRenderedPart.EYE,
                    CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                    CharacterPatternsRegistryME.Eyes.Eye.SMALL,
                    CharacterPatternsRegistryME.Eyes.Eye.COMMON), 1),
            new Weighted<>(WEAK_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL), 1),
            new Weighted<>(WEAK_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE), 1)
        )
    )));

    public static final RegistryKey<TexturePresetDataPool> WARRIOR = POOL.define("warrior", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(
            new Weighted<>(WARRIOR_PRESET
                .withPatterns(NpcRenderedPart.HEAD,
                    CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
                    CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW)
                .withPatterns(NpcRenderedPart.EYE,
                    CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                    CharacterPatternsRegistryME.Eyes.Eye.COMMON), 1),
            new Weighted<>(WARRIOR_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL), 1),
            new Weighted<>(WARRIOR_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE), 1)
        )
    )));

    public static final RegistryKey<TexturePresetDataPool> BRUTE = POOL.define("brute", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(
            new Weighted<>(BRUTE_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_VERY_HIGH_WIDE), 1),
            new Weighted<>(BRUTE_PRESET
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_DUMB)
                .withPatterns(NpcRenderedPart.EYE,
                    CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE,
                    CharacterPatternsRegistryME.Eyes.Eye.COMMON_HIGH), 1)
        )
    )));
}
