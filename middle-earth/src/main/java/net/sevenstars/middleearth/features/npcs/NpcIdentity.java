package net.sevenstars.middleearth.features.npcs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.entry.RegistryFixedCodec;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.RoutineData;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.Optional;

public record NpcIdentity(RegistryEntry<NpcClass> npcClass, EntityCategories category, Optional<RegistryEntry<NpcJob>> job) {
    public static final Codec<NpcIdentity> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryFixedCodec.of(DynamicRegistriesME.NPC_CLASS).fieldOf("class").forGetter(NpcIdentity::npcClass),
            EntityCategories.CODEC.fieldOf("category").forGetter(NpcIdentity::category),
            RegistryFixedCodec.of(DynamicRegistriesME.NPC_JOB).optionalFieldOf("job").forGetter(NpcIdentity::job)
    ).apply(instance, NpcIdentity::new));

    public static final PacketCodec<RegistryByteBuf, NpcIdentity> PACKET_CODEC = PacketCodecs.registryCodec(CODEC);

    // The job's if it has one, else the class's
    public RoutineData routine() {
        return routine(npcClass.value(), job.map(RegistryEntry::value));
    }

    public static RoutineData routine(NpcClass npcClass, Optional<NpcJob> job) {
        return job.flatMap(NpcJob::routine).orElse(npcClass.routine());
    }
}
