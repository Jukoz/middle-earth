package net.sevenstars.middleearth.item.dataComponents;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.rings.RingScrollTier;
import net.sevenstars.middleearth.resources.datas.rings.RingWord;
import net.sevenstars.middleearth.resources.datas.rings.RingWordRarity;

import java.util.Optional;

/**
 * An inscription scroll: one word and its tier (the word's rarity). Loot picks the word as the chest is filled; a
 * scroll without one (creative, or from before one-word scrolls) gets a word of its tier when first held.
 */
public record InscriptionScrollDataComponent(RingScrollTier tier, Optional<RegistryKey<RingWord>> word) {
    public static final Codec<InscriptionScrollDataComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RingScrollTier.CODEC.fieldOf("tier").forGetter(InscriptionScrollDataComponent::tier),
            RegistryKey.createCodec(DynamicRegistriesME.RING_WORD).optionalFieldOf("word")
                    .forGetter(InscriptionScrollDataComponent::word)
    ).apply(instance, InscriptionScrollDataComponent::new));

    public static final PacketCodec<RegistryByteBuf, InscriptionScrollDataComponent> PACKET_CODEC = PacketCodec.tuple(
            RingScrollTier.PACKET_CODEC, InscriptionScrollDataComponent::tier,
            PacketCodecs.optional(RegistryKey.createPacketCodec(DynamicRegistriesME.RING_WORD)),
            InscriptionScrollDataComponent::word,
            InscriptionScrollDataComponent::new);

    public static InscriptionScrollDataComponent blank(RingScrollTier tier) {
        return new InscriptionScrollDataComponent(tier, Optional.empty());
    }

    public static InscriptionScrollDataComponent of(RegistryKey<RingWord> word, RingWordRarity rarity) {
        return new InscriptionScrollDataComponent(rarity.scrollTier(), Optional.of(word));
    }

    public boolean unread() {
        return word.isEmpty();
    }
}
