package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record Place(Map<String, WeightedPool<RegistryKey<NpcClass>>> nests) {
    public static final Codec<Place> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, WeightedPool.createNonEmptyCodec(NpcClass.KEY_CODEC)).fieldOf("nests").forGetter(Place::nests)
    ).apply(instance, Place::new));

    // Whether any of its nests can roll the class
    public boolean rolls(RegistryKey<NpcClass> npcClass) {
        return nests.values().stream().anyMatch(nest -> nest.getEntries().stream().anyMatch(entry -> entry.value().equals(npcClass)));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final Map<String, WeightedPool<RegistryKey<NpcClass>>> nests = new LinkedHashMap<>();

        public Builder nest(String name, WeightedPool.Builder<RegistryKey<NpcClass>> people) {
            if(nests.put(name, people.build()) != null)
                throw new IllegalStateException("Nest " + name + " is defined twice");
            return this;
        }

        Place build() {
            return new Place(Collections.unmodifiableMap(nests));
        }
    }
}
