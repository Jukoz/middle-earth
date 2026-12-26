package net.sevenstars.middleearth.features.npcs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.entry.RegistryFixedCodec;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.Optional;

// A spawner names a class and a job only, and the rest is rolled as it is read. One from an old save can lack a name
public record NpcIdentity(RegistryEntry<NpcClass> npcClass, Optional<RegistryEntry<NpcJob>> job, Optional<String> name, NpcTextureData textures) {
    public static final Codec<NpcIdentity> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryFixedCodec.of(DynamicRegistriesME.NPC_CLASS).fieldOf("class").forGetter(NpcIdentity::npcClass),
            RegistryFixedCodec.of(DynamicRegistriesME.NPC_JOB).optionalFieldOf("job").forGetter(NpcIdentity::job),
            Codec.STRING.optionalFieldOf("name").forGetter(NpcIdentity::name),
            NpcTextureData.CODEC.optionalFieldOf("textures", NpcTextureData.NONE).forGetter(NpcIdentity::textures)
    ).apply(instance, NpcIdentity::new));

    public static final PacketCodec<RegistryByteBuf, NpcIdentity> PACKET_CODEC = PacketCodecs.registryCodec(CODEC);

    // With what it is
    public static final String NAMED_KEY = MiddleEarth.id("named").toTranslationKey("npc");

    // The job's if it has one, else the class's
    public Routine routine() {
        return routine(npcClass.value(), job.map(RegistryEntry::value));
    }

    public static Routine routine(NpcClass npcClass, Optional<NpcJob> job) {
        return job.flatMap(NpcJob::routine).orElse(npcClass.routine());
    }

    // A fighter with no job
    public static boolean isGuard(NpcClass npcClass, Optional<NpcJob> job) {
        return job.isEmpty() && !routine(npcClass, job).timid();
    }
}
