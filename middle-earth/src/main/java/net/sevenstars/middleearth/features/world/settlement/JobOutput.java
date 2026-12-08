package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

import java.util.Map;

/** What one resident with this job makes in a day while their settlement is unloaded, and its rough worth in copper. */
public record JobOutput(Map<Identifier, Integer> items, int value) {
    public static final Codec<JobOutput> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Identifier.CODEC, Codec.INT).optionalFieldOf("items", Map.of()).forGetter(JobOutput::items),
            Codec.INT.optionalFieldOf("value", 0).forGetter(JobOutput::value)
    ).apply(instance, JobOutput::new));
}
