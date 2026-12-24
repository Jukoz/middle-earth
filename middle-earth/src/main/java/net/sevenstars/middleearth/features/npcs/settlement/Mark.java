package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

// What a builder says of a block that is there anyway: a door no npc opens, a floor a guard stands watch on or walks by
public enum Mark implements StringIdentifiable {
    OFF_LIMITS,
    GUARD_POST,
    PATROL;

    public static final Codec<Mark> CODEC = StringIdentifiable.createCodec(Mark::values);

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
