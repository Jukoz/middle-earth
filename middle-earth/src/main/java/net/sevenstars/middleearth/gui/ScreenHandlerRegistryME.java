package net.sevenstars.middleearth.gui;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.block.crockpot.CrockpotScreenHandler;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreenHandler;
import net.sevenstars.middleearth.features.storage.gui.wood_pile.WoodPileScreenHandler;
import net.sevenstars.middleearth.gui.cavetroll.CaveTrollScreenHandler;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.inscription.gui.InscriptionTableScreenHandler;

public class ScreenHandlerRegistryME {
    // TODO hand: structure marker and bed tag screen handlers


    public static final ScreenHandlerType<CaveTrollScreenHandler> CAVE_TROLL_SCREEN_HANDLER
            = new ExtendedScreenHandlerType<>(CaveTrollScreenHandler::new, PacketCodecs.VAR_INT.cast());

    public static void registerAllScreenHandlers() {
        // TODO hand: register structure marker and bed tag handlers
        register("cave_troll", CAVE_TROLL_SCREEN_HANDLER);
    }

    private static void register(String name, ScreenHandlerType handlerType) {
        Registry.register(Registries.SCREEN_HANDLER, Identifier.of(MiddleEarth.MOD_ID, name), handlerType);
    }
}
