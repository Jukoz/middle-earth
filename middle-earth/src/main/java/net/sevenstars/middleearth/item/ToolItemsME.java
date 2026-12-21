package net.sevenstars.middleearth.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Unit;
import net.sevenstars.middleearth.utils.ItemTagsME;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.datageneration.content.models.SimpleBigItemModel;
import net.sevenstars.middleearth.datageneration.content.models.SimpleHandheldItemModel;
import net.sevenstars.middleearth.item.items.PipeItem;
import net.sevenstars.middleearth.features.smithing.item.SmithingHammerItem;
import net.sevenstars.middleearth.item.dataComponents.RingForgingDataComponent;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.items.gems.GemCut;
import net.sevenstars.middleearth.item.dataComponents.InscriptionScrollDataComponent;
import net.sevenstars.middleearth.item.items.rings.InscriptionScrollItem;
import net.sevenstars.middleearth.item.items.rings.LorePageItem;
import net.sevenstars.middleearth.item.items.rings.RingItem;
import net.sevenstars.middleearth.item.items.rings.RingLoreTomeItem;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import net.sevenstars.middleearth.resources.datas.rings.RingScrollTier;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.util.Rarity;
import net.sevenstars.middleearth.item.items.weapons.CustomAxeWeaponItem;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.item.utils.ToolMaterialsME;
import net.sevenstars.middleearth.registries.RegistryAliasesME;
import net.sevenstars.middleearth.registries.content.gems.GemTypeRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingCurseRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingMetalRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingThemeRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingWordRegistry;
import net.sevenstars.middleearth.resources.datas.gems.GemType;
import net.sevenstars.middleearth.resources.datas.rings.RingCurse;
import net.sevenstars.middleearth.resources.datas.rings.RingMetal;
import net.sevenstars.middleearth.resources.datas.rings.RingTheme;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.registries.content.rings.RingLoreTomeRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;

public class ToolItemsME {
    /**
     * Middle-earth mod Tool Items registry
     */

    private static final int IRON_DAMAGE = 1;
    private static final int IRON_AXE_DAMAGE = IRON_DAMAGE + 5;
    private static final int IRON_PICKAXE_DAMAGE = IRON_DAMAGE - 1;
    private static final int IRON_HOE_DAMAGE = IRON_DAMAGE - 2;
    private static final float IRON_ATTACK_SPEED = -2.5f;
    private static final float IRON_AXE_ATTACK_SPEED = -3.1f;
    private static final float IRON_HOE_ATTACK_SPEED = -2f;

    public static final Item BRONZE_CHISEL = registerItemHandheld("bronze_chisel",
            Item::new, new Item.Settings().maxCount(1).repairable(ItemTagsME.BRONZE_TOOL_MATERIALS)
                    .component(DataComponentTypes.MAX_DAMAGE, 2));
    public static final Item IRON_CHISEL = registerItemHandheld("iron_chisel",
            Item::new, new Item.Settings().maxCount(1).repairable(ItemTags.IRON_TOOL_MATERIALS)
                    .component(DataComponentTypes.MAX_DAMAGE, 4));
    public static final Item STEEL_CHISEL = registerItemHandheld("steel_chisel",
            Item::new, new Item.Settings().maxCount(1).repairable(ItemTagsME.STEEL_TOOL_MATERIALS)
                    .component(DataComponentTypes.MAX_DAMAGE, 16));
    public static final Item MITHRIL_CHISEL = registerItemHandheld("mithril_chisel",
            Item::new, new Item.Settings().maxCount(1));

