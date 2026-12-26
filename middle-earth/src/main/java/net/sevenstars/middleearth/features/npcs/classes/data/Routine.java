package net.sevenstars.middleearth.features.npcs.classes.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

// When an npc is out
public enum Routine implements StringIdentifiable {
    // Leaders and hunters. Doesn't run from a fight
    DAY,
    // Gatherers, herders and trades. Runs home from a fight and leaves it to the guards
    TIMID_DAY,
    // Guards, patrols, scouts and the orcs who work shifts
    SHIFTS,
    OUTLAW;

    public static final Codec<Routine> CODEC = StringIdentifiable.<Routine>createCodec(Routine::values);

    public boolean timid() {
        return this == TIMID_DAY;
    }

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
