package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.utils.WeightedPoolCodecs;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record Place(Map<Nest, WeightedPool<RegistryKey<NpcClass>>> nests) {
    public static final Codec<Place> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Nest.CODEC, WeightedPoolCodecs.pickable(NpcClass.KEY_CODEC)).fieldOf("nests").forGetter(Place::nests)
    ).apply(instance, Place::new));

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final Map<Nest, WeightedPool<RegistryKey<NpcClass>>> nests = new LinkedHashMap<>();

        public Builder nest(Nest name, WeightedPool.Builder<RegistryKey<NpcClass>> people) {
            if(nests.put(name, people.build()) != null)
                throw new IllegalStateException("Nest " + name + " is defined twice");
            return this;
        }

        Place build() {
            return new Place(Collections.unmodifiableMap(nests));
        }
    }
}
