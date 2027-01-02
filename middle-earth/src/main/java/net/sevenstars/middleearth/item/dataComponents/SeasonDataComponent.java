package net.sevenstars.middleearth.item.dataComponents;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.function.ValueLists;

public record SeasonDataComponent(Season season) {
    private static final Codec<SeasonDataComponent> BASE_CODEC = RecordCodecBuilder.create((instance) -> {
        return instance.group(Season.CODEC.fieldOf("season").forGetter(SeasonDataComponent::season))
                .apply(instance, SeasonDataComponent::new);
    });
    public static final Codec<SeasonDataComponent> CODEC = Codec.withAlternative(BASE_CODEC, Season.CODEC, SeasonDataComponent::new);

    public static final PacketCodec<ByteBuf, SeasonDataComponent> PACKET_CODEC =
            PacketCodec.tuple(Season.PACKET_CODEC, SeasonDataComponent::season, SeasonDataComponent::new);

    public enum Season implements StringIdentifiable {
        SPRING("spring"),
        SUMMER("summer"),
        AUTUMN("autumn"),
        WINTER("winter"),
        DEAD("dead");

        public static final Codec<Season> CODEC = StringIdentifiable.createCodec(Season::values);
        public static final PacketCodec<ByteBuf, Season> PACKET_CODEC = PacketCodecs.indexed(
                ValueLists.createIndexToValueFunction(Season::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO), Season::ordinal);
        private final String name;

        Season(String name) {
            this.name = name;
        }

        @Override
        public String asString() {
            return name;
        }
    }
}