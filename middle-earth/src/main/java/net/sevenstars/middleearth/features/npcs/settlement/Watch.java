package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

// The half of the day a shift worker is on duty
public enum Watch implements StringIdentifiable {
    FIRST,
    SECOND;

    public static final Codec<Watch> CODEC = StringIdentifiable.createCodec(Watch::values);

    public Watch other() {
        return this == FIRST ? SECOND : FIRST;
    }

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
