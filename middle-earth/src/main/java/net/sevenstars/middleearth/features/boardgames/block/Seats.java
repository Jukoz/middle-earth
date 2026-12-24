package net.sevenstars.middleearth.features.boardgames.block;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Who holds each seat at a board, with the name shown on the HUD. A seat frees itself when its player logs out or
 * stays more than {@link #AWAY_RANGE} blocks from the board for {@link #AWAY_SECONDS} seconds. Also tracks how long the
 * board has had no seat held at all, which lets anyone reset an abandoned game.
 */
public class Seats {
    public static final double AWAY_RANGE = 16;
    public static final int AWAY_SECONDS = 60;
    /** Seconds with no seat held after which anyone may reset an unfinished game. */
    public static final int ABANDONED_SECONDS = 600;

    private final UUID[] ids;
    private final String[] names;
    private final int[] awaySeconds;
    private int vacantSeconds;

    public Seats(int count) {
        ids = new UUID[count];
        names = new String[count];
        awaySeconds = new int[count];
        clear();
    }

    public int count() {
        return ids.length;
    }

    public @Nullable UUID id(int seat) {
        return ids[seat];
    }

    public String name(int seat) {
        return names[seat];
    }

    public boolean held(int seat) {
        return ids[seat] != null;
    }

    public boolean anyHeld() {
        for (UUID id : ids) if (id != null) return true;
        return false;
    }

    /** The first seat this player holds, or -1. */
    public int seatOf(UUID player) {
        for (int s = 0; s < ids.length; s++) if (player.equals(ids[s])) return s;
        return -1;
    }

    public void take(int seat, ServerPlayerEntity player) {
        ids[seat] = player.getUuid();
        names[seat] = player.getName().getString();
        awaySeconds[seat] = 0;
        vacantSeconds = 0;
    }

    public void free(int seat) {
        ids[seat] = null;
        names[seat] = "";
        awaySeconds[seat] = 0;
    }

    public void clear() {
        for (int s = 0; s < ids.length; s++) free(s);
        vacantSeconds = 0;
    }

    public boolean abandoned() {
        return !anyHeld() && vacantSeconds >= ABANDONED_SECONDS;
    }

    /**
     * Once-a-second upkeep on the server. Returns a bit mask of the seats freed this second, so the caller can tell
     * the game (knucklebones drops a player who leaves).
     */
    public int tickSecond(ServerWorld world, BlockPos centre) {
        int freed = 0;
        for (int s = 0; s < ids.length; s++) {
            if (ids[s] == null) continue;
            ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(ids[s]);
            boolean near = player != null && player.getEntityWorld() == world
                && player.squaredDistanceTo(centre.toCenterPos()) <= AWAY_RANGE * AWAY_RANGE;
            awaySeconds[s] = near ? 0 : awaySeconds[s] + 1;
            if (player == null || awaySeconds[s] >= AWAY_SECONDS) {
                free(s);
                freed |= 1 << s;
            }
        }
        vacantSeconds = anyHeld() ? 0 : Math.min(vacantSeconds + 1, ABANDONED_SECONDS);
        return freed;
    }

    public void write(WriteView view) {
        for (int s = 0; s < ids.length; s++) {
            WriteView seat = view.get("seat" + s);
            seat.putNullable("id", Uuids.INT_STREAM_CODEC, ids[s]);
            seat.putString("name", names[s]);
            seat.putInt("away", awaySeconds[s]);
        }
        view.putInt("vacant", vacantSeconds);
    }

    public void read(ReadView view) {
        for (int s = 0; s < ids.length; s++) {
            ReadView seat = view.getReadView("seat" + s);
            ids[s] = seat.read("id", Uuids.INT_STREAM_CODEC).orElse(null);
            names[s] = seat.getString("name", "");
            awaySeconds[s] = seat.getInt("away", 0);
        }
        vacantSeconds = view.getInt("vacant", 0);
    }
}
