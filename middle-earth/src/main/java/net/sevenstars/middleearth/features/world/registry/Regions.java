package net.sevenstars.middleearth.features.world.registry;

import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Position-to-region lookup, rebuilt when the server starts. */
public final class Regions {
    private record Entry(Identifier id, Region.Area area) {}

    private static List<Entry> entries = List.of();

    private Regions() {}

    public static void rebuild(MinecraftServer server) {
        Registry<Region> registry = server.getRegistryManager().getOrThrow(WorldRegistries.REGION);
        List<Entry> built = new ArrayList<>();
        for (Map.Entry<RegistryKey<Region>, Region> entry : registry.getEntrySet())
            for (Region.Area area : entry.getValue().areas())
                built.add(new Entry(entry.getKey().getValue(), area));
        entries = List.copyOf(built);
    }

    public static void clear() {
        entries = List.of();
    }

    public static boolean isEmpty() {
        return entries.isEmpty();
    }

    public static @Nullable Identifier at(int x, int z) {
        for (Entry entry : entries)
            if (entry.area.contains(x, z))
                return entry.id;
        return null;
    }
}
