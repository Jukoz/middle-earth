package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.Optional;

// No job means the class's own routine. A class replaces the nest's pool
public record BedTag(RegistryKey<Place> place, Nest nest, Optional<RegistryKey<NpcJob>> job, Optional<RegistryKey<NpcClass>> npcClass) {
    public static final Codec<BedTag> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(DynamicRegistriesME.PLACE).fieldOf("place").forGetter(BedTag::place),
            Nest.CODEC.fieldOf("nest").forGetter(BedTag::nest),
            RegistryKey.createCodec(DynamicRegistriesME.NPC_JOB).optionalFieldOf("job").forGetter(BedTag::job),
            RegistryKey.createCodec(DynamicRegistriesME.NPC_CLASS).optionalFieldOf("class").forGetter(BedTag::npcClass)
    ).apply(instance, BedTag::new));
}
