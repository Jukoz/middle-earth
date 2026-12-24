package net.sevenstars.middleearth.features.cooking.compat;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.GameplayConfigME;
import net.sevenstars.middleearth.features.cooking.herb.Drying;

import java.util.List;

/** The drying rack's REI page: each fresh item and what it dries into, plus the smoke-dried result where that differs. */
public final class DryingDisplays {
    public static final CategoryIdentifier<CookingDisplay> DRYING_RACK = CategoryIdentifier.of(MiddleEarth.MOD_ID, "drying_rack");
    private static final String NOTE = "rei." + MiddleEarth.MOD_ID + ".drying";

    private DryingDisplays() {}

    public static void register(ServerDisplayRegistry registry) {
        String minutes = String.valueOf(Math.max(1, GameplayConfigME.DRYING_SECONDS / 60));
        Drying.all().forEach((fresh, drying) -> {
            registry.add(new CookingDisplay(DRYING_RACK.getIdentifier(), List.of(EntryIngredients.of(fresh)),
                List.of(EntryIngredients.of(drying.dried())), NOTE, List.of(minutes)));
            if (drying.smoked() != drying.dried()) {
                registry.add(new CookingDisplay(DRYING_RACK.getIdentifier(), List.of(EntryIngredients.of(fresh)),
                    List.of(EntryIngredients.of(drying.smoked())), NOTE + ".smoked", List.of()));
            }
        });
    }
}
