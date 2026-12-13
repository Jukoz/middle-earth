package net.sevenstars.middleearth.features.npcs.texturepresets;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.WeightedPool;

public record ClothingPreset(WeightedPool<Identifier> bases, WeightedPool<Identifier> overs, WeightedPool<Identifier> extras) {
    static final Codec<WeightedPool<Identifier>> POOL_CODEC = WeightedPool.createCodec(Identifier.CODEC);

    public static final Codec<ClothingPreset> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            POOL_CODEC.fieldOf("bases").forGetter(ClothingPreset::bases),
            POOL_CODEC.fieldOf("overs").forGetter(ClothingPreset::overs),
            POOL_CODEC.fieldOf("extras").forGetter(ClothingPreset::extras)
    ).apply(instance, ClothingPreset::new));
}
