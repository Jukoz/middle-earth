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

public class InscriptionPhrases {
    public static void bootstrap(Registerable<InscriptionPhrase> context) {
        register(context, Enchantments.UNBREAKING, List.of("resilient", "blessing"), early(1), mid(3), mid(5));
        register(context, Enchantments.THORNS, List.of("fierce", "warded"), early(4), mid(6), mid(8));
        register(context, Enchantments.PROJECTILE_PROTECTION, List.of("pierce", "warded"), early(4), mid(6), mid(8), mid(10));
        register(context, Enchantments.FIRE_PROTECTION, List.of("flame", "warded"), early(4), mid(6), mid(8), mid(10));
        register(context, Enchantments.BLAST_PROTECTION, List.of("flame", "sturdy", "warded"), early(4), mid(6), mid(8), mid(10));
        register(context, Enchantments.RESPIRATION, List.of("gifted", "tidal", "blessing"), early(5), mid(8), late(11));
        register(context, Enchantments.FEATHER_FALLING, List.of("sturdy", "resilient", "traveller"), early(3), mid(5), mid(7), late(9));
        register(context, Enchantments.AQUA_AFFINITY, List.of("careful", "tidal", "collector"), early(5));
        register(context, Enchantments.DEPTH_STRIDER, List.of("swift", "tidal", "traveller"), early(5), mid(8), late(11));
        register(context, Enchantments.LURE, List.of("swift", "tidal", "collector"), early(2), mid(4), mid(6));
        // Levels 4 and 5 are off: mid(9), late(11)
        register(context, Enchantments.SHARPNESS, List.of("forceful", "cutter"), early(3), mid(5), late(7));
        register(context, Enchantments.KNOCKBACK, List.of("forceful", "edge"), early(4), mid(6));
        register(context, Enchantments.LOOTING, List.of("gifted", "blessing", "edge"), early(3), mid(5), late(7));
        register(context, Enchantments.SMITE, List.of("spirit", "bane", "cutter"), early(3), early(5), mid(7), mid(9), late(11));
        register(context, Enchantments.SWEEPING_EDGE, List.of("broad", "edge", "cutter"), early(3), mid(5), mid(7));
        // Levels 4 and 5 are off: mid(9), late(11)
        register(context, Enchantments.POWER, List.of("fierce", "point"), early(3), mid(5), late(7));
        register(context, Enchantments.PUNCH, List.of("forceful", "draw"), early(5), mid(8));
        register(context, Enchantments.PIERCING, List.of("long", "point"), early(3), mid(5), mid(7), late(9));
        register(context, Enchantments.QUICK_CHARGE, List.of("swift", "draw"), early(4), mid(6), mid(8));
        register(context, Enchantments.EFFICIENCY, List.of("swift", "collector"), early(2), early(4), mid(6), mid(8), late(10));
        register(context, Enchantments.FORTUNE, List.of("gifted", "blessing", "collector"), mid(7), mid(9), late(11));
        register(context, Enchantments.SILK_TOUCH, List.of("careful", "collector"), mid(5));
        register(context, Enchantments.LUNGE, List.of("swift", "piercer", "traveller"), mid(5), mid(7), late(9));
        register(context, EnchantmentsME.AILMENT_PROTECTION, List.of("sturdy", "resilient", "warded"), early(4), mid(6), mid(8), late(10));
        register(context, EnchantmentsME.AULE_BLESSING, List.of("gifted", "core"), early(4), mid(6), mid(8));
        register(context, EnchantmentsME.BANE_OF_GIANTS, List.of("giant", "bane", "cutter"), early(3), early(5), mid(7), mid(9), late(11));
        register(context, EnchantmentsME.CELERITY, List.of("swift", "edge"), mid(7));
        register(context, EnchantmentsME.GROUNDED, List.of("sturdy", "edge", "warded"), early(5), mid(7), mid(9), late(11));
        register(context, EnchantmentsME.HEWING, List.of("broad", "collector"), early(5), mid(7), late(9));
        register(context, EnchantmentsME.TREE_FELLER, List.of("broad", "cutter"), early(5), mid(7), late(9));
        register(context, EnchantmentsME.HIGH_STEP, List.of("long", "traveller"), mid(8));
        register(context, EnchantmentsME.MINER_REACH, List.of("long", "collector"), mid(7));
        register(context, EnchantmentsME.STEALTHY_TRAIL, List.of("noiseless", "traveller"), early(3), mid(5), mid(7));
        register(context, EnchantmentsME.STALWART, List.of("sturdy", "point", "warded"), late(8));
        register(context, EnchantmentsME.STRIDE, List.of("swift", "traveller"), early(3), mid(5), mid(7));
        register(context, EnchantmentsME.VANTAGE, List.of("long", "edge"), mid(7));
    }

    private static void register(Registerable<InscriptionPhrase> context, RegistryKey<Enchantment> enchantment, List<String> words, ChiselStep... steps) {
        if (!InscriptionWordBank.canSpell(words)) {
            throw new IllegalStateException("No gem offers all the words of " + enchantment.getValue() + ": " + words);
        }
        RegistryEntryLookup<Item> items = context.getRegistryLookup(RegistryKeys.ITEM);
        context.register(DynamicRegistriesME.of(DynamicRegistriesME.INSCRIPTION, MiddleEarth.id(enchantment.getValue().getPath())),
                new InscriptionPhrase(context.getRegistryLookup(RegistryKeys.ENCHANTMENT).getOrThrow(enchantment), words,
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
