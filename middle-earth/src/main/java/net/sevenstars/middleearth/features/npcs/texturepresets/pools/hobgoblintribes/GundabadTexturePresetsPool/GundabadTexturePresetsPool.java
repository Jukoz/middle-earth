package net.sevenstars.middleearth.features.npcs.texturepresets.pools.hobgoblintribes.GundabadTexturePresetsPool;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetPool;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.CharacterMaterialsRegistryME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePreset;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.Map;

public class GundabadTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD);

    private static final TexturePreset BASE_PRESET = TexturePreset.BLANK
            .withMaterials(CharacterMaterialTypes.SKIN,
                CharacterMaterialsRegistryME.Skin.PALE_WHITE,
                CharacterMaterialsRegistryME.Skin.LIGHT_GREY)
            .withPatterns(NpcRenderedPart.EAR,
                CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY)
            .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.ICE)
            .withEmissiveEyes(true)
            .withMaterials(CharacterMaterialTypes.HAIR,
                CharacterMaterialsRegistryME.Hair.GREASY_COPPER,
                CharacterMaterialsRegistryME.Hair.GRAY_BEADS,
                CharacterMaterialsRegistryME.Hair.GRAY_COPPER);

    private static final TexturePreset GOBLIN_PRESET = BASE_PRESET
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM)
            .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                new Weighted<>(TexturePreset.EMPTY, 3),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
            ));

    private static final TexturePreset HOBGOBLIN_PRESET = GOBLIN_PRESET
            .withPatterns(NpcRenderedPart.HEAD, WeightedPool.empty())
            .withPatterns(NpcRenderedPart.EYE, WeightedPool.empty())
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT);

    public static final RegistryKey<TexturePresetDataPool> GOBLIN = POOL.define("goblin", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(
                new Weighted<>(GOBLIN_PRESET
                        .withPatterns(NpcRenderedPart.HEAD,
                            CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
                            CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW)
                        .withPatterns(NpcRenderedPart.EYE,
                            CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                            CharacterPatternsRegistryME.Eyes.Eye.COMMON), 1),
                new Weighted<>(GOBLIN_PRESET
                        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL)
                        .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL), 1),
                new Weighted<>(GOBLIN_PRESET
                        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
                        .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE), 1)
        )
    )));

    public static final RegistryKey<TexturePresetDataPool> HOBGOBLIN = POOL.define("hobgoblin", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, WeightedPool.of(
                new Weighted<>(HOBGOBLIN_PRESET
                        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB)
                        .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_VERY_HIGH_WIDE), 1),
                new Weighted<>(HOBGOBLIN_PRESET
                        .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_DUMB)
                        .withPatterns(NpcRenderedPart.EYE,
                            CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE,
                            CharacterPatternsRegistryME.Eyes.Eye.COMMON_HIGH), 1)
        )
    )));
}
