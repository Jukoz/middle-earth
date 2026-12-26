package net.sevenstars.middleearth.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricTrackedDataRegistry;
import net.minecraft.entity.data.TrackedDataHandler;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.beasts.great_horn.GreatHornVariant;
import net.sevenstars.middleearth.entity.spider.SpiderVariant;


public class TrackedDataHandlerRegistryME {
    public static final TrackedDataHandler<RegistryEntry<SpiderVariant>> SPIDER_VARIANT;
    public static final TrackedDataHandler<RegistryEntry<GreatHornVariant>> GREAT_HORN_VARIANT;

    public static void register() {
        of("spider_variant", SPIDER_VARIANT);
        of("great_horn_variant", GREAT_HORN_VARIANT);
    }

    private static void of(String name, TrackedDataHandler<?> dataHandler) {
        FabricTrackedDataRegistry.register(Identifier.of(MiddleEarth.MOD_ID, name), dataHandler);
    }

    static {
        SPIDER_VARIANT = TrackedDataHandler.create(SpiderVariant.PACKET_CODEC);
        GREAT_HORN_VARIANT = TrackedDataHandler.create(GreatHornVariant.PACKET_CODEC);
    }
}
