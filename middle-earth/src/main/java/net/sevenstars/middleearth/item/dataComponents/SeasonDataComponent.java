package net.sevenstars.middleearth.item.dataComponents;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.StringIdentifiable;


public record SeasonDataComponent(Season season) {
    private static final Codec<SeasonDataComponent> BASE_CODEC = RecordCodecBuilder.create((instance) -> {
        return instance.group(Season.CODEC.fieldOf("season").forGetter(SeasonDataComponent::season))
                .apply(instance, SeasonDataComponent::new);
    });
    public static final Codec<SeasonDataComponent> CODEC = Codec.withAlternative(BASE_CODEC, Season.CODEC, SeasonDataComponent::new);

    public static final PacketCodec<RegistryByteBuf, SeasonDataComponent> PACKET_CODEC =
            PacketCodec.tuple(Season.PACKET_CODEC, SeasonDataComponent::season, SeasonDataComponent::new);

    public Season season() {
        return season;
    }

    public enum Season implements StringIdentifiable {
        SPRING("spring"),
        SUMMER("summer"),
        AUTUMN("autumn"),
        WINTER("winter"),
        DEAD("dead");

        public static final Codec<Season> CODEC = StringIdentifiable.createCodec(Season::values);
        public static final PacketCodec<RegistryByteBuf, Season> PACKET_CODEC =
                PacketCodec.ofStatic(Season::writeToBuf, Season::readFromBuf);
        private final String name;

        Season(String name) {
            this.name = name;
        }

        private static void writeToBuf(RegistryByteBuf buf, Season value) {
            buf.writeEnumConstant(value);
        }

        private static Season readFromBuf(RegistryByteBuf buf) {
            return buf.readEnumConstant(Season.class);
        }

        @Override
        public String asString() {
            return name;
        }
    }
}