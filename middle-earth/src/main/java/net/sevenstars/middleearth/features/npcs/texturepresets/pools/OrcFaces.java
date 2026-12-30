package net.sevenstars.middleearth.features.npcs.texturepresets.pools;

import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePreset;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;

// The heads the orcs and goblins of every faction share, each with the eyes that fit it
public class OrcFaces {
    public static WeightedPool<TexturePreset> small(TexturePreset base) {
        return WeightedPool.of(
            new Weighted<>(base
                .withPatterns(NpcRenderedPart.HEAD,
                    CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE,
                    CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW)
                .withPatterns(NpcRenderedPart.EYE,
                    CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                    CharacterPatternsRegistryME.Eyes.Eye.COMMON), 1),
            new Weighted<>(base
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL), 1),
            new Weighted<>(base
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE), 1)
        );
    }

    public static WeightedPool<TexturePreset> uruk(TexturePreset base) {
        return WeightedPool.of(
            new Weighted<>(base
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB)
                .withPatterns(NpcRenderedPart.EYE, CharacterPatternsRegistryME.Eyes.Eye.SMALL_VERY_HIGH_WIDE), 1),
            new Weighted<>(base
                .withPatterns(NpcRenderedPart.HEAD, CharacterPatternsRegistryME.Skins.Head.URUK_DUMB)
                .withPatterns(NpcRenderedPart.EYE,
                    CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE,
                    CharacterPatternsRegistryME.Eyes.Eye.COMMON_HIGH), 1)
        );
    }
}
