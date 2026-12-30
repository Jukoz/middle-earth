package net.sevenstars.middleearth.features.npcs.texturepresets.pools.hobgoblintribes;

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
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.OrcFaces;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.Map;

public class GundabadTexturePresetsPool {
    public static final TexturePresetPool POOL = new TexturePresetPool(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD);

    private static final TexturePreset GOBLIN_PRESET = TexturePreset.BLANK
            .withMaterials(CharacterMaterialTypes.SKIN,
                CharacterMaterialsRegistryME.Skin.PALE_WHITE,
                CharacterMaterialsRegistryME.Skin.LIGHT_GREY)
            .withPatterns(NpcRenderedPart.EAR,
                CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY)
            .withMaterials(CharacterMaterialTypes.EYE, CharacterMaterialsRegistryME.Eye.ICE)
            .withEmissiveEyes()
            .withMaterials(CharacterMaterialTypes.HAIR,
                CharacterMaterialsRegistryME.Hair.GREASY_COPPER,
                CharacterMaterialsRegistryME.Hair.GRAY_BEADS,
                CharacterMaterialsRegistryME.Hair.GRAY_COPPER)
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.SLIM)
            .withPatterns(NpcRenderedPart.HAIR, WeightedPool.of(
                new Weighted<>(TexturePreset.EMPTY, 3),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED, 1),
                new Weighted<>(CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS, 1)
            ));

    private static final TexturePreset HOBGOBLIN_PRESET = GOBLIN_PRESET
            .withPatterns(NpcRenderedPart.BODY, CharacterPatternsRegistryME.Skins.Body.MUSCULAR, CharacterPatternsRegistryME.Skins.Body.FAT);

    public static final RegistryKey<TexturePresetDataPool> GOBLIN = POOL.define("goblin", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, OrcFaces.small(GOBLIN_PRESET)
    )));

    public static final RegistryKey<TexturePresetDataPool> HOBGOBLIN = POOL.define("hobgoblin", new TexturePresetDataPool(Map.of(
        EntityCategories.MALE, OrcFaces.uruk(HOBGOBLIN_PRESET)
    )));
}
