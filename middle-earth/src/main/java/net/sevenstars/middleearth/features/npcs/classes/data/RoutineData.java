package net.sevenstars.middleearth.features.npcs.classes.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

// When an npc is out
public record RoutineData(Period period, boolean timid, boolean confined) {
    public static final Codec<RoutineData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Period.CODEC.fieldOf("period").forGetter(routineData -> routineData.period()),
            Codec.BOOL.optionalFieldOf("timid", false).forGetter(routineData -> routineData.timid()),
            Codec.BOOL.optionalFieldOf("confined", false).forGetter(routineData -> routineData.confined())
    ).apply(instance, (period, timid, confined) -> new RoutineData(period, timid, confined)));

    public enum Period implements StringIdentifiable {
        DAY,
        SHIFTS,
        ALWAYS;

        public static final Codec<Period> CODEC = StringIdentifiable.<Period>createCodec(Period::values);

        @Override
        public String asString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