    public static final Item BRONZE_PICKAXE = registerItemHandheld("bronze_pickaxe",
            Item::new, new Item.Settings().pickaxe(ToolMaterialsME.BRONZE, 0.5f, -2.8f));
    public static final Item BRASS_PICKAXE = registerItemHandheld("brass_pickaxe",
            Item::new, new Item.Settings().pickaxe(ToolMaterialsME.BRASS, 0.5f, -2.8f));
    public static final Item BRONZE_AXE = registerItemHandheld("bronze_axe",
            (settings) -> new CustomAxeWeaponItem(ToolMaterialsME.BRONZE, settings), new Item.Settings());
    public static final Item BRASS_AXE = registerItemHandheld("brass_axe",
            (settings) -> new CustomAxeWeaponItem(ToolMaterialsME.BRASS, settings), new Item.Settings());
    public static final Item BRONZE_SHOVEL = registerItemHandheld("bronze_shovel",
            (settings) -> new ShovelItem(ToolMaterialsME.BRONZE, 1.5f, -3.0f, settings), new Item.Settings());
    public static final Item BRASS_SHOVEL = registerItemHandheld("brass_shovel",
            (settings) -> new ShovelItem(ToolMaterialsME.BRASS, 1.5f, -3.0f, settings), new Item.Settings());
    public static final Item BRONZE_HOE = registerItemHandheld("bronze_hoe",
            (settings) -> new HoeItem(ToolMaterialsME.BRONZE, -2.0f, -1.0f, settings), new Item.Settings());
    public static final Item BRASS_HOE = registerItemHandheld("brass_hoe",
            (settings) -> new HoeItem(ToolMaterialsME.BRASS, -2.0f, -1.0f, settings), new Item.Settings());

    public static final Item CRUDE_PICKAXE = registerItemHandheld("crude_pickaxe",
            Item::new, new Item.Settings().pickaxe(ToolMaterialsME.CRUDE, 0.5f, -2.8f));
    public static final Item CRUDE_AXE = registerItemDualModel("crude_axe",
            (settings) -> new AxeItem(ToolMaterialsME.CRUDE, 6.0f, -3.0f, settings), new Item.Settings());
    public static final Item CRUDE_SHOVEL = registerItemHandheld("crude_shovel",
            (settings) -> new ShovelItem(ToolMaterialsME.CRUDE, 1.5f, -3.0f, settings), new Item.Settings());
    public static final Item CRUDE_HOE = registerItemHandheld("crude_hoe",
            (settings) -> new HoeItem(ToolMaterialsME.CRUDE, -2.0f, -1.0f, settings), new Item.Settings());

    public static final Item STEEL_PICKAXE = registerItemHandheld("steel_pickaxe",
            Item::new, new Item.Settings().pickaxe(ToolMaterialsME.STEEL, 1.0f, -2.8f));
    public static final Item STEEL_AXE = registerItemDualModel("steel_axe",
            (settings) -> new CustomAxeWeaponItem(ToolMaterialsME.STEEL, settings), new Item.Settings());
    public static final Item STEEL_SHOVEL = registerItemHandheld("steel_shovel",
            (settings) -> new ShovelItem(ToolMaterialsME.STEEL, 1.5f, -3.0f, settings), new Item.Settings());
    public static final Item STEEL_HOE = registerItemHandheld("steel_hoe",
            (settings) -> new HoeItem(ToolMaterialsME.STEEL, -2.0f, -1.0f, settings), new Item.Settings());

    public static final Item BURZUM_STEEL_PICKAXE = registerItemHandheld("burzum_steel_pickaxe",
            Item::new, new Item.Settings().pickaxe(ToolMaterialsME.BURZUM_STEEL, 1.0f, -2.8f));
    public static final Item BURZUM_STEEL_AXE = registerItemDualModel("burzum_steel_axe",
            (settings) -> new CustomAxeWeaponItem(ToolMaterialsME.BURZUM_STEEL, settings), new Item.Settings());
    public static final Item BURZUM_STEEL_SHOVEL = registerItemHandheld("burzum_steel_shovel",
            (settings) -> new ShovelItem(ToolMaterialsME.BURZUM_STEEL, 1.5f, -3.0f, settings), new Item.Settings());
    public static final Item BURZUM_STEEL_HOE = registerItemHandheld("burzum_steel_hoe",
            (settings) -> new HoeItem(ToolMaterialsME.BURZUM_STEEL, -2.0f, -1.0f, settings), new Item.Settings());

