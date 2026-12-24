package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.Item;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.registry.Registries;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.SeatBlock;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.features.npcs.settlement.MarkerBlock;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

public class NpcBlocks {
    // Where a guard stands watch, and where it walks by
    public static final Block GUARD_POST = marker("guard_post");
    public static final Block PATROL_SPOT = marker("patrol_spot");

    // Tickets are not used: who is at a post is known by where the guards are bound
    public static final PointOfInterestType GUARD_POSTS = PointOfInterestHelper.register(MiddleEarth.id("guard_post"), 0, 1, GUARD_POST);
    public static final PointOfInterestType PATROL_SPOTS = PointOfInterestHelper.register(MiddleEarth.id("patrol_spot"), 0, 1, PATROL_SPOT);

    // Every block that can be sat on, of those registered before the features
    public static final PointOfInterestType SEATS = PointOfInterestHelper.register(MiddleEarth.id("seat"), 0, 1,
            Registries.BLOCK.stream().filter(SeatBlock.class::isInstance).toArray(Block[]::new));

    private static Block marker(String name) {
        return BlockRegistrar.registerWithItem(name, MarkerBlock::new, AbstractBlock.Settings.create().replaceable().noCollision().dropsNothing().nonOpaque()
                .strength(-1.0F, 3600000.0F).pistonBehavior(PistonBehavior.BLOCK), new Item.Settings(), ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);
    }
}
