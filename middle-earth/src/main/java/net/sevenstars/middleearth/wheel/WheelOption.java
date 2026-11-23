package net.sevenstars.middleearth.wheel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;

import java.util.List;
import java.util.Optional;

/**
 * One option of an action wheel as written in data. A leaf runs its {@code action}; an option with {@code options}
 * and/or a {@code source} opens a further wheel. {@code requires} hides the option behind "???" until met (knowledge
 * not yet learned); {@code condition} only greys it out (missing items, wrong state).
 */
public record WheelOption(String id, Optional<Item> icon, Optional<String> label, Optional<String> title,
                          Optional<WheelCall> requires, Optional<WheelCall> condition, Optional<WheelCall> action,
                          Optional<WheelCall> source, List<WheelOption> options) {
    public static final Codec<WheelOption> CODEC = Codec.recursive("wheel_option", self -> RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("id").forGetter(WheelOption::id),
        Registries.ITEM.getCodec().optionalFieldOf("icon").forGetter(WheelOption::icon),
        Codec.STRING.optionalFieldOf("label").forGetter(WheelOption::label),
        Codec.STRING.optionalFieldOf("title").forGetter(WheelOption::title),
        WheelCall.CODEC.optionalFieldOf("requires").forGetter(WheelOption::requires),
        WheelCall.CODEC.optionalFieldOf("condition").forGetter(WheelOption::condition),
        WheelCall.CODEC.optionalFieldOf("action").forGetter(WheelOption::action),
        WheelCall.CODEC.optionalFieldOf("source").forGetter(WheelOption::source),
        self.listOf().optionalFieldOf("options", List.of()).forGetter(WheelOption::options)
    ).apply(i, WheelOption::new)));
}
