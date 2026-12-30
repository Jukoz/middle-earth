package net.sevenstars.middleearth.features.artisan.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreenHandler;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.api.network.packets.ServerToClientPacket;

import java.util.List;

public class ArtisanRecipePacket extends ServerToClientPacket<ArtisanRecipePacket> {
    public static final Id<ArtisanRecipePacket> ID = new Id<>(MiddleEarth.id("artisan_recipe_packet"));

    public static final PacketCodec<RegistryByteBuf, ArtisanRecipePacket> CODEC = PacketCodec.tuple(
            ItemStack.PACKET_CODEC.collect(PacketCodecs.toList()), p -> p.outputs,
            PacketCodecs.INTEGER, p -> p.version,
            ArtisanRecipePacket::new
    );

    private final List<ItemStack> outputs;
    private final int version;

    public ArtisanRecipePacket(List<ItemStack> outputs, int version) {
        this.outputs = outputs;
        this.version = version;
    }

    @Override
    public Id<ArtisanRecipePacket> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, ArtisanRecipePacket> streamCodec() {
        return CODEC;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void process(ClientPacketContext context) {
        if (context.player().currentScreenHandler instanceof ArtisanTableScreenHandler screenHandler) {
            screenHandler.setAvailableOutputs(this.outputs, this.version);
        }
    }
}
