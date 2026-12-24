package net.sevenstars.middleearth.item;

import net.sevenstars.middleearth.common.registration.RegistrationLists;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.registries.RegistryAliasesME;

import java.util.function.Function;


public class EggItemsME {

    /**
     * Middle-earth mod Spawn Eggs registry
     */


    public static final Item BROADHOOF_GOAT_SPAWN_EGG = registerItem("broadhoof_goat_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.BROADHOOF_GOAT)), new Item.Settings());

    public static final Item GREAT_HORN_SPAWN_EGG = registerItem("great_horn_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.GREAT_HORN)), new Item.Settings());

    public static final Item WARG_SPAWN_EGG = registerItem("warg_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.WARG)), new Item.Settings());

    public static final Item GAURHOTH_SPAWN_EGG = registerItem("gaurhoth_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.GAURHOTH)), new Item.Settings());

    public static final Item STONE_TROLL_SPAWN_EGG = registerItem("stone_troll_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.STONE_TROLL)), new Item.Settings());

    public static final Item SNOW_TROLL_SPAWN_EGG = registerItem("snow_troll_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.SNOW_TROLL)), new Item.Settings());
    public static final Item CAVE_TROLL_SPAWN_EGG = registerItem("cave_troll_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.CAVE_TROLL)), new Item.Settings());

    public static final Item SHELOBITE_LARVA_SPAWN_EGG = registerItem("shelobite_larva_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.SHELOBITE_LARVA)), new Item.Settings());
    public static final Item SHELOBITE_SCUTTLER_SPAWN_EGG = registerItem("shelobite_scuttler_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.SHELOBITE_SCUTTLER)), new Item.Settings());
    public static final Item SHELOBITE_SPAWN_SPAWN_EGG = registerItem("spawn_of_shelob_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.SPAWN_OF_SHELOB)), new Item.Settings());
    public static final Item BARROW_WIGHT_SPAWN_EGG = registerItem("barrow_wight_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.BARROW_WIGHT)), new Item.Settings());
    public static final Item BARROW_WIGHT_ENCHANTER_SPAWN_EGG = registerItem("barrow_wight_enchanter_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.BARROW_WIGHT_ENCHANTER)), new Item.Settings());
    public static final Item HIMRING_GHOST_SPAWN_EGG = registerItem("himring_ghost_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.HIMRING_GHOST)), new Item.Settings());

    // Npcs
    public static final Item NPC_SPAWN_EGG = registerSpecialEgg("npc_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesME.NPC)), new Item.Settings());

    private static Item registerItem(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = (Item)factory.apply(settings.registryKey(BlockRegistryME.keyOfItem(name)));
        ItemGroupsME.SPAWN_EGGS_CONTENTS.add(item.getDefaultStack());
        RegistrationLists.SIMPLE_ITEM_MODELS.add(item);
        TranslationEntries.itemEntries.add(item);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        return Registry.register(Registries.ITEM, Identifier.of(MiddleEarth.MOD_ID, name), item);
    }
    private static Item registerSpecialEgg(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = (Item)factory.apply(settings.registryKey(BlockRegistryME.keyOfItem(name)));
        ItemGroupsME.SPAWN_EGGS_CONTENTS.add(item.getDefaultStack());
        TranslationEntries.itemEntries.add(item);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        return Registry.register(Registries.ITEM, Identifier.of(MiddleEarth.MOD_ID, name), item);
    }

    public static void registerModItems() {
        MiddleEarth.LOGGER.logDebugMsg("Registering Mod Egg Items for " + MiddleEarth.MOD_ID);

        TranslationEntries.spawnEggEntries.add(MiddleEarth.id("npc_random_spawn_egg"));
    }
}
