package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record Place(Map<String, Nest> nests) {
    public static final Codec<Place> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Nest.CODEC).fieldOf("nests").forGetter(Place::nests)
    ).apply(instance, Place::new));

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final Map<String, Nest> nests = new LinkedHashMap<>();

        public Builder nest(String word, Nest.Builder nest) {
            if(nests.put(word, nest.build()) != null)
                throw new IllegalStateException("Nest " + word + " is defined twice");
            return this;
        }

        Place build() {
            return new Place(Collections.unmodifiableMap(nests));
        }
    }
}
