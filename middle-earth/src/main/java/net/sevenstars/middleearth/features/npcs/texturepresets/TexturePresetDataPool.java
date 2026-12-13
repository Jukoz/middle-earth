package net.sevenstars.middleearth.features.npcs.texturepresets;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.EnumMap;
import java.util.Map;

// Presets by category, shared ones already merged into male and female
public record TexturePresetDataPool(Map<EntityCategories, WeightedPool<TexturePreset>> presets) {
    public static final Codec<TexturePresetDataPool> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(EntityCategories.CODEC, WeightedPool.createNonEmptyCodec(TexturePreset.CODEC)).fieldOf("categories").forGetter(TexturePresetDataPool::presets)
    ).apply(instance, TexturePresetDataPool::new));

    public static TexturePresetDataPool build(TexturePreset shared, Map<EntityCategories, WeightedPool<TexturePreset>> categories) {
        Map<EntityCategories, WeightedPool<TexturePreset>> presets = new EnumMap<>(EntityCategories.class);
        categories.forEach((category, pool) -> presets.put(category, pool.transform(preset -> preset.filledFrom(shared))));
        return new TexturePresetDataPool(presets);
    }

    // Even odds when both, the one present otherwise
    public EntityCategories randomCategory(Random random) {
        boolean male = presets.containsKey(EntityCategories.MALE);
        return male && (!presets.containsKey(EntityCategories.FEMALE) || random.nextBoolean()) ? EntityCategories.MALE : EntityCategories.FEMALE;
    }

    public TexturePreset roll(EntityCategories category, Random random) {
        return presets.get(category).get(random);
    }
}
