package net.sevenstars.middleearth.features.inscription;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.utils.ItemTagsME;

import java.util.List;
import java.util.stream.Stream;

import static net.sevenstars.middleearth.features.inscription.InscriptionWord.*;

public class InscriptionPhrases {
    public static void bootstrap(Registerable<InscriptionPhrase> context) {
        register(context, Enchantments.UNBREAKING, List.of(RESILIENT, BLESSING), early(1), mid(3), mid(5));
        register(context, Enchantments.THORNS, List.of(FIERCE, WARDED), early(4), mid(6), mid(8));
        register(context, Enchantments.PROJECTILE_PROTECTION, List.of(PIERCE, WARDED), early(4), mid(6), mid(8), mid(10));
        register(context, Enchantments.FIRE_PROTECTION, List.of(FLAME, WARDED), early(4), mid(6), mid(8), mid(10));
        register(context, Enchantments.BLAST_PROTECTION, List.of(FLAME, STURDY, WARDED), early(4), mid(6), mid(8), mid(10));
        register(context, Enchantments.RESPIRATION, List.of(GIFTED, TIDAL, BLESSING), early(5), mid(8), late(11));
        register(context, Enchantments.FEATHER_FALLING, List.of(STURDY, RESILIENT, TRAVELLER), early(3), mid(5), mid(7), late(9));
        register(context, Enchantments.AQUA_AFFINITY, List.of(CAREFUL, TIDAL, COLLECTOR), early(5));
        register(context, Enchantments.DEPTH_STRIDER, List.of(SWIFT, TIDAL, TRAVELLER), early(5), mid(8), late(11));
        register(context, Enchantments.LURE, List.of(SWIFT, TIDAL, COLLECTOR), early(2), mid(4), mid(6));
        // Levels 4 and 5 are off: mid(9), late(11)
        register(context, Enchantments.SHARPNESS, List.of(FORCEFUL, CUTTER), early(3), mid(5), late(7));
        register(context, Enchantments.KNOCKBACK, List.of(FORCEFUL, EDGE), early(4), mid(6));
        register(context, Enchantments.LOOTING, List.of(GIFTED, BLESSING, EDGE), early(3), mid(5), late(7));
        register(context, Enchantments.SMITE, List.of(SPIRIT, BANE, CUTTER), early(3), early(5), mid(7), mid(9), late(11));
        register(context, Enchantments.SWEEPING_EDGE, List.of(BROAD, EDGE, CUTTER), early(3), mid(5), mid(7));
        // Levels 4 and 5 are off: mid(9), late(11)
        register(context, Enchantments.POWER, List.of(FIERCE, POINT), early(3), mid(5), late(7));
        register(context, Enchantments.PUNCH, List.of(FORCEFUL, DRAW), early(5), mid(8));
        register(context, Enchantments.PIERCING, List.of(LONG, POINT), early(3), mid(5), mid(7), late(9));
        register(context, Enchantments.QUICK_CHARGE, List.of(SWIFT, DRAW), early(4), mid(6), mid(8));
        register(context, Enchantments.EFFICIENCY, List.of(SWIFT, COLLECTOR), early(2), early(4), mid(6), mid(8), late(10));
        register(context, Enchantments.FORTUNE, List.of(GIFTED, BLESSING, COLLECTOR), mid(7), mid(9), late(11));
        register(context, Enchantments.SILK_TOUCH, List.of(CAREFUL, COLLECTOR), mid(5));
        register(context, Enchantments.LUNGE, List.of(SWIFT, PIERCER, TRAVELLER), mid(5), mid(7), late(9));
        register(context, EnchantmentsME.AILMENT_PROTECTION, List.of(STURDY, RESILIENT, WARDED), early(4), mid(6), mid(8), late(10));
        register(context, EnchantmentsME.AULE_BLESSING, List.of(GIFTED, CORE), early(4), mid(6), mid(8));
        register(context, EnchantmentsME.BANE_OF_GIANTS, List.of(GIANT, BANE, CUTTER), early(3), early(5), mid(7), mid(9), late(11));
        register(context, EnchantmentsME.CELERITY, List.of(SWIFT, EDGE), mid(7));
        register(context, EnchantmentsME.CHISELING, List.of(CAREFUL, CUTTER), early(3));
        register(context, EnchantmentsME.GROUNDED, List.of(STURDY, EDGE, WARDED), early(5), mid(7), mid(9), late(11));
        register(context, EnchantmentsME.HEWING, List.of(BROAD, COLLECTOR), early(5), mid(7), late(9));
        register(context, EnchantmentsME.TREE_FELLER, List.of(BROAD, CUTTER), early(5), mid(7), late(9));
        // TODO: bring back with the Rings of Power, see FarmlandMarks
        // register(context, EnchantmentsME.GALADRIEL_GIFT, List.of(GIFTED, SPIRIT), mid(7));
        // register(context, EnchantmentsME.GOOD_TILLED_EARTH, List.of(CAREFUL, RESILIENT), mid(5));
        register(context, EnchantmentsME.HARVEST, List.of(BROAD, GIFTED), early(5), mid(7), late(9));
        register(context, EnchantmentsME.YAVANNA_TOUCH, List.of(GIFTED, BLESSING), mid(7));
        register(context, EnchantmentsME.HIGH_STEP, List.of(LONG, TRAVELLER), mid(8));
        register(context, EnchantmentsME.MINER_REACH, List.of(LONG, COLLECTOR), mid(7));
        register(context, EnchantmentsME.STEALTHY_TRAIL, List.of(NOISELESS, TRAVELLER), early(3), mid(5), mid(7));
        register(context, EnchantmentsME.STALWART, List.of(STURDY, POINT, WARDED), late(8));
        register(context, EnchantmentsME.STRIDE, List.of(SWIFT, TRAVELLER), early(3), mid(5), mid(7));
        register(context, EnchantmentsME.VANTAGE, List.of(LONG, EDGE), mid(7));
    }

    private static void register(Registerable<InscriptionPhrase> context, RegistryKey<Enchantment> enchantment, List<InscriptionWord> words, ChiselStep... steps) {
        if (!InscriptionWordBank.canSpell(words)) {
            throw new IllegalStateException("No gem offers all the words of " + enchantment.getValue() + ": " + words);
        }
        RegistryEntryLookup<Item> items = context.getRegistryLookup(RegistryKeys.ITEM);
        // Looked up so datagen fails on an enchantment that isn't registered
        context.register(DynamicRegistriesME.of(DynamicRegistriesME.INSCRIPTION, MiddleEarth.id(enchantment.getValue().getPath())),
                new InscriptionPhrase(context.getRegistryLookup(RegistryKeys.ENCHANTMENT).getOrThrow(enchantment).registryKey(), words,
                        Stream.of(steps).map(step -> new InscriptionPhrase.Step(items.getOrThrow(step.chisel), step.levelCost)).toList()));
    }

    private static ChiselStep early(int levelCost) {
        return new ChiselStep(ItemTagsME.EARLY_CHISELS, levelCost);
    }

    private static ChiselStep mid(int levelCost) {
        return new ChiselStep(ItemTagsME.MID_CHISELS, levelCost);
    }

    private static ChiselStep late(int levelCost) {
        return new ChiselStep(ItemTagsME.LATE_CHISELS, levelCost);
    }

    private record ChiselStep(TagKey<Item> chisel, int levelCost) {}
}