    public static final Item EDHEL_STEEL_PICKAXE = registerItemHandheld("edhel_steel_pickaxe",
            Item::new, new Item.Settings().pickaxe(ToolMaterialsME.EDHEL_STEEL, 1.0f, -2.8f));
    public static final Item EDHEL_STEEL_AXE = registerItemDualModel("edhel_steel_axe",
            (settings) -> new AxeItem(ToolMaterialsME.EDHEL_STEEL, 6.0f, -3.0f, settings), new Item.Settings());
    public static final Item EDHEL_STEEL_SHOVEL = registerItemHandheld("edhel_steel_shovel",
            (settings) -> new ShovelItem(ToolMaterialsME.EDHEL_STEEL, 1.5f, -3.0f, settings), new Item.Settings());
    public static final Item EDHEL_STEEL_HOE = registerItemHandheld("edhel_steel_hoe",
            (settings) -> new HoeItem(ToolMaterialsME.EDHEL_STEEL, -2.0f, -1.0f, settings), new Item.Settings());
    
    public static final Item KHAZAD_STEEL_PICKAXE = registerItemHandheld("khazad_steel_pickaxe",
            Item::new, new Item.Settings().pickaxe(ToolMaterialsME.KHAZAD_STEEL, 1.0f, -2.8f));
    public static final Item KHAZAD_STEEL_AXE = registerItemHandheld("khazad_steel_axe",
            (settings) -> new AxeItem(ToolMaterialsME.KHAZAD_STEEL, 6.0f, -3.0f, settings), new Item.Settings());
    public static final Item KHAZAD_STEEL_SHOVEL = registerItemHandheld("khazad_steel_shovel",
            (settings) -> new ShovelItem(ToolMaterialsME.KHAZAD_STEEL, 1.5f, -3.0f, settings), new Item.Settings());
    public static final Item KHAZAD_STEEL_HOE = registerItemHandheld("khazad_steel_hoe",
            (settings) -> new HoeItem(ToolMaterialsME.KHAZAD_STEEL, -2.0f, -1.0f, settings), new Item.Settings());

    public static final Item MITHRIL_PICKAXE = registerItemHandheld("mithril_pickaxe",
            Item::new, new Item.Settings().fireproof().pickaxe(ToolMaterialsME.MITHRIL, 1.0f, -2.7f)
                    .component(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE));
    public static final Item MITHRIL_AXE = registerItemDualModel("mithril_axe",
            (settings) -> new CustomAxeWeaponItem(ToolMaterialsME.MITHRIL, settings), new Item.Settings().fireproof()
                    .component(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE));
    public static final Item MITHRIL_SHOVEL = registerItemHandheld("mithril_shovel",
            (settings) -> new ShovelItem(ToolMaterialsME.MITHRIL, 1.5f, -3.0f, settings), new Item.Settings().fireproof()
                    .component(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE));
    public static final Item MITHRIL_HOE = registerItemHandheld("mithril_hoe",
            (settings) -> new HoeItem(ToolMaterialsME.MITHRIL, -2.0f, 1.0f, settings), new Item.Settings().fireproof()
                    .component(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE));

    public static final Item PIPE = registerItem2dGUI3dPerson("pipe",
            (settings) -> new PipeItem(settings, 3), new Item.Settings().maxCount(1));
    public static final Item CLAY_PIPE = registerItem2dGUI3dPerson("clay_pipe",
            (settings) -> new PipeItem(settings, 3), new Item.Settings().maxCount(1));
    public static final Item RIVERBEND_PIPE = registerItem2dGUI3dPerson("riverbend_pipe",
            (settings) -> new PipeItem(settings, 3 ), new Item.Settings().maxCount(1));
    public static final Item BRIMMINGBEND_PIPE = registerItem2dGUI3dPerson("brimmingbend_pipe",
            (settings) -> new PipeItem(settings, 5), new Item.Settings().maxCount(1));
    public static final Item LONGBOTTOM_PIPE = registerItem2dGUI3dPerson("longbottom_pipe",
            (settings) -> new PipeItem(settings, 5), new Item.Settings().maxCount(1));

