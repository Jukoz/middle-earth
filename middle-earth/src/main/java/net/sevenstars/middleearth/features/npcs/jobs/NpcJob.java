package net.sevenstars.middleearth.features.npcs.jobs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.RoutineData;
import net.sevenstars.middleearth.features.npcs.classes.data.StationKind;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Comes from the nest or party, on top of the class. Without a routine the npc keeps its class's.
// The gear is only the slots the job overrides. The stations are what its work is done at
public record NpcJob(Category category, Optional<RoutineData> routine, Gear gear, List<StationKind> stations) {
    public static final Codec<NpcJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Category.CODEC.fieldOf("category").forGetter(job -> job.category()),
            RoutineData.CODEC.optionalFieldOf("routine").forGetter(job -> job.routine()),
            Gear.CODEC.optionalFieldOf("gear", Gear.EMPTY).forGetter(job -> job.gear()),
            StationKind.CODEC.listOf().optionalFieldOf("stations", List.of()).forGetter(job -> job.stations())
    ).apply(instance, (category, routine, gear, stations) -> new NpcJob(category, routine, gear, stations)));

    public static String nameKey(RegistryKey<NpcJob> key) {
        return key.getValue().toTranslationKey(DynamicRegistriesME.NPC_JOB.getValue().getPath());
    }

    // A trade's tool goes in the main hand, or nothing if it has none
    private static final Gear NO_TOOL = Gear.builder().none(EquipmentSlot.MAINHAND).build();

    public NpcJob {
        stations = List.copyOf(stations);
    }

    public static NpcJob trade() {
        return new NpcJob(Category.TRADE, Optional.empty(), NO_TOOL, List.of());
    }

    public static NpcJob trade(RoutineData routine, StationKind... stations) {
        return new NpcJob(Category.TRADE, Optional.of(routine), NO_TOOL, List.of(stations));
    }

    public static NpcJob duty() {
        return new NpcJob(Category.DUTY, Optional.empty(), Gear.EMPTY, List.of());
    }

    public static NpcJob duty(RoutineData routine) {
        return new NpcJob(Category.DUTY, Optional.of(routine), Gear.EMPTY, List.of());
    }

    public NpcJob gear(Gear.Builder gear) {
        return new NpcJob(category, routine, gear.build(), stations);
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
