package net.sevenstars.middleearth.features.world.fellowship.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipSyncPayload;

import java.util.List;
import java.util.UUID;

/** The client's copy of its fellowship, as last synced by the server. */
@Environment(EnvType.CLIENT)
public final class ClientFellowship {
    public static final Text ICON = Text.literal("✦").formatted(Formatting.GOLD);
    private static FellowshipSyncPayload state = FellowshipSyncPayload.none();

    private ClientFellowship() {}

    public static void set(FellowshipSyncPayload payload) {
        state = payload;
    }

    public static void clear() {
        state = FellowshipSyncPayload.none();
    }

    public static boolean active() {
        return !state.members().isEmpty();
    }

    public static UUID leader() {
        return state.leader();
    }

    public static boolean chatOn() {
        return state.chatOn();
    }

    public static List<FellowshipSyncPayload.Entry> members() {
        return state.members();
    }

    public static boolean amLeader() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && active() && client.player.getUuid().equals(state.leader());
    }

    /** Another member, not you. */
    public static boolean isFellow(UUID id) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.getUuid().equals(id))
            return false;
        for (FellowshipSyncPayload.Entry entry : state.members())
            if (entry.id().equals(id))
                return true;
        return false;
    }

    public static boolean isFellowEntity(int entityId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!active() || client.world == null)
            return false;
        Entity entity = client.world.getEntityById(entityId);
        return entity != null && isFellow(entity.getUuid());
    }
}
