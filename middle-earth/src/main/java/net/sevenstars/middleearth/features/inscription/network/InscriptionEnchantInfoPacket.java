package net.sevenstars.middleearth.features.inscription.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.inscription.InscriptionWord;
import net.sevenstars.middleearth.features.inscription.gui.InscriptionTableScreen;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.api.network.packets.ServerToClientPacket;

import java.util.List;
import java.util.Optional;

public class InscriptionEnchantInfoPacket extends ServerToClientPacket<InscriptionEnchantInfoPacket> {
    public static final Id<InscriptionEnchantInfoPacket> ID = new Id<>(MiddleEarth.id("inscription_enchant_info_packet"));
    public static final PacketCodec<RegistryByteBuf, InscriptionEnchantInfoPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.optional(Enchantment.ENTRY_PACKET_CODEC), p -> p.enchantment,
            PacketCodecs.INTEGER, p -> p.level,
            PacketCodecs.INTEGER, p -> p.levelCost,
            InscriptionWord.PACKET_CODEC.collect(PacketCodecs.toList()), p -> p.words,
            PacketCodecs.INTEGER, p -> p.usableCount,
            InscriptionEnchantInfoPacket::new
    );

    private final Optional<RegistryEntry<Enchantment>> enchantment;
    private final int level;
    private final int levelCost;
    // Usable words first
    private final List<InscriptionWord> words;
    private final int usableCount;

    public InscriptionEnchantInfoPacket(Optional<RegistryEntry<Enchantment>> enchantment, int level, int levelCost, List<InscriptionWord> words, int usableCount) {
        this.enchantment = enchantment;
        this.level = level;
        this.levelCost = levelCost;
        this.words = words;
        this.usableCount = usableCount;
    }

    @Override
    public Id<InscriptionEnchantInfoPacket> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, InscriptionEnchantInfoPacket> streamCodec() {
        return CODEC;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void process(ClientPacketContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen instanceof InscriptionTableScreen screen) screen.updateInfo(this.enchantment.orElse(null), this.level, this.levelCost, this.words, this.usableCount);
    }
}
