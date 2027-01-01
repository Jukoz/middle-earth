package net.sevenstars.middleearth.features.inscription;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.entry.RegistryEntry;

public record InscriptionOffer(RegistryEntry<Enchantment> enchantment, int level, int levelCost) {
    public static final PacketCodec<RegistryByteBuf, InscriptionOffer> PACKET_CODEC = PacketCodec.tuple(
            Enchantment.ENTRY_PACKET_CODEC, InscriptionOffer::enchantment,
            PacketCodecs.INTEGER, InscriptionOffer::level,
            PacketCodecs.INTEGER, InscriptionOffer::levelCost,
            InscriptionOffer::new
    );
}
