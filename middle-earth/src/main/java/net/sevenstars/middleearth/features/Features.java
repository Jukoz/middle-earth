package net.sevenstars.middleearth.features;

import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.smithing.Smithing;
import net.sevenstars.middleearth.features.cooking.Cooking;
import net.sevenstars.middleearth.features.storage.Storage;
import net.sevenstars.middleearth.features.inscription.Inscription;
import net.sevenstars.middleearth.features.artisan.Artisan;
import net.sevenstars.middleearth.features.farming.Farming;
import net.sevenstars.middleearth.features.world.WorldUpdate;
import net.sevenstars.middleearth.features.crystals.LuminousCrystals;

import java.util.List;

public class Features {
    // This order is the creative tab order
    public static final List<Feature> ALL = List.of(
            new Smithing(),
            new Cooking(),
            new Storage(),
            new Inscription(),
            new Artisan(),
            new Farming(),
            new WorldUpdate(),
            new net.sevenstars.middleearth.features.wildlife.Wildlife(),
            new net.sevenstars.middleearth.features.deepcreatures.DeepCreatures(),
            new LuminousCrystals(),
            new net.sevenstars.middleearth.features.dunes.Dunes(),
            new net.sevenstars.middleearth.features.barrows.Barrows(),
            new net.sevenstars.middleearth.features.carving.StoneCarvings(),
            new net.sevenstars.middleearth.features.khand.Khand(),
            new net.sevenstars.middleearth.features.water.ice.WaterIce(),
            new net.sevenstars.middleearth.features.entjars.EntJars(),
            new net.sevenstars.middleearth.features.remedies.Remedies(),
            new net.sevenstars.middleearth.features.drinks.DrinkIngredients(),
            new net.sevenstars.middleearth.features.drinks.Drinks(),
            new net.sevenstars.middleearth.features.dishes.DishIngredients(),
            new net.sevenstars.middleearth.features.dishes.Dishes(),
            new net.sevenstars.middleearth.features.instruments.Instruments(),
            new net.sevenstars.middleearth.features.boardgames.BoardGames()
    );
}
