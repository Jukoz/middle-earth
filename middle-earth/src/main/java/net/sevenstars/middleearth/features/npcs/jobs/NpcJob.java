package net.sevenstars.middleearth.features.npcs.jobs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.Optional;

// Comes from the bed, on top of the class. Without a routine the npc keeps its class's.
// The gear is only the slots the job overrides
public record NpcJob(Optional<Routine> routine, Gear gear, Optional<Work> work) {
    public static final Codec<NpcJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Routine.CODEC.optionalFieldOf("routine").forGetter(job -> job.routine()),
            Gear.CODEC.optionalFieldOf("gear", Gear.EMPTY).forGetter(job -> job.gear()),
            Work.CODEC.optionalFieldOf("work").forGetter(job -> job.work())
    ).apply(instance, (routine, gear, work) -> new NpcJob(routine, gear, work)));

    public static String nameKey(RegistryKey<NpcJob> key) {
        return key.getValue().toTranslationKey(DynamicRegistriesME.NPC_JOB.getValue().getPath());
    }

    // Nothing of its class in either hand
    public static final Gear UNARMED = Gear.builder().none(EquipmentSlot.MAINHAND).none(EquipmentSlot.OFFHAND).build();

    public static NpcJob trade(Work work) {
        return new NpcJob(Optional.of(Routine.TIMID_DAY), UNARMED, Optional.of(work));
    }

    public static NpcJob duty() {
        return new NpcJob(Optional.empty(), Gear.EMPTY, Optional.empty());
    }

    // A trade replaces the class name (Shire Baker), a duty keeps it (Gondor Knight)
    public boolean isTrade() {
        return work.isPresent();
    }

    // The tool in hand while it works, and what it is done at. One who tends stalls goes to the animals first
    public record Work(Item tool, TagKey<Block> station, boolean stalls) {
        public static final Codec<Work> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Registries.ITEM.getCodec().fieldOf("tool").forGetter(work -> work.tool()),
                TagKey.codec(RegistryKeys.BLOCK).fieldOf("station").forGetter(work -> work.station()),
                Codec.BOOL.optionalFieldOf("stalls", false).forGetter(work -> work.stalls())
        ).apply(instance, (tool, station, stalls) -> new Work(tool, station, stalls)));
    }
}
