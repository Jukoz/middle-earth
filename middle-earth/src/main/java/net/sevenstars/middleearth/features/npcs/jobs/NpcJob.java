package net.sevenstars.middleearth.features.npcs.jobs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.Locale;
import java.util.Optional;

// Comes from the bed, on top of the class. Without a routine the npc keeps its class's.
// The gear is only the slots the job overrides
public record NpcJob(Category category, Optional<Routine> routine, Gear gear, Optional<Work> work) {
    public static final Codec<NpcJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Category.CODEC.fieldOf("category").forGetter(job -> job.category()),
            Routine.CODEC.optionalFieldOf("routine").forGetter(job -> job.routine()),
            Gear.CODEC.optionalFieldOf("gear", Gear.EMPTY).forGetter(job -> job.gear()),
            Work.CODEC.optionalFieldOf("work").forGetter(job -> job.work())
    ).apply(instance, (category, routine, gear, work) -> new NpcJob(category, routine, gear, work)));

    public static String nameKey(RegistryKey<NpcJob> key) {
        return key.getValue().toTranslationKey(DynamicRegistriesME.NPC_JOB.getValue().getPath());
    }

    // Nothing of its class in either hand
    public static final Gear UNARMED = Gear.builder().none(EquipmentSlot.MAINHAND).none(EquipmentSlot.OFFHAND).build();

    // Putting the tool away would take a duty's weapon with it
    public NpcJob {
        if(category == Category.DUTY && work.isPresent())
            throw new IllegalArgumentException("A duty cannot have work, it carries its class's weapon");
    }

    public static NpcJob trade(Routine routine, Work work) {
        return new NpcJob(Category.TRADE, Optional.of(routine), UNARMED, Optional.of(work));
    }

    public static NpcJob duty() {
        return new NpcJob(Category.DUTY, Optional.empty(), Gear.EMPTY, Optional.empty());
    }

    public static NpcJob duty(Routine routine) {
        return new NpcJob(Category.DUTY, Optional.of(routine), Gear.EMPTY, Optional.empty());
    }

    // Done at the bed's links, the tool in hand there and nowhere else
    // A stall is linked by the open cell its animal stands in, and its floor is what is worked
    public record Work(Item tool, boolean stall) {
        public static final Codec<Work> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Registries.ITEM.getCodec().fieldOf("tool").forGetter(work -> work.tool()),
                Codec.BOOL.optionalFieldOf("stall", false).forGetter(work -> work.stall())
        ).apply(instance, (tool, stall) -> new Work(tool, stall)));
    }

    // A trade replaces the class name (Shire Baker), a duty keeps it (Gondor Knight)
    public enum Category implements StringIdentifiable {
        TRADE,
        DUTY;

        public static final Codec<Category> CODEC = StringIdentifiable.<Category>createCodec(Category::values);

        @Override
        public String asString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
