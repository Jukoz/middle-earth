package net.sevenstars.of_beasts_and_wild_things.item;

import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.sevenstars.of_beasts_and_wild_things.OfBeastsAndWildThings;
import net.sevenstars.of_beasts_and_wild_things.datageneration.content.TranslationEntries;
import net.sevenstars.of_beasts_and_wild_things.datageneration.models.SimpleItemModels;
import net.sevenstars.of_beasts_and_wild_things.entity.EntitiesWT;

import java.util.function.Function;


public class EggItemsWT {

    // Animals
    public static final Item DEER_SPAWN_EGG = registerItem("deer_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesWT.DEER)), new Item.Settings());
    public static final Item SWAN_SPAWN_EGG = registerItem("swan_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesWT.SWAN)), new Item.Settings());
    public static final Item PHEASANT_SPAWN_EGG = registerItem("pheasant_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesWT.PHEASANT)), new Item.Settings());
    public static final Item DUCK_SPAWN_EGG = registerItem("duck_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesWT.DUCK)), new Item.Settings());
    public static final Item GOOSE_SPAWN_EGG = registerItem("goose_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesWT.GOOSE)), new Item.Settings());
    public static final Item SNAIL_SPAWN_EGG = registerItem("snail_spawn_egg",
            (settings) -> new SpawnEggItem(settings.spawnEgg(EntitiesWT.SNAIL)), new Item.Settings());

    public static RegistryKey<Item> keyOfItem(String idPath) {
        return RegistryKey.of(RegistryKeys.ITEM, OfBeastsAndWildThings.id(idPath));
    }

    private static Item registerItem(String idPath, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = factory.apply(settings.registryKey(keyOfItem(idPath)));
        ItemGroupsWT.SPAWN_EGGS_CONTENTS.add(item.getDefaultStack());
        SimpleItemModels.items.add(item);
        TranslationEntries.itemEntries.add(item);
        return Registry.register(Registries.ITEM, OfBeastsAndWildThings.id(idPath), item);
    }

    public static void register() {
        OfBeastsAndWildThings.logRegistryMsg("Egg Items");
    }
}
