package net.sevenstars.middleearth.features.npcs.texturepresets;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.utils.WeightedPoolCodecs;

import java.util.Map;

// Presets by category
public record TexturePresetDataPool(Map<EntityCategories, WeightedPool<TexturePreset>> presets) {
    public static final Codec<TexturePresetDataPool> CODEC = RecordCodecBuilder.<TexturePresetDataPool>create(instance -> instance.group(
            Codec.unboundedMap(EntityCategories.CODEC, WeightedPoolCodecs.pickable(TexturePreset.CODEC)).fieldOf("categories").forGetter(TexturePresetDataPool::presets)
    ).apply(instance, TexturePresetDataPool::new)).validate(pool ->
            pool.presets().isEmpty() || pool.presets().containsKey(EntityCategories.SHARED) ? DataResult.error(() -> "texture presets need male, female or both, and no shared") : DataResult.success(pool));

    // Even odds when both, the one present otherwise
    public EntityCategories randomCategory(Random random) {
        boolean male = presets.containsKey(EntityCategories.MALE);
        return male && (!presets.containsKey(EntityCategories.FEMALE) || random.nextBoolean()) ? EntityCategories.MALE : EntityCategories.FEMALE;
    }

    public TexturePreset roll(EntityCategories category, Random random) {
        return presets.get(category).get(random);
    }
}
