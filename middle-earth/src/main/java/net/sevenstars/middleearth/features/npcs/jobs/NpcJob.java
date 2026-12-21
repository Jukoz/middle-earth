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
import net.sevenstars.middleearth.features.npcs.classes.data.StationKind;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Comes from the bed, on top of the class. Without a routine the npc keeps its class's.
// The gear is only the slots the job overrides. The stations are what its work is done at, the tool what it holds there and nowhere else
public record NpcJob(Category category, Optional<Routine> routine, Gear gear, List<StationKind> stations, Optional<Item> tool) {
    public static final Codec<NpcJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Category.CODEC.fieldOf("category").forGetter(job -> job.category()),
            Routine.CODEC.optionalFieldOf("routine").forGetter(job -> job.routine()),
            Gear.CODEC.optionalFieldOf("gear", Gear.EMPTY).forGetter(job -> job.gear()),
            StationKind.CODEC.listOf().optionalFieldOf("stations", List.of()).forGetter(job -> job.stations()),
            Registries.ITEM.getCodec().optionalFieldOf("tool").forGetter(job -> job.tool())
    ).apply(instance, (category, routine, gear, stations, tool) -> new NpcJob(category, routine, gear, stations, tool)));

    public static String nameKey(RegistryKey<NpcJob> key) {
        return key.getValue().toTranslationKey(DynamicRegistriesME.NPC_JOB.getValue().getPath());
    }

    // A trade carries no weapon of its class
    private static final Gear UNARMED = Gear.builder().none(EquipmentSlot.MAINHAND).build();

    public NpcJob {
        stations = List.copyOf(stations);
    }

    public static NpcJob trade(Routine routine, StationKind... stations) {
        return new NpcJob(Category.TRADE, Optional.of(routine), UNARMED, List.of(stations), Optional.empty());
    }

    public static NpcJob duty() {
        return new NpcJob(Category.DUTY, Optional.empty(), Gear.EMPTY, List.of(), Optional.empty());
    }

    public static NpcJob duty(Routine routine) {
        return new NpcJob(Category.DUTY, Optional.of(routine), Gear.EMPTY, List.of(), Optional.empty());
    }

    public NpcJob gear(Gear.Builder gear) {
        return new NpcJob(category, routine, gear.build(), stations, tool);
    }

    public NpcJob tool(Item tool) {
        return new NpcJob(category, routine, gear, stations, Optional.of(tool));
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
