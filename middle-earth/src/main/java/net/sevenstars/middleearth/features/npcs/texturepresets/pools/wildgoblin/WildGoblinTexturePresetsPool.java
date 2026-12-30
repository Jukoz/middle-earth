package net.sevenstars.middleearth.features.npcs.texturepresets.pools.wildgoblin;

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
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.OrcFaces;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.Map;

public class WildGoblinTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.WILD_GOBLINS);

    private static final TexturePreset BASE_PRESET = TexturePreset.BLANK
        .withMaterials(CharacterMaterialTypes.SKIN, CharacterMaterialsRegistryME.Skin.PALE_WHITE, CharacterMaterialsRegistryME.Skin.PINK)
        .withPatterns(NpcRenderedPart.EAR,
            CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
            CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
            CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY)
        .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.RED)
        .withEmissiveEyes()
        .withMaterials(CharacterMaterialTypes.HAIR,
            CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_ALMANDINE,
            CharacterMaterialsRegistryME.Hair.GREASY_ALMANDINE,
            CharacterMaterialsRegistryME.Hair.BLACK_ALMANDINE)
        .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
            new Weighted<>(TexturePreset.EMPTY, 4),
            new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
            new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
            new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
        ))
        .withClothes(WeightedPool.of(new ClothingPreset(TexturePreset.even(CharacterClothesRegistryME.Base.THONG_BROWN, CharacterClothesRegistryME.Base.THONG_DARK_BROWN), WeightedPool.empty(), WeightedPool.empty())));

    private static final TexturePreset WEAK_PRESET = BASE_PRESET
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE);

    private static final TexturePreset WARRIOR_PRESET = BASE_PRESET
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM);

    private static final TexturePreset BRUTE_PRESET = WARRIOR_PRESET
        .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT)
        .withMaterials(CharacterMaterialTypes.HAIR,
            CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_GOLD,
            CharacterMaterialsRegistryME.Hair.GREASY_GOLD,
            CharacterMaterialsRegistryME.Hair.BLACK_GOLD);

    public static final RegistryKey<TexturePresetDataPool> WEAK = POOL.define("weak", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, OrcFaces.small(WEAK_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> WARRIOR = POOL.define("warrior", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, OrcFaces.small(WARRIOR_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> BRUTE = POOL.define("brute", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, OrcFaces.uruk(BRUTE_PRESET)
    )));
}
