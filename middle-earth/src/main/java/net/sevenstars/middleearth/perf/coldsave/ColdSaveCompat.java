package net.sevenstars.middleearth.perf.coldsave;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Mods that replace how chunks are read from and written to disk. Beside one of them the cold-save hooks are not
 * applied (they would sit on code that no longer runs), nothing is packed, and a world that already has packs is
 * warned about at startup, since its packed chunks can't be read until that mod is removed and the packs expanded.
 */
public final class ColdSaveCompat {
    private static final String[] STORAGE_MODS = {
            "moonrise", "c2me", "c2me-rewrites-chunk-system", "c2me-rewrites-chunkio", "c2me-opts-chunkio",
            "c2me-rewrites-chunk-serializer", "linearformat", "linear-region-format"};

    /** The first installed mod that replaces chunk storage, or null if there is none. */
    public static final String STORAGE_REPLACED_BY = find();

    private ColdSaveCompat() {
    }

    public static boolean active() {
        return STORAGE_REPLACED_BY == null;
    }

    private static String find() {
        for (String id : STORAGE_MODS) if (FabricLoader.getInstance().isModLoaded(id)) return id;
        return null;
    }
}
