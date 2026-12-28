package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.gui.onboarding.OnboardingSelectionScreen;
import net.sevenstars.middleearth.gui.onboarding.onboarding_faction.OnboardingFactionScreenController;
import net.sevenstars.middleearth.gui.return_confirmation.ReturnConfirmationScreen;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePoolElement;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;

public class PacketOnboardingResult implements CustomPayload {
    public static final Id<PacketOnboardingResult> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_onboarding_result"));
    public static final PacketCodec<RegistryByteBuf, PacketOnboardingResult> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, p -> p.havePlayerData,
            PacketCodecs.BOOLEAN, p -> p.canChangeFaction,
            PacketCodecs.BOOLEAN, p -> p.canReturnToOverworld,
            PacketCodecs.FLOAT, p -> p.delayOnTeleportationConfirm,
            AttributePoolElement.LIST_PACKET_CODEC, p -> p.attributes,
            PacketOnboardingResult::new
    );

    private final boolean havePlayerData;
    private final boolean canChangeFaction;
    private final boolean canReturnToOverworld;
    private final float delayOnTeleportationConfirm;
    private final List<AttributePoolElement> attributes;

    public PacketOnboardingResult(boolean havePlayerData, boolean canChangeFaction, boolean canReturnToOverworld, float delayOnTeleportationConfirm, List<AttributePoolElement> attributes) {
        this.havePlayerData = havePlayerData;
        this.canChangeFaction = canChangeFaction;
        this.canReturnToOverworld = canReturnToOverworld;
        this.delayOnTeleportationConfirm = delayOnTeleportationConfirm;
        this.attributes = attributes;
    }

    @Override
    public Id<PacketOnboardingResult> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        float delay = delayOnTeleportationConfirm;
        if(context.player().isInCreativeMode())
            delay = 0;
        if(DimensionRegistryME.isInMiddleEarth(context.player().getEntityWorld())){
            if(canReturnToOverworld)
                context.client().setScreen(new ReturnConfirmationScreen(delay));
        } else if(DimensionRegistryME.isInOverworld(context.player().getEntityWorld())){
            if(havePlayerData)
                context.client().setScreen(new OnboardingSelectionScreen(delay, canChangeFaction, attributes));
            else
                new OnboardingFactionScreenController(delay, attributes).open();
        }
    }
}
