package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.block.Block;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.registry.Registries;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.SeatBlock;

public class NpcBlocks {
    // Every block that can be sat on, of those registered before the features
    public static final PointOfInterestType SEATS = PointOfInterestHelper.register(MiddleEarth.id("seat"), 0, 1,
            Registries.BLOCK.stream().filter(SeatBlock.class::isInstance).toArray(Block[]::new));
}
