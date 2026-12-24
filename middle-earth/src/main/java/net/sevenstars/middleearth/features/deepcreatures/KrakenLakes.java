package net.sevenstars.middleearth.features.deepcreatures;

import com.mojang.serialization.Codec;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.HashMap;
import java.util.Map;

// The game time each deep lake last had its kraken placed, so a slain or lost one is not put back at once
public class KrakenLakes extends PersistentState {
    private static final Codec<KrakenLakes> CODEC = Codec.unboundedMap(Codec.STRING, Codec.LONG).xmap(KrakenLakes::new, k -> k.placed);
    private static final PersistentStateType<KrakenLakes> TYPE = new PersistentStateType<>("middle_earth_kraken_lakes", KrakenLakes::new, CODEC, null);

    private final Map<String, Long> placed = new HashMap<>();

    public KrakenLakes() {}

    private KrakenLakes(Map<String, Long> placed) {
        this.placed.putAll(placed);
    }

    private static KrakenLakes of(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE);
    }

    private static String key(int x, int z) {
        return x + "," + z;
    }

    // never placed here, or placed longer ago than the respawn wait; a wait of 0 or less means never again
    public static boolean due(ServerWorld world, int x, int z, long waitTicks) {
        Long at = of(world).placed.get(key(x, z));
        if (at == null) return true;
        return waitTicks > 0 && world.getTime() - at >= waitTicks;
    }

    public static void mark(ServerWorld world, int x, int z) {
        KrakenLakes state = of(world);
        state.placed.put(key(x, z), world.getTime());
        state.markDirty();
    }
}
