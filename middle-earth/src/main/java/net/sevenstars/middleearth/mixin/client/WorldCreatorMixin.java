package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.gui.screen.world.WorldCreator;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.gen.WorldPreset;
import net.minecraft.world.rule.GameRules;
import net.sevenstars.middleearth.world.StartInMiddleEarth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldCreator.class)
public class WorldCreatorMixin {
    @Shadow private WorldCreator.WorldType worldType;
    @Shadow private GameRules gameRules;

    // Also called with the same type when data packs change, which must not undo the player's choice
    @Inject(method = "setWorldType", at = @At("HEAD"))
    private void middleEarth$applyStartInMiddleEarth(WorldCreator.WorldType newType, CallbackInfo ci) {
        boolean startsInMiddleEarth = middleEarth$isMiddleEarth(newType);
        if(startsInMiddleEarth != middleEarth$isMiddleEarth(worldType))
            StartInMiddleEarth.setEnabled(gameRules, startsInMiddleEarth);
    }

    @Unique
    private static boolean middleEarth$isMiddleEarth(WorldCreator.WorldType type) {
        // null for custom world types
        RegistryEntry<WorldPreset> preset = type.preset();
        return preset != null && preset.matchesKey(StartInMiddleEarth.PRESET_KEY);
    }
}
