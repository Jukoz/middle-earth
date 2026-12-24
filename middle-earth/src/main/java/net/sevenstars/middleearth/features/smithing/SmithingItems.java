package net.sevenstars.middleearth.features.smithing;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.util.Unit;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.models.SimpleHandheldItemModel;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import net.sevenstars.middleearth.features.smithing.item.SmithingHammerItem;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.item.utils.ToolMaterialsME;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.datageneration.content.models.SimpleItemModel;

public class SmithingItems {
    private static final ItemRegistrar TOOLS = ItemRegistrar.forGroup(ItemGroupsME.TOOLS_CONTENTS);
    private static final ItemRegistrar DECORATIVES = ItemRegistrar.forGroup(ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);

    public static final Item FORGE = DECORATIVES.register("forge",
            (settings) -> new BlockItem(SmithingBlocks.FORGE, settings), new Item.Settings());

    public static final Item DWARVEN_FORGE = DECORATIVES.register("dwarven_forge",
            (settings) -> new BlockItem(SmithingBlocks.DWARVEN_FORGE, settings), new Item.Settings());
    public static final Item ELVEN_FORGE = DECORATIVES.register("elven_forge",
            (settings) -> new BlockItem(SmithingBlocks.ELVEN_FORGE, settings), new Item.Settings());
    public static final Item ORCISH_FORGE = DECORATIVES.register("orcish_forge",
            (settings) -> new BlockItem(SmithingBlocks.ORCISH_FORGE, settings), new Item.Settings());

    public static final Item COAL_FORGE = DECORATIVES.register("coal_forge",
            (settings) -> new BlockItem(SmithingBlocks.COAL_FORGE, settings), new Item.Settings());

    public static final Item CRUCIBLE = DECORATIVES.register("crucible",
            (settings) -> new BlockItem(SmithingBlocks.CRUCIBLE, settings), new Item.Settings());

    public static final Item CASTING_BENCH = DECORATIVES.register("casting_bench",
            (settings) -> new BlockItem(SmithingBlocks.CASTING_BENCH, settings), new Item.Settings());
    public static final Item LARGE_FORGE = DECORATIVES.register("large_forge",
            (settings) -> new net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeItem(SmithingBlocks.LARGE_FORGE, settings), new Item.Settings());

    public static final Item FOUNDRY = DECORATIVES.register("foundry",
            (settings) -> new BlockItem(SmithingBlocks.FOUNDRY, settings), new Item.Settings());

    public static final Item DWARVEN_FOUNDRY = DECORATIVES.register("dwarven_foundry",
            (settings) -> new BlockItem(SmithingBlocks.DWARVEN_FOUNDRY, settings), new Item.Settings());

    public static final Item ELVEN_FOUNDRY = DECORATIVES.register("elven_foundry",
            (settings) -> new BlockItem(SmithingBlocks.ELVEN_FOUNDRY, settings), new Item.Settings());

    public static final Item ORCISH_FOUNDRY = DECORATIVES.register("orcish_foundry",
            (settings) -> new BlockItem(SmithingBlocks.ORCISH_FOUNDRY, settings), new Item.Settings());

    public static final Item STONE_ANVIL = DECORATIVES.register("stone_anvil",
            (settings) -> new BlockItem(SmithingBlocks.STONE_ANVIL, settings), new Item.Settings());

    public static final Item TREATED_ANVIL = DECORATIVES.register("treated_anvil",
            (settings) -> new BlockItem(SmithingBlocks.TREATED_ANVIL, settings), new Item.Settings());
    public static final Item DWARVEN_TREATED_ANVIL = DECORATIVES.register("dwarven_treated_anvil",
            (settings) -> new BlockItem(SmithingBlocks.DWARVEN_TREATED_ANVIL, settings), new Item.Settings());
    public static final Item ELVEN_TREATED_ANVIL = DECORATIVES.register("elven_treated_anvil",
            (settings) -> new BlockItem(SmithingBlocks.ELVEN_TREATED_ANVIL, settings), new Item.Settings());
    public static final Item ORCISH_TREATED_ANVIL = DECORATIVES.register("orcish_treated_anvil",
            (settings) -> new BlockItem(SmithingBlocks.ORCISH_TREATED_ANVIL, settings), new Item.Settings());
    public static final Item BELLOWS = DECORATIVES.register("bellows",
            (settings) -> new BlockItem(SmithingBlocks.BELLOWS, settings), new Item.Settings());
    public static final Item QUENCHING_BARREL = DECORATIVES.register("quenching_barrel",
            (settings) -> new BlockItem(SmithingBlocks.QUENCHING_BARREL, settings), new Item.Settings());

