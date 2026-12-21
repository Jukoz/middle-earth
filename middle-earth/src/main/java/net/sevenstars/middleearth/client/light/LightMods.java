package net.sevenstars.middleearth.client.light;

import net.fabricmc.loader.api.FabricLoader;

/** Other mods whose presence changes what our lighting work may do. */
public final class LightMods {
    private static final String[] ENGINE_REPLACERS = {"starlight", "scalablelux", "moonrise", "lucis", "phosphor", "lightingfixes"};

    private LightMods() {
    }

    public static boolean noneReplaceEngine() {
        FabricLoader loader = FabricLoader.getInstance();
        for (String id : ENGINE_REPLACERS) if (loader.isModLoaded(id)) return false;
        return true;
    }
}
