package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import org.jetbrains.annotations.Nullable;

import java.util.List;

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

    // Session is the id of the pieces taken out, single whether a `new` build was let go
    public record Closed(@Nullable Identifier session, boolean single, int tests, StructureEditSession.Absent absent, Pause pause) {}

    // What the player has open. With nothing of their own, what absent builders left unchanged
    public static Closed close(ServerPlayerEntity player) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        SessionStore store = SessionStore.of(world.getServer());
        StructureEditSession session = store.get(player.getUuid());
        boolean single = store.endSingle(world.getServer(), player.getUuid());
        int tests = TestStructures.clearTests(world, player.getUuid());
        StructureEditSession.close(world, player.getUuid());
        if(session == null && !single && tests == 0)
            return absent(world.getServer(), false);
        Pause pause = session == null && !single ? Pause.UNTOUCHED : pauseNow(world.getServer());
        return new Closed(session == null ? null : session.getId(), single, tests, new StructureEditSession.Absent(List.of(), List.of(), false), pause);
    }

    // Changed or not
    public static Closed closeAbsent(MinecraftServer server) throws CommandSyntaxException {
        return absent(server, true);
    }

    private static Closed absent(MinecraftServer server, boolean evenChanged) throws CommandSyntaxException {
        StructureEditSession.Absent absent = StructureEditSession.closeAbsent(server, evenChanged);
        if(absent.closed().isEmpty() && !absent.singles())
            throw StructureEditing.refuse(Text.literal(evenChanged ? "Builders who are not online left nothing open"
                    : absent.kept().isEmpty() ? "Nothing is open" : "Nothing of yours is open. " + keptBecause(absent.kept())));
        return new Closed(null, false, 0, absent, pauseNow(server));
    }

    public static String keptBecause(List<Identifier> kept) {
        return "%s, left by builders who are not online, have changes that are not saved. /structedit close absent drops them".formatted(kept);
    }

    private static Pause pauseNow(MinecraftServer server) {
        return SessionStore.of(server).isEditing() ? Pause.HELD : server.getTickManager().isFrozen() ? Pause.FROZEN_BEFORE : Pause.RUNS_AGAIN;
    }
}
