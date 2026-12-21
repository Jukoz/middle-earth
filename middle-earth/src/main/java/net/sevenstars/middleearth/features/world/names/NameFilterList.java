package net.sevenstars.middleearth.features.world.names;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringIdentifiable;

import java.util.List;

/** One name filter file: blocked patterns and the real words that contain them but are fine. */
public record NameFilterList(List<Blocked> blocked, List<String> allowed) {
    public static final Codec<NameFilterList> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Blocked.CODEC.listOf().optionalFieldOf("blocked", List.of()).forGetter(NameFilterList::blocked),
            Codec.STRING.listOf().optionalFieldOf("allowed", List.of()).forGetter(NameFilterList::allowed)
    ).apply(instance, NameFilterList::new));

    public record Blocked(String pattern, Mode mode) {
        public static final Codec<Blocked> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("pattern").forGetter(Blocked::pattern),
                Mode.CODEC.optionalFieldOf("mode", Mode.WORD).forGetter(Blocked::mode)
        ).apply(instance, Blocked::new));
    }

    public enum Mode implements StringIdentifiable {
        WORD, ANYWHERE;

        public static final Codec<Mode> CODEC = StringIdentifiable.createCodec(Mode::values);

        @Override
        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
