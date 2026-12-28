package net.sevenstars.middleearth.network.packets.client2server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.items.armor.CustomHelmetItem;
import net.sevenstars.middleearth.item.items.armor.HelmetAttachmentItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public class HoodStateTogglePacket implements CustomPayload {
    public static final Id<HoodStateTogglePacket> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "hood_state_toggle_packet"));
    public static final HoodStateTogglePacket INSTANCE = new HoodStateTogglePacket();
    public static final PacketCodec<RegistryByteBuf, HoodStateTogglePacket> CODEC = PacketCodec.unit(INSTANCE);

    private HoodStateTogglePacket() {
    }

    @Override
    public Id<HoodStateTogglePacket> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();

        ItemStack helmet = player.getEquippedStack(EquipmentSlot.HEAD);
        if(helmet != null){
            if(helmet.getItem() instanceof HelmetAttachmentItem || helmet.getItem() instanceof CustomHelmetItem)
                CustomHelmetItem.toggleHoodState(player, helmet);
        }
    }
}
