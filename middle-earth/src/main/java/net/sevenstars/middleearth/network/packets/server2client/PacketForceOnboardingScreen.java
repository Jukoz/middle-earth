package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.gui.onboarding.onboarding_faction.OnboardingFactionScreenController;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePoolElement;

import java.util.List;

public class PacketForceOnboardingScreen implements CustomPayload {
    public static final Id<PacketForceOnboardingScreen> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_force_onboarding_screen"));
    public static final PacketCodec<RegistryByteBuf, PacketForceOnboardingScreen> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, p -> p.delayOnTeleportationConfirm,
            AttributePoolElement.LIST_PACKET_CODEC, p -> p.attributes,
            PacketCodecs.BOOLEAN, p -> p.mandatory,
            PacketForceOnboardingScreen::new
    );
    private final float delayOnTeleportationConfirm;
    private final List<AttributePoolElement> attributes;
    private final boolean mandatory;

    public PacketForceOnboardingScreen(float delayOnTeleportationConfirm, List<AttributePoolElement> attributes, boolean mandatory) {
        this.delayOnTeleportationConfirm = delayOnTeleportationConfirm;
        this.attributes = attributes;
        this.mandatory = mandatory;
    }

    public PacketForceOnboardingScreen(float delayOnTeleportationConfirm, PlayerEntity player) {
        this(delayOnTeleportationConfirm, player, false);
    }

    public PacketForceOnboardingScreen(float delayOnTeleportationConfirm, PlayerEntity player, boolean mandatory) {
        this(delayOnTeleportationConfirm, AttributePoolElement.listFromPlayer(player), mandatory);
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
        if(mandatory)
            controller.openMandatory();
        else
            controller.open();
    }
}
