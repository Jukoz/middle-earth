package net.sevenstars.middleearth.block.registration;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.statues.BrokenStatueBlock;
import net.sevenstars.middleearth.block.special.statues.StatueBlock;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.DecorativeItemsME;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Damaged statues for ruins. Each statue has a broken form (the lower half, snapped off
 * at the waist, one block tall) and a ruined form (full height, with the head and an arm
 * knocked off onto the plinth). The Noldorin statue's ruined form already exists, so it
 * gets broken forms for each of its finishes only.
 *
 * Every block drops itself and is cut from its intact statue on a stonecutter.
 */
public final class StatueRemnantsME {
    /** A remnant block, the intact statue it is cut from, and its item. */
    public record Remnant(Block block, Block source, Item item) {}

    public static final List<Remnant> ALL = new ArrayList<>();

    public static final Remnant BROKEN_BASALT_STATUE = broken("basalt", DecorativeBlockRegistryME.BASALT_STATUE);
    public static final Remnant RUINED_BASALT_STATUE = ruined("basalt", DecorativeBlockRegistryME.BASALT_STATUE);
    public static final Remnant BROKEN_CALCITE_STATUE = broken("calcite", DecorativeBlockRegistryME.CALCITE_STATUE);
    public static final Remnant RUINED_CALCITE_STATUE = ruined("calcite", DecorativeBlockRegistryME.CALCITE_STATUE);
    public static final Remnant BROKEN_DEEPSLATE_STATUE = broken("deepslate", DecorativeBlockRegistryME.DEEPSLATE_STATUE);
    public static final Remnant RUINED_DEEPSLATE_STATUE = ruined("deepslate", DecorativeBlockRegistryME.DEEPSLATE_STATUE);
    public static final Remnant BROKEN_DIORITE_STATUE = broken("diorite", DecorativeBlockRegistryME.DIORITE_STATUE);
    public static final Remnant RUINED_DIORITE_STATUE = ruined("diorite", DecorativeBlockRegistryME.DIORITE_STATUE);
    public static final Remnant BROKEN_GABBRO_STATUE = broken("gabbro", DecorativeBlockRegistryME.GABBRO_STATUE);
    public static final Remnant RUINED_GABBRO_STATUE = ruined("gabbro", DecorativeBlockRegistryME.GABBRO_STATUE);
    public static final Remnant BROKEN_GALONN_STATUE = broken("galonn", DecorativeBlockRegistryME.GALONN_STATUE);
    public static final Remnant RUINED_GALONN_STATUE = ruined("galonn", DecorativeBlockRegistryME.GALONN_STATUE);
    public static final Remnant BROKEN_KHAGALABAN_STATUE = broken("khagalaban", DecorativeBlockRegistryME.KHAGALABAN_STATUE);
    public static final Remnant RUINED_KHAGALABAN_STATUE = ruined("khagalaban", DecorativeBlockRegistryME.KHAGALABAN_STATUE);
    public static final Remnant BROKEN_PUMICE_STATUE = broken("pumice", DecorativeBlockRegistryME.PUMICE_STATUE);
    public static final Remnant RUINED_PUMICE_STATUE = ruined("pumice", DecorativeBlockRegistryME.PUMICE_STATUE);
    public static final Remnant BROKEN_TUFF_STATUE = broken("tuff", DecorativeBlockRegistryME.TUFF_STATUE);
    public static final Remnant RUINED_TUFF_STATUE = ruined("tuff", DecorativeBlockRegistryME.TUFF_STATUE);
    public static final Remnant BROKEN_ZIGILABAN_STATUE = broken("zigilaban", DecorativeBlockRegistryME.ZIGILABAN_STATUE);
    public static final Remnant RUINED_ZIGILABAN_STATUE = ruined("zigilaban", DecorativeBlockRegistryME.ZIGILABAN_STATUE);

    public static final Remnant BROKEN_NOLDORIN_STATUE = broken("noldorin", DecorativeBlockRegistryME.NOLDORIN_STATUE);
    public static final Remnant BROKEN_AGED_NOLDORIN_STATUE = broken("aged_noldorin", DecorativeBlockRegistryME.NOLDORIN_STATUE_AGED);
    public static final Remnant BROKEN_CRACKED_NOLDORIN_STATUE = broken("cracked_noldorin", DecorativeBlockRegistryME.NOLDORIN_STATUE_CRACKED);
    public static final Remnant BROKEN_MOSSY_NOLDORIN_STATUE = broken("mossy_noldorin", DecorativeBlockRegistryME.NOLDORIN_STATUE_MOSSY);

    private static boolean listed;

    private StatueRemnantsME() {}

    private static Remnant broken(String stone, Block source) {
        return register("broken_" + stone + "_statue", source, BrokenStatueBlock::new);
    }

    private static Remnant ruined(String stone, Block source) {
        return register("ruined_" + stone + "_statue", source, StatueBlock::new);
    }

    private static Remnant register(String name, Block source, Function<AbstractBlock.Settings, Block> factory) {
        Block block = BlockRegistrar.register(name, factory, AbstractBlock.Settings.copy(source).nonOpaque().requiresTool());
        // the item name comes from ItemRegistrar; the block gets the same name under its own key
        TranslationEntries.manualEntries.put("block." + MiddleEarth.MOD_ID + "." + name, displayName(name));
        Item item = ItemRegistrar.register(name, settings -> new BlockItem(block, settings), new Item.Settings(), null);
        Remnant remnant = new Remnant(block, source, item);
        ALL.add(remnant);
        return remnant;
    }

    /** "broken_aged_noldorin_statue" becomes "Broken Aged Noldorin Statue". */
    private static String displayName(String id) {
        StringBuilder out = new StringBuilder();
        for (String word : id.split("_")) {
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    /** Lists the remnants in the decorative tab straight after the intact statues. */
    public static void register() {
        MiddleEarth.LOGGER.logDebugMsg("Registering statue remnants for " + MiddleEarth.MOD_ID);
        if (listed) return;
        listed = true;
        List<ItemStack> tab = ItemGroupsME.DECORATIVES_BLOCKS_CONTENT;
        int at = tab.size();
        for (int i = 0; i < tab.size(); i++) {
            if (tab.get(i).isOf(DecorativeItemsME.ZIGILABAN_STATUE)) {
                at = i + 1;
                break;
            }
        }
        for (Remnant remnant : ALL) {
            tab.add(at++, remnant.item().getDefaultStack());
        }
    }
}
