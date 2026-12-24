package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

public enum Nest implements StringIdentifiable {
    FOLK,
    WORKER,
    SOLDIER,
    ELITE,
    GUARD,
    LEADER,
    PRISONER,
    BANDIT,
    MERCENARY,
    THUG,
    WARRIOR,
    SHIRRIFF;

    public static final StringIdentifiable.EnumCodec<Nest> CODEC = StringIdentifiable.createCodec(Nest::values);

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
