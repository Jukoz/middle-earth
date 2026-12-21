package net.sevenstars.middleearth.features.npcs.classes.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

public enum StationKind implements StringIdentifiable {
    FORGE,
    OVEN,
    HEARTH,
    WOOD_PILE,
    HIVE,
    GRINDSTONE,
    // A rock face or an ore, never dug away
    ROCK,
    // Worked where it lies, not at a bench
    FIELD,
    // The open cell an animal stands in. Its floor is what is worked
    STALL;

    public static final Codec<StationKind> CODEC = StringIdentifiable.<StationKind>createCodec(StationKind::values);

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
