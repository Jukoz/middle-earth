package net.sevenstars.middleearth.features.cooking.brew;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.List;
import java.util.Optional;

/**
 * One drink a keg can make (data/<namespace>/middle-earth/brew): its colour in the vessel, how strong it starts
 * (0 for none, up to 4), how many ticks it ferments before it starts aging, and what a serving feeds and gives besides
 * the Merry it brings, whether it pours with a foam head, and the tint
 * of that head (white leaves the cream foam as it is). Its base is boiled in a cooking pot by an ordinary pot recipe whose output carries the brew.
 * A hot drink (teas, tinctures, mulled brews) never sees a keg: the pot serves it straight into a vessel, and drinking it
 * can also clear effects. A cheese (see {@link net.sevenstars.middleearth.features.cooking.cheese.Cheese}) is kept as a brew too:
 * its colour is the paste, {@code rind} the rind's (-1 for a darker paste).
 * {@code aging} sets how many times longer its effects last once fully aged (fine is halfway; unset keeps 1.25 / 1.5)
 * and lets a drink without alcohol age too; {@code harm} is health taken on drinking, never the last half-heart.
 */
public record Brew(int color, int strength, int ferment, int nutrition, float saturation, List<StatusEffectInstance> effects, boolean frothy, int foam,
                   boolean hot, List<RegistryEntry<StatusEffect>> clears, boolean cheese, int rind,
                   float aging, float harm) {
    public static final Codec<Brew> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.fieldOf("color").forGetter(Brew::color),
        Codec.intRange(0, 4).optionalFieldOf("strength", 1).forGetter(Brew::strength),
        Codec.intRange(1, 720000).optionalFieldOf("ferment", 12000).forGetter(Brew::ferment),
        Codec.intRange(0, 20).optionalFieldOf("nutrition", 2).forGetter(Brew::nutrition),
        Codec.floatRange(0, 20).optionalFieldOf("saturation", 0.4F).forGetter(Brew::saturation),
        StatusEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(Brew::effects),
        Codec.BOOL.optionalFieldOf("frothy", false).forGetter(Brew::frothy),
        Codec.INT.optionalFieldOf("foam", 0xFFFFFF).forGetter(Brew::foam),
        Codec.BOOL.optionalFieldOf("hot", false).forGetter(Brew::hot),
        StatusEffect.ENTRY_CODEC.listOf().optionalFieldOf("clears", List.of()).forGetter(Brew::clears),
        Codec.BOOL.optionalFieldOf("cheese", false).forGetter(Brew::cheese),
        Codec.INT.optionalFieldOf("rind", -1).forGetter(Brew::rind),
        Codec.floatRange(0, 10).optionalFieldOf("aging", 0F).forGetter(Brew::aging),
        Codec.floatRange(0, 20).optionalFieldOf("harm", 0F).forGetter(Brew::harm)
    ).apply(instance, Brew::new));

    public static boolean isHot(World world, Identifier id) {
        return get(world, id).map(Brew::hot).orElse(false);
    }

    public static Optional<Brew> get(World world, Identifier id) {
        return world.getRegistryManager().getOrThrow(DynamicRegistriesME.BREW).getOptionalValue(id);
    }

    public static Text name(Identifier id) {
        return Text.translatable("brew." + id.getNamespace() + "." + id.getPath());
    }
}
