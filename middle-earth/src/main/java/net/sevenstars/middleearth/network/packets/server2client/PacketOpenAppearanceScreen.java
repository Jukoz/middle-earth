package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.api.network.packets.ServerToClientPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.gui.appearance.AppearanceScreen;

/** Opens the customisation screen for a race (a grooming kit or the mirror was used; the server checked the race). */
public class PacketOpenAppearanceScreen extends ServerToClientPacket<PacketOpenAppearanceScreen> {
    public static final Id<PacketOpenAppearanceScreen> ID = new Id<>(MiddleEarth.id("packet_open_appearance_screen"));
    public static final PacketCodec<RegistryByteBuf, PacketOpenAppearanceScreen> CODEC = PacketCodec.tuple(
        PacketCodecs.STRING, p -> p.race,
        PacketOpenAppearanceScreen::new);

    private final String race;

    public PacketOpenAppearanceScreen(String race) {
        this.race = race;
    }

    @Override
    public Id<PacketOpenAppearanceScreen> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketOpenAppearanceScreen> streamCodec() {
        return CODEC;
    }

    /** Client only, and no lambda here (the server strips this method but would keep a lambda's body). */
    @Override
    @Environment(EnvType.CLIENT)
    public void process(ClientPacketContext context) {
        AppearanceScreen.open(race, false);
    }
}
