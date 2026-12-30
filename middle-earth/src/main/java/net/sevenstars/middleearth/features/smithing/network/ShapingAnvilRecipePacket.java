package net.sevenstars.middleearth.features.smithing.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.gui.shapinganvil.ShapingAnvilScreen;

import java.util.List;

public record ShapingAnvilRecipePacket(List<ItemStack> outputs) implements CustomPayload {
    public static final Id<ShapingAnvilRecipePacket> ID = new Id<>(MiddleEarth.id("shaping_anvil_recipe_packet"));

    public static final PacketCodec<RegistryByteBuf, ShapingAnvilRecipePacket> CODEC = PacketCodec.tuple(
            ItemStack.PACKET_CODEC.collect(PacketCodecs.toList()), ShapingAnvilRecipePacket::outputs,
            ShapingAnvilRecipePacket::new
    );

    @Override
    public Id<ShapingAnvilRecipePacket> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        if (context.client().currentScreen instanceof ShapingAnvilScreen screen) screen.setOutputs(this.outputs);
    }
}
