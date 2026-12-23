package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class EditClosing {
    public enum Pause {
        // Nothing that held it was closed
        UNTOUCHED,
        RUNS_AGAIN,
        // Something else is still open
        HELD,
        // Frozen before the edit, by /tick freeze
        FROZEN_BEFORE
    }

    // Session is the id of the pieces taken out, single whether a `new` build was let go. Its blocks stay.
    // Absent and absentSingles went from builders who are not online, kept stayed as it has changes
    public record Closed(@Nullable Identifier session, boolean single, int tests, List<Identifier> absent, List<Identifier> kept, boolean absentSingles, Pause pause) {}

    // What the player has open. With nothing of their own, what absent builders left unchanged
    public static Closed close(ServerPlayerEntity player) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        MinecraftServer server = world.getServer();
        SessionStore store = SessionStore.of(server);
        StructureEditSession session = store.get(player.getUuid());
        boolean single = store.endSingle(server, player.getUuid());
        int tests = TestStructures.clearTests(world, player.getUuid());
        close(server, player.getUuid());
        if(session == null && !single && tests == 0)
            return absent(server, false);
        Pause pause = session == null && !single ? Pause.UNTOUCHED : pauseNow(server);
        return new Closed(session == null ? null : session.getId(), single, tests, List.of(), List.of(), false, pause);
    }

    // Only the pieces
    public static void close(MinecraftServer server, UUID builder) {
        SessionStore store = SessionStore.of(server);
        StructureEditSession session = store.get(builder);
        if(session == null)
            return;
        session.takeOut(server);
        store.setSession(server, builder, null);
    }

    // Changed or not
    public static Closed closeAbsent(MinecraftServer server) throws CommandSyntaxException {
        return absent(server, true);
    }

    // Nobody else could close these, and a `new` build only holds the pause
    private static Closed absent(MinecraftServer server, boolean evenChanged) throws CommandSyntaxException {
        SessionStore store = SessionStore.of(server);
        List<Identifier> closed = new ArrayList<>();
        List<Identifier> kept = new ArrayList<>();
        boolean singles = false;
        for(UUID builder : store.absent(server)) {
            singles |= store.endSingle(server, builder);
            StructureEditSession session = store.get(builder);
            if(session == null)
                continue;
            if(!evenChanged && session.hasChanges(server)) {
                kept.add(session.getId());
            } else {
                close(server, builder);
                closed.add(session.getId());
            }
        }
        if(closed.isEmpty() && !singles)
            throw StructureEditing.refuse(Text.literal(evenChanged ? "Builders who are not online left nothing open"
                    : kept.isEmpty() ? "Nothing is open" : "Nothing of yours is open. " + keptBecause(kept)));
        return new Closed(null, false, 0, closed, kept, singles, pauseNow(server));
    }

    public static String keptBecause(List<Identifier> kept) {
        return "%s, left by builders who are not online, have changes that are not saved. /structedit close absent drops them".formatted(kept);
    }

    private static Pause pauseNow(MinecraftServer server) {
        return SessionStore.of(server).isEditing() ? Pause.HELD : server.getTickManager().isFrozen() ? Pause.FROZEN_BEFORE : Pause.RUNS_AGAIN;
    }
}
