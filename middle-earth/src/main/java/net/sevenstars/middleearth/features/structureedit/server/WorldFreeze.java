package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.server.MinecraftServer;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;

import java.util.UUID;

public class WorldFreeze {
    private static boolean froze;

    public static void beginSingle(MinecraftServer server, UUID builder) {
        SessionStore.of(server).addSingle(builder);
        pause(server);
    }

    public static boolean endSingle(MinecraftServer server, UUID builder) {
        boolean ended = SessionStore.of(server).removeSingle(builder);
        pause(server);
        return ended;
    }

    // Left open by players who are not online
    public static boolean endAbsentSingles(MinecraftServer server) {
        boolean ended = SessionStore.of(server).removeAbsentSingles(server);
        pause(server);
        return ended;
    }

    // The world is frozen while pieces are edited, so nothing grows, flows or burns. Someone else's freeze is left alone
    // A frozen game isn't saved, so loaded structures are frozen again on server start
    static void pause(MinecraftServer server) {
        boolean editing = SessionStore.of(server).any();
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
        froze = false;
    }
}
