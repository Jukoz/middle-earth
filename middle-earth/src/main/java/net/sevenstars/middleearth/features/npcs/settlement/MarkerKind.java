package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

public enum MarkerKind implements StringIdentifiable {
    GUARD_POST,
    ENTRANCE,
    SPAWN_NPC,
    // No npc opens the door, gate or hatch it faces, for cells
    OFF_LIMITS;

    public static final Codec<MarkerKind> CODEC = StringIdentifiable.<MarkerKind>createCodec(MarkerKind::values);

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
