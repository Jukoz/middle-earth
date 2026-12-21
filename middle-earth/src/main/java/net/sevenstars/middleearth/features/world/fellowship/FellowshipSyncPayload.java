package net.sevenstars.middleearth.features.world.fellowship;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Your fellowship as your client sees it: the leader, then each member with health, world and rough position (for the
 * panel, screen and map dots). An empty member list means you are in no fellowship. Only ever sent to members.
 */
public record FellowshipSyncPayload(UUID leader, boolean chatOn, List<Entry> members) implements CustomPayload {
    public static final Id<FellowshipSyncPayload> ID = new Id<>(MiddleEarth.id("fellowship_sync"));
    public static final PacketCodec<PacketByteBuf, FellowshipSyncPayload> CODEC = PacketCodec.of(FellowshipSyncPayload::write, FellowshipSyncPayload::read);
    private static final UUID NOBODY = new UUID(0, 0);

    /** secondsLeft: how long an offline member keeps their place, 0 when online. */
    public record Entry(UUID id, String name, boolean online, int secondsLeft, float health, float maxHealth,
                        Identifier world, int x, int z) {}

    public static FellowshipSyncPayload none() {
        return new FellowshipSyncPayload(NOBODY, false, List.of());
    }

    private void write(PacketByteBuf buf) {
        buf.writeUuid(leader);
        buf.writeBoolean(chatOn);
        buf.writeVarInt(members.size());
        for (Entry entry : members) {
            buf.writeUuid(entry.id);
            buf.writeString(entry.name, 32);
            buf.writeBoolean(entry.online);
            buf.writeVarInt(entry.secondsLeft);
            buf.writeFloat(entry.health);
            buf.writeFloat(entry.maxHealth);
            buf.writeIdentifier(entry.world);
            buf.writeVarInt(entry.x);
            buf.writeVarInt(entry.z);
        }
    }

    private static FellowshipSyncPayload read(PacketByteBuf buf) {
        UUID leader = buf.readUuid();
        boolean chatOn = buf.readBoolean();
        int count = buf.readVarInt();
        if (count < 0 || count > FellowshipBook.MAX_MEMBERS)
            throw new io.netty.handler.codec.DecoderException("Fellowship of " + count);
        List<Entry> members = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            members.add(new Entry(buf.readUuid(), buf.readString(32), buf.readBoolean(), buf.readVarInt(),
                    buf.readFloat(), buf.readFloat(), buf.readIdentifier(), buf.readVarInt(), buf.readVarInt()));
        return new FellowshipSyncPayload(leader, chatOn, members);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
