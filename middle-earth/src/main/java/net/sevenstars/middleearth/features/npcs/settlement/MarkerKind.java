package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum MarkerKind implements StringIdentifiable {
    GUARD_POST("guard_post"),
    ENTRANCE("entrance"),
    SPAWN_NPC("spawn_npc"),
    // Inert: nothing reads it yet. Meant to mark what it faces as off limits to npcs
    OFF_LIMITS("off_limits");

    public static final Codec<MarkerKind> CODEC = StringIdentifiable.<MarkerKind>createCodec(MarkerKind::values);
    private final String name;

    MarkerKind(String name) {
        this.name = name;
    }

    @Override
    public String asString() {
        return name;
    }
}
