package net.sevenstars.middleearth.features.smithing;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.gui.fuelbox.FuelboxScreenHandler;
import net.sevenstars.middleearth.features.smithing.gui.shapinganvil.ShapingAnvilScreenHandler;
import net.minecraft.resource.featuretoggle.FeatureFlags;

public class SmithingScreenHandlers {
    public static ScreenHandlerType<ShapingAnvilScreenHandler> TREATED_ANVIL_SCREEN_HANDLER
            = new ExtendedScreenHandlerType<>(ShapingAnvilScreenHandler::new, BlockPos.PACKET_CODEC.cast());

    public static final ScreenHandlerType<FuelboxScreenHandler> FUELBOX = new ScreenHandlerType<>(FuelboxScreenHandler::new, FeatureFlags.VANILLA_FEATURES);

    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, MiddleEarth.id("fuelbox"), FUELBOX);
        Registry.register(Registries.SCREEN_HANDLER, MiddleEarth.id("treated_anvil"), TREATED_ANVIL_SCREEN_HANDLER);
    }
}
