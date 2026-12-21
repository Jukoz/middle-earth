package net.sevenstars.middleearth.features.cooking.block.plate;

import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.HashMap;

public class PlateFoodModels {
    public static HashMap<Identifier, Identifier> plateModels;

    public static Identifier getPlateIdentifier(Identifier itemIdentifier) {
        if(plateModels.containsKey(itemIdentifier)) {
            return plateModels.get(itemIdentifier);
        }
        return itemIdentifier;
    }

    public static void addVanillaModel(String name) {
        plateModels.put(Identifier.ofVanilla(name), Identifier.of(MiddleEarth.MOD_ID, "plate_" + name));
    }
    public static void addModel(String name) {
        plateModels.put(MiddleEarth.id(name), MiddleEarth.idAggregate('_', "plate", name));
    }

    // another mod's food shown with one of our plate models
    public static void addModel(String namespace, String name) {
        plateModels.put(Identifier.of(namespace, name), MiddleEarth.id("plate_" + name));
    }

    private static void initMap() {
        plateModels = new HashMap<>();
        addVanillaModel("apple");
        addVanillaModel("bowl");
        addVanillaModel("pumpkin_pie");
        addVanillaModel("rabbit_stew");
        addVanillaModel("beetroot_soup");
        addVanillaModel("melon_slice");
        addVanillaModel("mushroom_stew");
        addVanillaModel("suspicious_stew");
        addModel("cram");
        addModel("berry_pie");
        addModel("meat_skewer");
        addModel("cooked_meat_skewer");
        addModel("vegetable_skewer");
        addModel("cooked_vegetable_skewer");
        addModel("tomato");
        addVanillaModel("chicken");
        addVanillaModel("cooked_chicken");
        addModel("raw_poultry_leg");
        addModel("cooked_poultry_leg");
        addModel("raw_crab_claw");
        addModel("cooked_crab_claw");
        // the bowl dishes, also shown by a bowl set down on its own
        addModel("stew");
        addModel("fish_stew");
        addModel("vegetable_soup");
        addModel("meat_bowl");
        addModel("meat_egg_meal");
        addModel("poultry_meal");
        addModel("stewed_coney");
        addModel("mushrooms_and_bacon");
        // the wild birds borrow the repo's duck (pheasant) and goose (swan) models
        addModel("wild-things", "raw_poultry");
        addModel("wild-things", "cooked_poultry");
        addModel("wild-things", "raw_swan");
        addModel("wild-things", "cooked_swan");
        // the real ducks and geese are what those models were made for
        plateModels.put(Identifier.of("wild-things", "raw_duck"), MiddleEarth.id("plate_raw_poultry"));
        plateModels.put(Identifier.of("wild-things", "cooked_duck"), MiddleEarth.id("plate_cooked_poultry"));
        plateModels.put(Identifier.of("wild-things", "raw_goose"), MiddleEarth.id("plate_raw_swan"));
        plateModels.put(Identifier.of("wild-things", "cooked_goose"), MiddleEarth.id("plate_cooked_swan"));
    }

    static {
        initMap();
    }
}
