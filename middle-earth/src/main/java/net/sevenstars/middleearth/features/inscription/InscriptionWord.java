package net.sevenstars.middleearth.features.inscription;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.function.ValueLists;

import java.util.Locale;

public enum InscriptionWord implements StringIdentifiable {
    BANE,
    BLESSING,
    BROAD,
    CAREFUL,
    COLLECTOR,
    CORE,
    CUTTER,
    DRAW,
    EDGE,
    FIERCE,
    FLAME,
    FORCEFUL,
    GIANT,
    GIFTED,
    LONG,
    NOISELESS,
    PIERCE,
    PIERCER,
    POINT,
    RESILIENT,
    SPIRIT,
    STURDY,
    SWIFT,
    TIDAL,
    TRAVELLER,
    WARDED;

    public static final Codec<InscriptionWord> CODEC = StringIdentifiable.createCodec(InscriptionWord::values);
    public static final PacketCodec<ByteBuf, InscriptionWord> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIndexToValueFunction(InscriptionWord::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO), InscriptionWord::ordinal);

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
