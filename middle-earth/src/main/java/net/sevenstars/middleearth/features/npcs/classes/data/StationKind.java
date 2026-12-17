package net.sevenstars.middleearth.features.npcs.classes.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

import java.util.List;
import java.util.Locale;

public enum StationKind implements StringIdentifiable {
    // Block names each kind is usually made of, as the template fill linked them
    FORGE("forge", "anvil"),
    OVEN("smoker", "oven", "furnace"),
    HEARTH("campfire", "cauldron", "fat_pot", "hearth", "fireplace"),
    LOOM("loom"),
    WOOD_PILE("wood_pile", "log"),
    HIVE("hive", "bee_nest"),
    LECTERN("lectern"),
    HAY("hay"),
    GRINDSTONE("grindstone"),
    TARGET("target"),
    // Worked where it lies, not at a bench
    FIELD("farmland"),
    // The open cell an animal stands in. Its floor is what is worked
    STALL;

    public static final Codec<StationKind> CODEC = StringIdentifiable.<StationKind>createCodec(StationKind::values);

    private final List<String> names;

    StationKind(String... names) {
        this.names = List.of(names);
    }

    // Only for a warning: any block can be a link. A stall has no names, so anything looks like one
    public boolean looksLike(String block) {
        return names.isEmpty() || names.stream().anyMatch(block::contains);
    }

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