    public static final Item CRUCIBLE_TONGS = TOOLS.register("crucible_tongs", CrucibleTongsItem::new, new Item.Settings().maxCount(1));

    public static List<Item> smithingHammers = new ArrayList<>();

    public static final Item COPPER_SMITHING_HAMMER = registerHammer("copper_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.COPPER_HAMMER, -3.5f), new Item.Settings().enchantable(8));
    public static final Item BRONZE_SMITHING_HAMMER = registerHammer("bronze_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.BRONZE_HAMMER, -3.35f), new Item.Settings().enchantable(10));
    public static final Item BRASS_SMITHING_HAMMER = registerHammer("brass_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.BRASS_HAMMER, -3.35f), new Item.Settings().enchantable(10));
    public static final Item CRUDE_SMITHING_HAMMER = registerHammer("crude_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.CRUDE_HAMMER, -3.35f), new Item.Settings().enchantable(10));

    public static final Item SMITHING_HAMMER = registerHammer("smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.STEEL_HAMMER, -3.2f), new Item.Settings().enchantable(12));
    public static final Item NOBLE_SMITHING_HAMMER = registerHammer("noble_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.NOBLE_STEEL_HAMMER, -3.0f), new Item.Settings().enchantable(15));

    public static final Item DWARVEN_SMITHING_HAMMER = registerHammer("dwarven_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.KHAZAD_STEEL_HAMMER, -3.2f), new Item.Settings().enchantable(12));
    public static final Item DWARVEN_NOBLE_SMITHING_HAMMER = registerHammer("dwarven_noble_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.KHAZAD_NOBLE_STEEL_HAMMER, -3.0f), new Item.Settings().enchantable(15));

    public static final Item ELVEN_SMITHING_HAMMER = registerHammer("elven_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.EDHEL_STEEL_HAMMER, -3.2f), new Item.Settings().enchantable(12));
    public static final Item ELVEN_NOBLE_SMITHING_HAMMER = registerHammer("elven_noble_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.EDHEL_NOBLE_STEEL_HAMMER, -3.0f), new Item.Settings().enchantable(15));

    public static final Item ORCISH_SMITHING_HAMMER = registerHammer("orcish_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.BURZUM_STEEL_HAMMER, -3.2f), new Item.Settings().enchantable(12));
    public static final Item ORCISH_ELITE_SMITHING_HAMMER = registerHammer("orcish_elite_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.BURZUM_NOBLE_STEEL_HAMMER, -3.0f), new Item.Settings().enchantable(15));

    public static final Item MITHRIL_SMITHING_HAMMER = registerHammer("mithril_smithing_hammer",
            (settings) -> new SmithingHammerItem(settings, ToolMaterialsME.MITHRIL_HAMMER, -2.5f), new Item.Settings().enchantable(20)
                    .component(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE));

    private static final ItemRegistrar RESOURCES = ItemRegistrar.forGroup(ItemGroupsME.RESOURCES_CONTENTS);
    public static final Item OIL_BUCKET = registerSimple(RESOURCES.register("oil_bucket", Item::new,
            new Item.Settings().recipeRemainder(Items.BUCKET).maxCount(1)));
    public static final Item OIL_BOTTLE = registerSimple(RESOURCES.register("oil_bottle",
            net.sevenstars.middleearth.features.smithing.item.OilBottleItem::new,
            new Item.Settings().maxDamage(net.sevenstars.middleearth.features.smithing.item.OilBottleItem.QUENCHES)));

    static {
        // named "Bottle of Oil" in TranslationEntries.manualEntries rather than from its id
        net.sevenstars.middleearth.datageneration.content.TranslationEntries.itemEntries.remove(OIL_BOTTLE);
    }

    private static Item registerSimple(Item item) {
        SimpleItemModel.items.add(item);
        return item;
    }

    private static Item registerHammer(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = TOOLS.register(name, factory, settings);
        SimpleHandheldItemModel.items.add(item);
        smithingHammers.add(item);
        return item;
    }
}
