package net.sevenstars.middleearth.wheel;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;

/**
 * One option of an action wheel as written in data. A leaf runs its {@code action}; an option with {@code options}
 * and/or a {@code source} opens a further wheel. {@code requires} hides the option behind "???" until met (knowledge
 * not yet learned); {@code condition} only greys it out (missing items, wrong state). The icon is an item id or a full
 * stack with components (a heated ingot), or a list of them drawn overlapping (more than three shows only the first);
 * {@code sprite}, a gui sprite, is drawn instead when given. A locked option shows {@code locked_icon} and
 * {@code locked_label} (what is missing, like the lost page to find) instead of "???" when they are given.
 */
public record WheelOption(String id, Optional<List<ItemStack>> icon, Optional<Identifier> sprite, Optional<String> label, Optional<String> title,
                          Optional<WheelCall> requires, Optional<WheelCall> condition, Optional<WheelCall> action,
                          Optional<WheelCall> source, Optional<List<ItemStack>> lockedIcon, Optional<String> lockedLabel,
                          List<WheelOption> options) {
    private static final Codec<ItemStack> ICON = Codec.either(Registries.ITEM.getCodec(), ItemStack.UNCOUNTED_CODEC)
        .xmap(either -> either.map(ItemStack::new, stack -> stack), Either::right);
    private static final Codec<List<ItemStack>> ICONS = Codec.withAlternative(ICON.listOf(),
        ICON.xmap(List::of, List::getFirst));
    public static final Codec<WheelOption> CODEC = Codec.recursive("wheel_option", self -> RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("id").forGetter(WheelOption::id),
        ICONS.optionalFieldOf("icon").forGetter(WheelOption::icon),
        Identifier.CODEC.optionalFieldOf("sprite").forGetter(WheelOption::sprite),
        Codec.STRING.optionalFieldOf("label").forGetter(WheelOption::label),
        Codec.STRING.optionalFieldOf("title").forGetter(WheelOption::title),
        WheelCall.CODEC.optionalFieldOf("requires").forGetter(WheelOption::requires),
        WheelCall.CODEC.optionalFieldOf("condition").forGetter(WheelOption::condition),
        WheelCall.CODEC.optionalFieldOf("action").forGetter(WheelOption::action),
        WheelCall.CODEC.optionalFieldOf("source").forGetter(WheelOption::source),
        ICONS.optionalFieldOf("locked_icon").forGetter(WheelOption::lockedIcon),
        Codec.STRING.optionalFieldOf("locked_label").forGetter(WheelOption::lockedLabel),
        self.listOf().optionalFieldOf("options", List.of()).forGetter(WheelOption::options)
    ).apply(i, WheelOption::new)));
}
