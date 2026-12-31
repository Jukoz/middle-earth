package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.gui.return_confirmation.ReturnConfirmationScreen;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.middleearth.network.handlers.OnboardingScreenHandler;
import net.sevenstars.api.network.packets.ServerToClientPacket;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePoolElement;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class PacketOnboardingResult extends ServerToClientPacket<PacketOnboardingResult> {
    public static final Id<PacketOnboardingResult> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_onboarding_result"));
    public static final PacketCodec<RegistryByteBuf, PacketOnboardingResult> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, p -> p.havePlayerData,
            PacketCodecs.BOOLEAN, p -> p.canChooseFaction,
            PacketCodecs.BOOLEAN, p -> p.canReturnToOverworld,
            PacketCodecs.FLOAT, p -> p.delayOnTeleportationConfirm,
            PacketCodecs.NBT_COMPOUND, p -> p.attributeList,
            PacketOnboardingResult::new
    );

    private final boolean havePlayerData;
    private final boolean canChooseFaction;
    private final boolean canReturnToOverworld;
    private final float delayOnTeleportationConfirm;
    private final NbtCompound attributeList;

    public PacketOnboardingResult(boolean havePlayerData, boolean canChooseFaction, boolean canReturnToOverworld, float delayOnTeleportationConfirm, NbtCompound attributeList) {
        this.havePlayerData = havePlayerData;
        this.canChooseFaction = canChooseFaction;
        this.canReturnToOverworld = canReturnToOverworld;
        this.delayOnTeleportationConfirm = delayOnTeleportationConfirm;
        this.attributeList = attributeList;
    }

    public static void send(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, new PacketOnboardingResult(
                PlayerDataService.playerPassedOnboarding(player),
                FactionUtil.canChooseFaction(player),
                ServerConfigME.ENABLE_RETURN_TO_OVERWORLD,
                ServerConfigME.DELAY_ON_TELEPORT_CONFIRMATION,
                AttributePoolElement.createAttributeNbtListFromPlayer(player)));
    }

    @Override
    public Id<PacketOnboardingResult> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketOnboardingResult> streamCodec() {
        return CODEC;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void process(ClientPacketContext context) {
        float delay = delayOnTeleportationConfirm;
        if(context.player().isInCreativeMode())
            delay = 0;
        if(DimensionRegistryME.isInMiddleEarth(context.player().getEntityWorld())){
            if(!canReturnToOverworld){
                return;
            }
            MinecraftClient client = MinecraftClient.getInstance();
            client.setScreen(new ReturnConfirmationScreen(delay));
        } else if(DimensionRegistryME.isInOverworld(context.player().getEntityWorld())){
            OnboardingScreenHandler.handle(context, havePlayerData, canChooseFaction, delay, AttributePoolElement.obtainAttributeList(attributeList));
        }
    }
}
