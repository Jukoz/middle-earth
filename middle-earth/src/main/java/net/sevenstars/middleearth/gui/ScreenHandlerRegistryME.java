package net.sevenstars.middleearth.gui;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.gui.cavetroll.CaveTrollScreenHandler;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.inscription.gui.InscriptionTableScreenHandler;
import net.sevenstars.middleearth.gui.lapidarytable.LapidaryScreenHandler;
import net.sevenstars.middleearth.gui.refinery.RefineryCrucibleScreenHandler;
import net.sevenstars.middleearth.gui.refinery.RefineryFuelboxScreenHandler;
import net.sevenstars.middleearth.gui.rings.RingLoreTomeScreenHandler;
import net.sevenstars.middleearth.gui.rings.RingLoreTomeSource;
import net.sevenstars.middleearth.gui.structuremanager.bedtag.BedTagScreenData;
import net.sevenstars.middleearth.gui.structuremanager.bedtag.BedTagScreenHandler;
import net.sevenstars.middleearth.gui.structuremanager.structuremarker.StructureMarkerScreenData;
import net.sevenstars.middleearth.gui.structuremanager.structuremarker.StructureMarkerScreenHandler;

public class ScreenHandlerRegistryME {
    public static final ScreenHandlerType<StructureMarkerScreenHandler> STRUCTURE_MARKER_SCREEN_HANDLER
            = new ExtendedScreenHandlerType<>(StructureMarkerScreenHandler::new, StructureMarkerScreenData.PACKET_CODEC);

    public static final ScreenHandlerType<LapidaryScreenHandler> LAPIDARY_SCREEN_HANDLER
            = new ScreenHandlerType<>(LapidaryScreenHandler::new, FeatureFlags.VANILLA_FEATURES);

    public static final ScreenHandlerType<RingLoreTomeScreenHandler> RING_LORE_TOME_SCREEN_HANDLER
            = new ExtendedScreenHandlerType<>(RingLoreTomeScreenHandler::new,
            RingLoreTomeSource.PACKET_CODEC.cast());

    public static final ScreenHandlerType<RefineryFuelboxScreenHandler> REFINERY_FUELBOX_SCREEN_HANDLER
            = new ScreenHandlerType<>(RefineryFuelboxScreenHandler::new, FeatureFlags.VANILLA_FEATURES);

    public static final ScreenHandlerType<RefineryCrucibleScreenHandler> REFINERY_CRUCIBLE_SCREEN_HANDLER
            = new ScreenHandlerType<>(RefineryCrucibleScreenHandler::new, FeatureFlags.VANILLA_FEATURES);

    public static final ScreenHandlerType<BedTagScreenHandler> BED_TAG_SCREEN_HANDLER
            = new ExtendedScreenHandlerType<>(BedTagScreenHandler::new, BedTagScreenData.PACKET_CODEC);

    public static final ScreenHandlerType<CaveTrollScreenHandler> CAVE_TROLL_SCREEN_HANDLER
            = new ExtendedScreenHandlerType<>(CaveTrollScreenHandler::new, PacketCodecs.VAR_INT.cast());

    public static void registerAllScreenHandlers() {
        register("lapidary_table", LAPIDARY_SCREEN_HANDLER);
        register("ring_lore_tome", RING_LORE_TOME_SCREEN_HANDLER);
        register("refinery_fuelbox", REFINERY_FUELBOX_SCREEN_HANDLER);
        register("refinery_crucible", REFINERY_CRUCIBLE_SCREEN_HANDLER);
        register("cave_troll", CAVE_TROLL_SCREEN_HANDLER);
        register("structure_marker", STRUCTURE_MARKER_SCREEN_HANDLER);
        register("bed_tag", BED_TAG_SCREEN_HANDLER);
    }

    private static void register(String name, ScreenHandlerType handlerType) {
        Registry.register(Registries.SCREEN_HANDLER, Identifier.of(MiddleEarth.MOD_ID, name), handlerType);
    }
}
