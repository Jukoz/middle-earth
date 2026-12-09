package net.sevenstars.middleearth.features.generation.worldfeatures.underground.gems;

import net.sevenstars.middleearth.block.special.gems.GemKind;
import net.sevenstars.middleearth.block.special.gems.GemOreBlock;
import net.sevenstars.middleearth.block.special.gems.GemOreStone;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.feature.FeatureConfig;

/** Placement settings for one gem's ore. */
public record GemOreFeatureConfig(GemKind gem, List<Block> targets, int minY, int maxY, int minPerChunk, int maxPerChunk,
                                  Optional<TagKey<Biome>> region) implements FeatureConfig {
    public static final Codec<GemOreFeatureConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        GemKind.CODEC.fieldOf("gem").forGetter(GemOreFeatureConfig::gem),
        Registries.BLOCK.getCodec().listOf().fieldOf("targets").forGetter(GemOreFeatureConfig::targets),
        Codec.INT.fieldOf("min_y").forGetter(GemOreFeatureConfig::minY),
        Codec.INT.fieldOf("max_y").forGetter(GemOreFeatureConfig::maxY),
        Codec.intRange(0, 64).fieldOf("min_per_chunk").forGetter(GemOreFeatureConfig::minPerChunk),
        Codec.intRange(0, 64).fieldOf("max_per_chunk").forGetter(GemOreFeatureConfig::maxPerChunk),
        TagKey.codec(RegistryKeys.BIOME).optionalFieldOf("region").forGetter(GemOreFeatureConfig::region)
    ).apply(instance, GemOreFeatureConfig::new));
}
