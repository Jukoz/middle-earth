package net.sevenstars.middleearth.features.smithing.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.RegistryKeys;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.gui.shapinganvil.ShapingAnvilScreenHandler;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.api.network.packets.ServerToClientPacket;

import java.util.List;

public class ShapingAnvilRecipePacket extends ServerToClientPacket<ShapingAnvilRecipePacket> {
    public static final Id<ShapingAnvilRecipePacket> ID = new Id<>(MiddleEarth.id("shaping_anvil_recipe_packet"));

    public static final PacketCodec<RegistryByteBuf, ShapingAnvilRecipePacket> CODEC = PacketCodec.tuple(
            PacketCodecs.registryValue(RegistryKeys.ITEM), p -> p.input,
            ItemStack.PACKET_CODEC.collect(PacketCodecs.toList()), p -> p.outputs,
            ShapingAnvilRecipePacket::new
    );

    private final Item input;
    private final List<ItemStack> outputs;

    public ShapingAnvilRecipePacket(Item input, List<ItemStack> outputs) {
        this.input = input;
        this.outputs = outputs;
    }

    @Override
    public Id<ShapingAnvilRecipePacket> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, ShapingAnvilRecipePacket> streamCodec() {
        return CODEC;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void process(ClientPacketContext context) {
        if (context.player().currentScreenHandler instanceof ShapingAnvilScreenHandler screenHandler) {
            screenHandler.setOutputs(this.input, this.outputs);
        }
    }
}
