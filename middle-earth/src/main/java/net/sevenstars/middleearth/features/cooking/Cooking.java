package net.sevenstars.middleearth.features.cooking;

import net.sevenstars.middleearth.common.feature.Feature;

public class Cooking implements Feature {
    @Override
    public void register() {
        CookingRecipes.register();
        Feature.load(CookingBlocks.class, net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.class, net.sevenstars.middleearth.features.farming.stake.StakedCrops.class, net.sevenstars.middleearth.features.cooking.salt.SaltBlocks.class, CookingBlockEntities.class);
        net.sevenstars.middleearth.features.cooking.pot.PotClicks.register();
        net.sevenstars.middleearth.features.cooking.spit.RoastingSpitBlock.register();
        Feature.load(net.sevenstars.middleearth.features.cooking.herb.HerbBlocks.class);
        Feature.load(net.sevenstars.middleearth.features.cooking.bowl.Bowls.class);
        net.sevenstars.middleearth.features.cooking.bowl.SetBowlBlock.register();
        Feature.load(net.sevenstars.middleearth.features.cooking.barley.BarleyBlocks.class, net.sevenstars.middleearth.features.cooking.barley.BarleyItems.class);
        net.sevenstars.middleearth.features.cooking.barley.BarleyItems.register();
        Feature.load(net.sevenstars.middleearth.features.cooking.berry.BerryBlocks.class, net.sevenstars.middleearth.features.cooking.berry.BerryItems.class);
        net.sevenstars.middleearth.features.cooking.berry.BerryItems.register();
        Feature.load(net.sevenstars.middleearth.features.cooking.orchard.OrchardItems.class);
        Feature.load(net.sevenstars.middleearth.features.cooking.lembas.LembasBlocks.class, net.sevenstars.middleearth.features.cooking.lembas.LembasItems.class);
        net.sevenstars.middleearth.features.cooking.lembas.LembasItems.register();
        Feature.load(net.sevenstars.middleearth.features.cooking.caraway.CarawayBlocks.class, net.sevenstars.middleearth.features.cooking.caraway.CarawayItems.class);
        Feature.load(net.sevenstars.middleearth.features.cooking.showpiece.Showpieces.class);
        Feature.load(CookingItems.class, net.sevenstars.middleearth.features.cooking.brew.BrewItems.class, net.sevenstars.middleearth.features.cooking.brew.BrewEffects.class, net.sevenstars.middleearth.features.cooking.brew.Dorwinion.class,
                net.sevenstars.middleearth.features.cooking.herb.HerbItems.class, net.sevenstars.middleearth.features.cooking.herb.Seasoning.class);
        Feature.load(net.sevenstars.middleearth.features.cooking.cheese.Cheese.class);
        Feature.load(net.sevenstars.middleearth.features.cooking.plantation.PlantationBlocks.class, net.sevenstars.middleearth.features.cooking.plantation.PlantationItems.class,
                net.sevenstars.middleearth.features.cooking.bakery.BakeryItems.class);
        net.sevenstars.middleearth.features.cooking.brew.KegBlock.register();
        net.sevenstars.middleearth.features.cooking.brew.KegSignPayload.register();
        CookingWorldgen.register();
    }
}
