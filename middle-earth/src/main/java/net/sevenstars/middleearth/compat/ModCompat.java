package net.sevenstars.middleearth.compat;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Other mods that take over work we also do. Where one is installed, our version of that work stands down instead of
 * fighting it. Read by the mixin plugin as well, so nothing here may touch client-only classes.
 */
public final class ModCompat {
    public static final boolean SODIUM = loaded("sodium");
    public static final boolean IRIS = loaded("iris");
    public static final boolean ENTITY_CULLING = loaded("entityculling");
    public static final boolean FERRITECORE = loaded("ferritecore");
    /** Distant Horizons or Voxy draw their own far terrain. */
    public static final boolean DISTANT_LOD = loaded("distanthorizons") || loaded("voxy");
    /** Mods that draw or redirect vanilla's terrain section draws: our batched terrain draws stand down beside them. */
    public static final boolean TERRAIN_DRAWS_REPLACED = DISTANT_LOD || loaded("imm_ptl_core") || loaded("vulkanmod");
    /** Moonrise, or the C2ME modules that rewrite chunk tickets, chunk IO, the chunk serializer or lighting. */
    public static final boolean CHUNK_SYSTEM_REPLACED = loaded("moonrise") || loaded("c2me-rewrites-chunk-system")
            || loaded("c2me-rewrites-chunkio") || loaded("c2me-opts-chunkio") || loaded("c2me-notickvd")
            || loaded("c2me-rewrites-chunk-serializer") || loaded("c2me-threading-lighting");

    private ModCompat() {
    }

    private static boolean loaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }
}
