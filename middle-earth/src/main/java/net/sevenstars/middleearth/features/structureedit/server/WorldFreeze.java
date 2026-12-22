package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.server.MinecraftServer;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class WorldFreeze {
    private static final Set<UUID> SINGLES = new HashSet<>();
    private static boolean froze;

    public static void beginSingle(MinecraftServer server, UUID builder) {
        SINGLES.add(builder);
        pause(server);
    }

    public static boolean endSingle(MinecraftServer server, UUID builder) {
        boolean ended = SINGLES.remove(builder);
        pause(server);
        return ended;
    }

    // The world is frozen while pieces are edited, so nothing grows, flows or burns. Someone else's freeze is left alone
    // A frozen game isn't saved, so loaded structures are frozen again on server start
    static void pause(MinecraftServer server) {
        boolean editing = !SINGLES.isEmpty() || SessionStore.of(server).any();
        if(editing && !server.getTickManager().isFrozen()) {
            server.getTickManager().setFrozen(true);
            // Read once a tick. Without this the rest of the current one still runs, and plates roll their food in it
            server.getTickManager().step();
            froze = true;
            BuilderSync.setPaused(server, true);
            StructureEditing.log("the world stands still while pieces are edited");
        } else if(!editing && froze) {
            server.getTickManager().setFrozen(false);
            froze = false;
            BuilderSync.setPaused(server, false);
            StructureEditing.log("the world runs again");
        }
    }

    static void clear() {
        SINGLES.clear();
        froze = false;
    }
}
