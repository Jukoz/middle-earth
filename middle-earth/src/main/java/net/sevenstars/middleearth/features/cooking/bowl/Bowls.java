package net.sevenstars.middleearth.features.cooking.bowl;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;

public class Bowls {
    // no item of its own: set down from a bowl or a bowl dish
    public static final Block SET_BOWL = BlockRegistrar.register("set_bowl", SetBowlBlock::new, AbstractBlock.Settings.create()
            .breakInstantly().nonOpaque().noCollision().sounds(BlockSoundGroup.WOOD).pistonBehavior(PistonBehavior.DESTROY).dropsNothing());

    public static final BlockEntityType<SetBowlBlockEntity> SET_BOWL_ENTITY = BlockEntityRegistryME.register("set_bowl",
            SetBowlBlockEntity::new, SET_BOWL);
}
