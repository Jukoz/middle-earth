package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.gui.onboarding.onboarding_faction.OnboardingFactionScreenController;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePoolElement;

import java.util.List;

public class PacketForceOnboardingScreen implements CustomPayload {
    public static final Id<PacketForceOnboardingScreen> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_force_onboarding_screen"));
    public static final PacketCodec<RegistryByteBuf, PacketForceOnboardingScreen> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, p -> p.delayOnTeleportationConfirm,
            AttributePoolElement.LIST_PACKET_CODEC, p -> p.attributes,
            PacketForceOnboardingScreen::new
    );
    private final float delayOnTeleportationConfirm;
    private final List<AttributePoolElement> attributes;

    public PacketForceOnboardingScreen(float delayOnTeleportationConfirm, List<AttributePoolElement> attributes) {
        this.delayOnTeleportationConfirm = delayOnTeleportationConfirm;
        this.attributes = attributes;
    }

    public static void send(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, new PacketForceOnboardingScreen(ServerConfigME.DELAY_ON_TELEPORT_CONFIRMATION,
                AttributePoolElement.listFromPlayer(player)));
    }

    @Override
    public Id<PacketForceOnboardingScreen> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        float delay = delayOnTeleportationConfirm;
        if(context.player().isInCreativeMode())
            delay = 0;

        var controller = new OnboardingFactionScreenController(delay, attributes);
        // In limbo it opens once the loading screen has closed
        if(controller.isMandatory())
            controller.keepOpen();
        else
            controller.open();
    }
}
