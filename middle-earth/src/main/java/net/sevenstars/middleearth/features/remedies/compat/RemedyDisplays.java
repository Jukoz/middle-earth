package net.sevenstars.middleearth.features.remedies.compat;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.features.cooking.brew.BrewItems;
import net.sevenstars.middleearth.features.cooking.brew.DrinkVesselItem;
import net.sevenstars.middleearth.features.cooking.compat.CookingDisplay;
import net.sevenstars.middleearth.features.cooking.herb.Herb;
import net.sevenstars.middleearth.features.cooking.herb.HerbItems;
import net.sevenstars.middleearth.features.entjars.EntJars;
import net.sevenstars.middleearth.features.remedies.PoulticeRecipe;
import net.sevenstars.middleearth.features.remedies.Remedies;
import net.sevenstars.middleearth.features.wildlife.EastPlants;
import net.sevenstars.middleearth.item.ResourceItemsME;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * REI pages for the remedies and the Ent-jars, drawn with the cooking stations' page: each herb ground to a paste (or
 * athelas to the salve), paste and fabric bound into poultices, and the two draughts an Ent-jar brews in Fangorn.
 */
public final class RemedyDisplays {
    public static final CategoryIdentifier<CookingDisplay> MORTAR = CategoryIdentifier.of(MiddleEarth.MOD_ID, "mortar_and_pestle");
    public static final CategoryIdentifier<CookingDisplay> ENT_JAR = CategoryIdentifier.of(MiddleEarth.MOD_ID, "ent_jar");
    private static final String NOTE = "rei." + MiddleEarth.MOD_ID + ".";

    private RemedyDisplays() {}

    public static void register(ServerDisplayRegistry registry, MinecraftServer server) {
        List<Item> herbs = new ArrayList<>();
        for (Herb herb : Herb.values()) {
            herbs.add(HerbItems.FRESH.get(herb));
            herbs.add(HerbItems.DRIED.get(herb));
        }
        herbs.add(EastPlants.MEADOWSWEET.asItem());
        List<ItemStack> pastes = new ArrayList<>();
        for (Item herb : herbs) {
            ItemStack paste = stamped(Remedies.HERB_PASTE, herb);
            pastes.add(paste);
            registry.add(new CookingDisplay(MORTAR.getIdentifier(), List.of(EntryIngredients.of(herb)), List.of(EntryIngredients.of(paste)),
                NOTE + "mortar.paste", List.of()));
        }
        Item athelas = NatureBlockRegistryME.ATHELAS.asItem();
        registry.add(new CookingDisplay(MORTAR.getIdentifier(), List.of(EntryIngredients.of(athelas)),
            List.of(EntryIngredients.of(stamped(Remedies.SALVE, athelas))), NOTE + "mortar.salve", List.of()));
        // the poultice is a special crafting recipe, so REI can't read it on its own
        List<ItemStack> poultices = pastes.stream().map(paste -> {
            ItemStack poultice = new ItemStack(Remedies.POULTICE, PoulticeRecipe.YIELD);
            poultice.set(Remedies.HERBS, paste.get(Remedies.HERBS));
            return poultice;
        }).toList();
        registry.add(new CookingDisplay(MORTAR.getIdentifier(), List.of(EntryIngredients.ofItemStacks(pastes), EntryIngredients.of(ResourceItemsME.FABRIC)),
            List.of(EntryIngredients.ofItemStacks(poultices)), NOTE + "poultice", List.of(String.valueOf(PoulticeRecipe.YIELD))));

        for (String draught : List.of("deep_root_ent_draught", "clear_spring_ent_draught")) {
            ItemStack cup = DrinkVesselItem.fill(new ItemStack(BrewItems.WOODEN_CUP), server.getOverworld(),
                new BrewContents(MiddleEarth.id(draught), 0, Optional.empty(), Optional.empty(), Optional.empty()));
            registry.add(new CookingDisplay(ENT_JAR.getIdentifier(), List.of(EntryIngredients.of(EntJars.ENT_JAR_ITEM), EntryIngredients.of(net.minecraft.item.Items.WATER_BUCKET)),
                List.of(EntryIngredients.of(cup)), NOTE + "ent_jar." + draught, List.of()));
        }
    }

    private static ItemStack stamped(Item item, Item herb) {
        ItemStack stack = new ItemStack(item);
        stack.set(Remedies.HERBS, List.of(Registries.ITEM.getId(herb)));
        return stack;
    }
}