    public static final Item RING = registerItem(new RingItem(new Item.Settings().registryKey(BlockRegistryME.keyOfItem("ring"))), "ring");
    // copper tongs wear like the copper smithing hammer; steel tongs never wear and are the only ones that grip rings
    public static final Item COPPER_SMITHING_TONGS = tongs("copper_smithing_tongs", "Copper Smithing Tongs",
            new Item.Settings().maxDamage(ToolMaterialsME.COPPER_HAMMER.durability()));
    public static final Item STEEL_SMITHING_TONGS = tongs("steel_smithing_tongs", "Steel Smithing Tongs",
            new Item.Settings().maxCount(1));

    private static Item tongs(String name, String title, Item.Settings settings) {
        Item item = new RefineryTongsItem(settings.registryKey(BlockRegistryME.keyOfItem(name)));
        ItemGroupsME.TOOLS_CONTENTS.add(item.getDefaultStack());
        TranslationEntries.manualEntries.put("item." + MiddleEarth.MOD_ID + "." + name, title);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        return Registry.register(Registries.ITEM, BlockRegistryME.keyOfItem(name), item);
    }

    static {
        ItemGroupsME.TOOLS_CONTENTS.add(ring(RingMetalRegistry.COPPER, 64, -40));
        ItemGroupsME.TOOLS_CONTENTS.add(ring(RingMetalRegistry.IRON, 75, 0));
        ItemGroupsME.TOOLS_CONTENTS.add(ring(RingMetalRegistry.SILVER, 83, 30));
        ItemGroupsME.TOOLS_CONTENTS.add(ring(RingMetalRegistry.GOLD, 87, -60));
        ItemGroupsME.TOOLS_CONTENTS.add(ring(RingMetalRegistry.MITHRIL, 95, 85));
        ItemStack heated = ring(RingMetalRegistry.GOLD, 87, -60);
        heated.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(100));
        ItemGroupsME.TOOLS_CONTENTS.add(heated);
        ItemGroupsME.TOOLS_CONTENTS.add(gemRing(RingMetalRegistry.COPPER, 64, -40, GemTypeRegistry.BERYL, GemCut.RADIANT, 55));
        ItemGroupsME.TOOLS_CONTENTS.add(gemRing(RingMetalRegistry.GOLD, 87, -60, GemTypeRegistry.RUBY, GemCut.PEAR, 81));
        ItemGroupsME.TOOLS_CONTENTS.add(gemRing(RingMetalRegistry.MITHRIL, 95, 85, GemTypeRegistry.SAPPHIRE, GemCut.HEXAGON, 94));
        ItemGroupsME.TOOLS_CONTENTS.add(inscribedRing(RingMetalRegistry.SILVER, 83, 70, RingThemeRegistry.SINDARIN,
                List.of(new RingForgingDataComponent.Inscribed(RingWordRegistry.SIGHT, 1)), List.of()));
        ItemGroupsME.TOOLS_CONTENTS.add(inscribedRing(RingMetalRegistry.COPPER, 64, -25, RingThemeRegistry.KHUZDUL,
                List.of(new RingForgingDataComponent.Inscribed(RingWordRegistry.LUCK, 1)), List.of(RingCurseRegistry.MARKED, RingCurseRegistry.SUNBANE)));
    }

    public static final Item INSCRIPTION_SCROLL = registerRingLore("inscription_scroll",
            InscriptionScrollItem::new, new Item.Settings().maxCount(1));
    public static final Item LOST_LORE_PAGE = registerRingLore("lost_lore_page",
            LorePageItem::new, new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON));
    public static final Item RING_LORE_TOME = registerRingLore("ring_lore_tome",
            RingLoreTomeItem::new, new Item.Settings().maxCount(1).rarity(Rarity.RARE)
                    .component(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT));

    static {
        for (RingScrollTier tier : RingScrollTier.values()) {
            ItemGroupsME.TOOLS_CONTENTS.add(InscriptionScrollItem.of(INSCRIPTION_SCROLL, InscriptionScrollDataComponent.blank(tier)));
        }
        for (RegistryKey<RingLorePage> page : RingLorePageRegistry.ALL) {
            ItemGroupsME.TOOLS_CONTENTS.add(LorePageItem.of(LOST_LORE_PAGE, page));
        }
        for (RegistryKey<RingLoreTome> tome
                : RingLoreTomeRegistry.ALL) {
            ItemGroupsME.TOOLS_CONTENTS.add(RingLoreTomeItem.of(RING_LORE_TOME, tome));
        }
    }

    /** Ring-lore items are named in RingTranslations rather than from their ids. */
    private static Item registerRingLore(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = factory.apply(settings.registryKey(BlockRegistryME.keyOfItem(name)));
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        return Registry.register(Registries.ITEM, BlockRegistryME.keyOfItem(name), item);
    }

    private static ItemStack inscribedRing(RegistryKey<RingMetal> metal, int purity, int polarity, RegistryKey<RingTheme> theme,
                                           List<RingForgingDataComponent.Inscribed> words, List<RegistryKey<RingCurse>> curses) {
        ItemStack stack = new ItemStack(RING);
        stack.set(DataComponentTypesME.RING_METAL, metal);
        stack.set(DataComponentTypesME.RING_FORGING, new RingForgingDataComponent(purity, Optional.of(78), Optional.of(72),
                polarity, words.stream().mapToInt(RingForgingDataComponent.Inscribed::fea).sum(), Optional.of(theme), words, Optional.empty(), curses));
        return stack;
    }

    public static ItemStack ring(RegistryKey<RingMetal> metal, int purity, int polarity) {
        ItemStack stack = new ItemStack(RING);
        stack.set(DataComponentTypesME.RING_METAL, metal);
        stack.set(DataComponentTypesME.RING_FORGING, RingForgingDataComponent.refined(purity, polarity, 0));
        return stack;
    }

    private static ItemStack gemRing(RegistryKey<RingMetal> metal, int purity, int polarity,
                                     RegistryKey<GemType> gemType, GemCut cut, int gemQuality) {
        ItemStack stack = ring(metal, purity, polarity);
        stack.set(DataComponentTypesME.GEM_TYPE, gemType);
        stack.apply(DataComponentTypesME.RING_FORGING, null,
                forging -> forging.withGem(new RingForgingDataComponent.Gem(cut, gemQuality)));
        return stack;
    }

    private static Item registerItemHandheld(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = (Item)factory.apply(settings.registryKey(BlockRegistryME.keyOfItem(name)));
        ItemGroupsME.TOOLS_CONTENTS.add(item.getDefaultStack());
        SimpleHandheldItemModel.items.add(item);
        return registerItem(item, name);
    }

    private static Item registerItemDualModel(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = (Item)factory.apply(settings.registryKey(BlockRegistryME.keyOfItem(name)));
        ItemGroupsME.TOOLS_CONTENTS.add(item.getDefaultStack());
        SimpleBigItemModel.items.add(item);
        return registerItem(item, name);
    }
    
    public static Item registerItem2dGUI3dPerson(String name, Function<Item.Settings, Item> factory, Item.Settings settings){
        Item item = (Item)factory.apply(settings.registryKey(BlockRegistryME.keyOfItem(name)));
        SimpleBigItemModel.genericItems.add(item);
        ItemGroupsME.TOOLS_CONTENTS.add(item.getDefaultStack());
        return registerItem(item, name);
    }

    private static Item registerItem(Item item, String name){
        TranslationEntries.itemEntries.add(item);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        return Registry.register(Registries.ITEM, BlockRegistryME.keyOfItem(name), item);
    }

    public static void registerModItems() {
        MiddleEarth.LOGGER.logDebugMsg("Registering Mod Tool Items for " + MiddleEarth.MOD_ID);
    }

}
