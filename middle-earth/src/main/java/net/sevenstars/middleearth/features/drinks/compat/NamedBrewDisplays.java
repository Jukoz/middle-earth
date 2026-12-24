package net.sevenstars.middleearth.features.drinks.compat;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.features.cooking.brew.DrinkVesselItem;
import net.sevenstars.middleearth.features.cooking.compat.CookingDisplay;
import net.sevenstars.middleearth.features.drinks.Drinks;

import java.util.List;
import java.util.Optional;

/** The house brews' REI page: each plain brew beside its named, aged version and who pours it. */
public final class NamedBrewDisplays {
    public static final CategoryIdentifier<CookingDisplay> NAMED_BREWS = CategoryIdentifier.of(MiddleEarth.MOD_ID, "named_brews");
    private static final String NOTE = "rei." + MiddleEarth.MOD_ID + ".named_brew";

    private NamedBrewDisplays() {}

    public static void register(ServerDisplayRegistry registry, MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        server.getRegistryManager().getOptional(Drinks.NAMED_BREW).ifPresent(named -> named.forEach(house -> {
            BrewContents poured = new BrewContents(house.brew(), Drinks.age(house.grades()), Optional.of(house.name()), Optional.empty(), Optional.empty());
            registry.add(new CookingDisplay(NAMED_BREWS.getIdentifier(),
                List.of(EntryIngredients.of(DrinkVesselItem.bottle(world, BrewContents.base(house.brew())))),
                List.of(EntryIngredients.of(DrinkVesselItem.bottle(world, poured))), NOTE, List.of(house.name(), house.madeBy())));
        }));
    }
}
