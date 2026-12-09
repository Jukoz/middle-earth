package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.api.network.packets.ServerToClientPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.wheel.CrosshairHudClient;
import net.sevenstars.middleearth.wheel.HudView;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.jetbrains.annotations.Nullable;

/** A target's crosshair hud for the client to show; null clears it. */
public class PacketCrosshairHud extends ServerToClientPacket<PacketCrosshairHud> {
    public static final Id<PacketCrosshairHud> ID = new Id<>(MiddleEarth.id("crosshair_hud"));
    public static final PacketCodec<RegistryByteBuf, PacketCrosshairHud> CODEC = PacketCodec.of(
        (packet, buf) -> {
            WheelTarget.PACKET_CODEC.encode(buf, packet.target);
            buf.writeBoolean(packet.view != null);
            if (packet.view != null) {
                HudView.PACKET_CODEC.encode(buf, packet.view);
            }
        },
        buf -> new PacketCrosshairHud(WheelTarget.PACKET_CODEC.decode(buf), buf.readBoolean() ? HudView.PACKET_CODEC.decode(buf) : null));
    private final WheelTarget target;
    private final @Nullable HudView view;

    public PacketCrosshairHud(WheelTarget target, @Nullable HudView view) {
        this.target = target;
        this.view = view;
    }

    @Override
    public Id<PacketCrosshairHud> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketCrosshairHud> streamCodec() {
        return CODEC;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void process(ClientPacketContext context) {
        CrosshairHudClient.receive(target, view);
    }
}
