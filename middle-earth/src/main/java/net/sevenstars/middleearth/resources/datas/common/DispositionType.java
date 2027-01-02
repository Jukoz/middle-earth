package net.sevenstars.middleearth.resources.datas.common;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import org.apache.commons.lang3.EnumUtils;

import java.util.Locale;

public enum DispositionType {
    GOOD,
    NEUTRAL,
    EVIL;

    public static final Codec<DispositionType> CODEC = Codec.stringResolver(DispositionType::toString,
            name -> EnumUtils.getEnumIgnoreCase(DispositionType.class, name));
    public static final PacketCodec<ByteBuf, DispositionType> PACKET_CODEC = PacketCodecs.indexed(index -> values()[index], DispositionType::ordinal);

    @Override
    public String toString() {
        return super.toString().toLowerCase(Locale.ROOT);
    }

    public MutableText getName() {
        return Text.translatable("disposition.".concat(Identifier.of(MiddleEarth.MOD_ID, toString()).toTranslationKey()));
    }
}
