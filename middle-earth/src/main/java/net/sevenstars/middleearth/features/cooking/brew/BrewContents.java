package net.sevenstars.middleearth.features.cooking.brew;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.GameplayConfigME;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Which brew a stack holds: a pot-boiled base (brew only) or a drawn drink, which also keeps how many days it aged
 * and, from a signed keg, the brew's own name, its artisan and the biome it was signed in. A brew cooked from another
 * (mulled wine from Dorwinion Wine) keeps that source, which names it and lends it its strength and colour.
 */
public record BrewContents(Identifier brew, int age, Optional<String> name, Optional<String> artisan, Optional<String> origin,
                           Optional<Identifier> source, Optional<String> grapes) {
    public static final Codec<BrewContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Identifier.CODEC.fieldOf("brew").forGetter(BrewContents::brew),
        Codec.INT.optionalFieldOf("age", 0).forGetter(BrewContents::age),
        Codec.STRING.optionalFieldOf("name").forGetter(BrewContents::name),
        Codec.STRING.optionalFieldOf("artisan").forGetter(BrewContents::artisan),
        Codec.STRING.optionalFieldOf("origin").forGetter(BrewContents::origin),
        Identifier.CODEC.optionalFieldOf("source").forGetter(BrewContents::source),
        Codec.STRING.optionalFieldOf("grapes").forGetter(BrewContents::grapes)
    ).apply(instance, BrewContents::new));
    public static final PacketCodec<RegistryByteBuf, BrewContents> PACKET_CODEC = PacketCodecs.registryCodec(CODEC);

    public static BrewContents base(Identifier brew) {
        return new BrewContents(brew, 0, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    public BrewContents(Identifier brew, int age, Optional<String> name, Optional<String> artisan, Optional<String> origin) {
        this(brew, age, name, artisan, origin, Optional.empty(), Optional.empty());
    }

    public BrewContents(Identifier brew, int age, Optional<String> name, Optional<String> artisan, Optional<String> origin, Optional<Identifier> source) {
        this(brew, age, name, artisan, origin, source, Optional.empty());
    }

    /** The strength that counts: a cooked brew's own, or its source's when stronger. */
    public static int strength(World world, BrewContents drink, Brew brew) {
        int own = brew.strength();
        return drink.source().flatMap(s -> Brew.get(world, s)).map(s -> Math.max(own, s.strength())).orElse(own);
    }

    /** The liquid's colour: the brew's, or for mulled wine its wine's a little darkened. */
    public static int color(World world, BrewContents drink, int fallback) {
        Optional<Brew> source = drink.brew().getPath().equals("mulled_wine") ? drink.source().flatMap(s -> Brew.get(world, s)) : Optional.empty();
        if (source.isPresent()) return net.minecraft.util.math.ColorHelper.scaleRgb(source.get().color(), 0.8F) & 0xFFFFFF;
        return Brew.get(world, drink.brew()).map(Brew::color).orElse(fallback);
    }

    /** Gives the stack its brew and the brew's colour, which tints the liquid in its model. */
    public static ItemStack stamp(ItemStack stack, World world, BrewContents contents) {
        stack.set(DataComponentTypesME.BREW, contents);
        Brew.get(world, contents.brew()).ifPresent(brew -> stack.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(color(world, contents, brew.color()))));
        stack.set(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplayComponent.DEFAULT.with(DataComponentTypes.DYED_COLOR, true));
        return stack;
    }

    public static ItemStack stamp(ItemStack stack, World world) {
        BrewContents contents = stack.get(DataComponentTypesME.BREW);
        return contents == null ? stack : stamp(stack, world, contents);
    }

    /** A fermented brew's grade by days aged: 0 young, 1 fine, 2 aged. */
    public static int grade(int age) {
        return age < GameplayConfigME.BREW_FINE_DAYS ? 0 : age < GameplayConfigME.BREW_AGED_DAYS ? 1 : 2;
    }

    /** The grade a drink's own effects are stretched by: alcoholic brews, and any brew with its own aging. */
    public static int effectGrade(World world, BrewContents drink, Brew brew) {
        return strength(world, drink, brew) > 0 || brew.aging() > 0 ? grade(drink.age()) : 0;
    }

    /** Fine brews' own effects last a quarter longer, aged ones half again, unless the brew sets its own aging. */
    public static StatusEffectInstance aged(StatusEffectInstance effect, int grade, Brew brew) {
        if (grade == 0 || effect.isInfinite()) return new StatusEffectInstance(effect);
        float stretch = brew.aging() > 0 ? 1 + (brew.aging() - 1) * grade / 2F : (4 + grade) / 4F;
        return new StatusEffectInstance(effect.getEffectType(), Math.round(effect.getDuration() * stretch), effect.getAmplifier(),
            effect.isAmbient(), effect.shouldShowParticles(), effect.shouldShowIcon());
    }

    public Text drinkName() {
        String key = "brew." + brew.getNamespace() + "." + brew.getPath();
        // a Dorwinion white before its second ferment, and a plain wine named for the land its grapes grew in
        if (Dorwinion.isSparklingKind(brew) && age < Dorwinion.sparklingDays()) return Text.translatable(key + ".still");
        if (grapes.isPresent() && Dorwinion.regional(brew)) return Text.translatable(key + ".of", GrapeRegions.name(grapes.get()));
        return source.map(s -> (Text) Text.translatable("brew." + brew.getNamespace() + "." + brew.getPath() + ".from." + s.getPath())).orElse(Brew.name(brew));
    }

    /** Signed name, aging and maker, one line each. */
    public void appendTooltip(Consumer<Text> tooltip) {
        String key = "tooltip." + MiddleEarth.MOD_ID + ".brew.";
        name.ifPresent(n -> tooltip.accept(Text.literal("\"" + n + "\"").formatted(Formatting.GOLD, Formatting.ITALIC)));
        if (Dorwinion.isVintage(this)) tooltip.accept(Text.translatable(key + "vintage." + Dorwinion.vintage(age)).formatted(Formatting.DARK_PURPLE));
        if (age > 0) tooltip.accept(Text.translatable(key + "aged", age).formatted(Formatting.GRAY));
        artisan.ifPresent(a -> tooltip.accept(Text.translatable(key + "artisan", a).formatted(Formatting.GRAY)));
        origin.ifPresent(o -> tooltip.accept(Text.translatable(key + "origin", Text.translatable(o)).formatted(Formatting.GRAY)));
    }
}
