package net.sevenstars.middleearth.features.world.save;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** Opens region-split stores under <world>/data/middle-earth/<name>/ and saves them with the world. */
public final class WorldSaves {
    private static final List<RegionRecordStore<?>> OPEN = new ArrayList<>();

    private WorldSaves() {}

    public static void register() {
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> saveAll(flush));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            saveAll(true);
            OPEN.clear();
        });
    }

    public static Path dir(MinecraftServer server, String name) {
        return server.getSavePath(WorldSavePath.ROOT).resolve("data").resolve("middle-earth").resolve(name);
    }

    public static <T> RegionRecordStore<T> open(MinecraftServer server, String name, Codec<T> codec,
                                                Function<T, UUID> idOf, Function<T, int[]> blockXZ) {
        RegionRecordStore<T> store = new RegionRecordStore<>(dir(server, name), codec,
                server.getRegistryManager().getOps(NbtOps.INSTANCE), idOf, blockXZ);
        OPEN.add(store);
        return store;
    }

    private static void saveAll(boolean wait) {
        for (RegionRecordStore<?> store : OPEN)
            store.save(wait);
    }
}
