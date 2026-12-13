package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;

public record Nest(int respawnDelay, WeightedPool<RegistryKey<NpcClass>> entries) {
    // Three days, in ticks
    public static final int RESPAWN_TICKS = 24000 * 3;

    public static final Codec<Nest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("respawn_tick_delay").forGetter(Nest::respawnDelay),
            WeightedPool.createNonEmptyCodec(NpcClass.KEY_CODEC).fieldOf("entries").forGetter(Nest::entries)
    ).apply(instance, Nest::new));

    public static Builder people() {
        return new Builder();
    }

    public static class Builder {
        private final WeightedPool.Builder<RegistryKey<NpcClass>> entries = WeightedPool.builder();

        public Builder add(RegistryKey<NpcClass> entry, int weight) {
            entries.add(entry, weight);
            return this;
        }

        Nest build() {
            return new Nest(RESPAWN_TICKS, entries.build());
        }
    }
}
