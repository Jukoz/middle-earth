package net.sevenstars.middleearth.client.clouds;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.common.weather.BiomeFogData;

/**
 * The client's biome fog (see BiomeFogData). The server's table wins; until it arrives, or on a server without it,
 * the mod's own fog files are used, their #tags bound to the joined world's biomes.
 */
@Environment(EnvType.CLIENT)
public final class FogProfiles {
    private static volatile BiomeFogData.Table fromServer;
    private static volatile BiomeFogData.Table fallback;

    private FogProfiles() {
    }

    /** the server's table, or null on leaving it */
    public static void setServer(BiomeFogData.Table table) {
        fromServer = table;
    }

    /** rebuilds the fallback against a world's biome registry, on joining it */
    public static void bindFallback(DynamicRegistryManager registries) {
        fallback = BiomeFogData.resolve(BiomeFogData.readBundled(), registries);
    }

    public static BiomeFogData.Table table() {
        BiomeFogData.Table t = fromServer;
        if (t != null) return t;
        t = fallback;
        if (t == null) fallback = t = BiomeFogData.resolve(BiomeFogData.readBundled(), null);
        return t;
    }

    /** the biome's surface fog, or null for none */
    public static BiomeFogData.Fog surface(RegistryKey<Biome> biome) {
        return table().surface().get(biome.getValue());
    }

    /** the biome's cave fog, or null for none */
    public static BiomeFogData.Underground underground(RegistryKey<Biome> biome) {
        return table().underground().get(biome.getValue());
    }
}
