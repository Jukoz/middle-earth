package net.sevenstars.middleearth.features.inscription.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.inscription.InscriptionWord;
import net.sevenstars.middleearth.features.inscription.gui.InscriptionTableScreen;

import java.util.List;
import java.util.Optional;

public record InscriptionEnchantInfoPacket(
        Optional<RegistryEntry<Enchantment>> enchantment,
        int level,
        // Usable words first
        List<InscriptionWord> words,
        int usableCount
) implements CustomPayload {
    public static final Id<InscriptionEnchantInfoPacket> ID = new Id<>(MiddleEarth.id("inscription_enchant_info_packet"));
    public static final PacketCodec<RegistryByteBuf, InscriptionEnchantInfoPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.optional(Enchantment.ENTRY_PACKET_CODEC), InscriptionEnchantInfoPacket::enchantment,
            PacketCodecs.INTEGER, InscriptionEnchantInfoPacket::level,
            InscriptionWord.PACKET_CODEC.collect(PacketCodecs.toList()), InscriptionEnchantInfoPacket::words,
            PacketCodecs.INTEGER, InscriptionEnchantInfoPacket::usableCount,
            InscriptionEnchantInfoPacket::new
    );

    @Override
    public Id<InscriptionEnchantInfoPacket> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        if (context.client().currentScreen instanceof InscriptionTableScreen screen) screen.updateInfo(this.enchantment.orElse(null), this.level, this.words, this.usableCount);
    }
}
