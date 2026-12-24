package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.component.ComponentType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.GameplayConfigME;

import java.util.Optional;

/**
 * The wine of Dorwinion. Picked grapes carry the region they grew in ({@link GrapeRegions}), which a pot of
 * must keeps when its grapes share one. A keg remembers the wood it was made of. Poured into a keg, red grape must
 * becomes Dorwinion Wine (Dorwinion must in a mulberry keg), Dorwinion-style Wine (one of the two) or a red wine named
 * for its grapes; white must becomes Dorwinion Sparkling Wine in a walnut keg the same way, still until its second
 * ferment ({@link #sparklingDays()} days aged) and sparkling after. Dorwinion's own wines are heady: a second serving
 * soon after makes the drinker Drowsy, a third while drowsy makes them nod off. Their age names their vintage.
 */
public final class Dorwinion {
    public static final ComponentType<String> GRAPES = Registry.register(Registries.DATA_COMPONENT_TYPE, MiddleEarth.id("grape_region"),
        ComponentType.<String>builder().codec(com.mojang.serialization.Codec.STRING).packetCodec(net.minecraft.network.codec.PacketCodecs.STRING).build());
    public static final ComponentType<Identifier> KEG_WOOD = Registry.register(Registries.DATA_COMPONENT_TYPE, MiddleEarth.id("keg_wood"),
        ComponentType.<Identifier>builder().codec(Identifier.CODEC).packetCodec(Identifier.PACKET_CODEC).build());

    public static final RegistryEntry<StatusEffect> HEADY = Registry.registerReference(Registries.STATUS_EFFECT, MiddleEarth.id("heady"),
        new Effect(StatusEffectCategory.NEUTRAL, 0x7A1F3D));
    public static final RegistryEntry<StatusEffect> DROWSY = Registry.registerReference(Registries.STATUS_EFFECT, MiddleEarth.id("drowsy"),
        new Effect(StatusEffectCategory.HARMFUL, 0x3A3050).addAttributeModifier(EntityAttributes.MOVEMENT_SPEED, MiddleEarth.id("effect.drowsy"),
            -0.25, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    // registers the bottled heady effect with the rest
    private static final Object HEADY_CONSUME = HeadyConsumeEffect.TYPE;
    public static final Identifier MULBERRY = MiddleEarth.id("mulberry"), WALNUT = MiddleEarth.id("walnut");
    public static final Identifier VINTAGE = MiddleEarth.id("dorwinion_vintage"), STYLE = MiddleEarth.id("dorwinion_wine"),
        RED_WINE = MiddleEarth.id("red_wine"), WHITE_WINE = MiddleEarth.id("white_wine"),
        SPARKLING = MiddleEarth.id("dorwinion_sparkling_wine"), SPARKLING_STYLE = MiddleEarth.id("dorwinion_style_sparkling_wine");
    private static final String DORWINION = "dorwinion";

    private Dorwinion() {}

    public static int sparklingDays() {
        return GameplayConfigME.SPARKLING_DAYS;
    }

    /** Marks grapes picked at {@code pos} with the region they grew in. */
    public static ItemStack picked(World world, BlockPos pos, ItemStack fruit) {
        if (!world.isClient() && isGrape(fruit)) {
            String region = GrapeRegions.at(world, pos);
            if (region != null) fruit.set(GRAPES, region);
        }
        return fruit;
    }

    public static boolean isGrape(ItemStack stack) {
        return stack.isOf(BrewItems.RED_GRAPES) || stack.isOf(BrewItems.WHITE_GRAPES);
    }

    /** Which wine grape must becomes in a keg of {@code wood}; any other base stays as it is. */
    public static Identifier resolve(ItemStack base, Identifier brew, Optional<Identifier> wood) {
        boolean grown = DORWINION.equals(base.get(GRAPES));
        if (brew.equals(STYLE) || brew.equals(RED_WINE)) {
            boolean mulberry = wood.map(MULBERRY::equals).orElse(false);
            if (grown && mulberry) return VINTAGE;
            return grown || mulberry ? STYLE : RED_WINE;
        }
        if (brew.equals(WHITE_WINE)) {
            boolean walnut = wood.map(WALNUT::equals).orElse(false);
            if (grown && walnut) return SPARKLING;
            return grown || walnut ? SPARKLING_STYLE : WHITE_WINE;
        }
        return brew;
    }

    /** A plain red or white wine, the kind named for its grapes. */
    public static boolean regional(Identifier brew) {
        return brew.equals(RED_WINE) || brew.equals(WHITE_WINE);
    }

    public static boolean isSparklingKind(Identifier brew) {
        return brew.equals(SPARKLING) || brew.equals(SPARKLING_STYLE);
    }

    /** A Dorwinion white past its second ferment. */
    public static boolean sparkling(BrewContents drink) {
        return isSparklingKind(drink.brew()) && drink.age() >= sparklingDays();
    }

    /** The vintage of Dorwinion Wine by days aged: young, fine or great. */
    public static String vintage(int days) {
        return new String[]{"young", "fine", "great"}[BrewContents.grade(days)];
    }

    /** After a serving of Dorwinion Wine: heady, then drowsy, then a nod. */
    public static void drank(LivingEntity user) {
        int nod = GameplayConfigME.NOD_OFF_SECONDS * 20, drowsy = GameplayConfigME.DROWSY_SECONDS * 20;
        if (user.hasStatusEffect(DROWSY)) {
            if (nod > 0) {
                user.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, nod, 0, false, false, true));
                user.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, nod, 9, false, false, false));
            }
            user.addStatusEffect(new StatusEffectInstance(DROWSY, drowsy));
        } else if (user.hasStatusEffect(HEADY)) {
            user.addStatusEffect(new StatusEffectInstance(DROWSY, drowsy));
        }
        user.addStatusEffect(new StatusEffectInstance(HEADY, GameplayConfigME.DORWINION_HEADY_SECONDS * 20, 0, false, false, true));
    }

    public static boolean isVintage(BrewContents drink) {
        return drink.brew().equals(VINTAGE) || drink.brew().equals(SPARKLING) || drink.source().filter(VINTAGE::equals).isPresent();
    }

    /** Drinking a bottled Dorwinion brew (mulled), which skips the vessel's own finishing. */
    public record HeadyConsumeEffect() implements net.minecraft.item.consume.ConsumeEffect {
        public static final HeadyConsumeEffect INSTANCE = new HeadyConsumeEffect();
        public static final net.minecraft.item.consume.ConsumeEffect.Type<HeadyConsumeEffect> TYPE = Registry.register(Registries.CONSUME_EFFECT_TYPE,
            MiddleEarth.id("dorwinion_heady"), new net.minecraft.item.consume.ConsumeEffect.Type<>(com.mojang.serialization.MapCodec.unit(INSTANCE),
                net.minecraft.network.codec.PacketCodec.unit(INSTANCE)));

        @Override
        public Type<HeadyConsumeEffect> getType() {
            return TYPE;
        }

        @Override
        public boolean onConsume(net.minecraft.world.World world, net.minecraft.item.ItemStack stack, LivingEntity user) {
            drank(user);
            return true;
        }
    }

    private static class Effect extends StatusEffect {
        Effect(StatusEffectCategory category, int color) {
            super(category, color);
        }
    }
}
