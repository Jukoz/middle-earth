package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.Locale;
import java.util.Optional;

// No job means the class's own routine. A class replaces the nest's pool
// The watch is the shift it keeps, read only by a shift worker
public record BedTag(RegistryKey<Place> place, Nest nest, Optional<RegistryKey<NpcJob>> job, Optional<RegistryKey<NpcClass>> npcClass, Optional<Watch> watch) {
    public static final Codec<BedTag> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(DynamicRegistriesME.PLACE).fieldOf("place").forGetter(BedTag::place),
            Nest.CODEC.fieldOf("nest").forGetter(BedTag::nest),
            RegistryKey.createCodec(DynamicRegistriesME.NPC_JOB).optionalFieldOf("job").forGetter(BedTag::job),
            RegistryKey.createCodec(DynamicRegistriesME.NPC_CLASS).optionalFieldOf("class").forGetter(BedTag::npcClass),
            Watch.CODEC.optionalFieldOf("watch").forGetter(BedTag::watch)
    ).apply(instance, BedTag::new));

    public enum Watch implements StringIdentifiable {
        FIRST,
        SECOND;

        public static final Codec<Watch> CODEC = StringIdentifiable.<Watch>createCodec(Watch::values);

        @Override
        public String asString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
