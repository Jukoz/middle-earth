package net.sevenstars.middleearth.datageneration.content.loot_tables;

import net.minecraft.block.Blocks;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.minecraft.block.Block;

import java.util.ArrayList;
import java.util.List;

public class LeavesDrops {

    public record LeavesDrop(Block block, Block drop) {}
    public static List<LeavesDrop> blocks = new ArrayList<>() {
        {
            add(new LeavesDrop(WoodBlockSetRegistryME.ASPEN_SET.leaves, NatureBlockRegistryME.ASPEN_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.ASH_SET.leaves, NatureBlockRegistryME.ASH_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.LINDEN_SET.leaves, NatureBlockRegistryME.LINDEN_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.ROWAN_SET.leaves, NatureBlockRegistryME.ROWAN_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.BEECH_SET.leaves, NatureBlockRegistryME.BEECH_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.LARCH_SET.leaves, NatureBlockRegistryME.LARCH_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.CHESTNUT_SET.leaves, NatureBlockRegistryME.CHESTNUT_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.FIR_SET.leaves, NatureBlockRegistryME.FIR_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.HOLLY_SET.leaves, NatureBlockRegistryME.HOLLY_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.MALLORN_SET.leaves, NatureBlockRegistryME.MALLORN_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.MIRKWOOD_SET.leaves, NatureBlockRegistryME.MIRKWOOD_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.PALM_SET.leaves, NatureBlockRegistryME.PALM_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.PINE_SET.leaves, NatureBlockRegistryME.PINE_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.BLACK_PINE_SET.leaves, NatureBlockRegistryME.BLACK_PINE_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.DELDUWATH_PINE_SET.leaves, NatureBlockRegistryME.DELDUWATH_PINE_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.THON_VELEG_SET.leaves, NatureBlockRegistryME.THON_VELEG_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.WHITE_SPRUCE_SET.leaves, NatureBlockRegistryME.WHITE_SPRUCE_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.WILLOW_SET.leaves, NatureBlockRegistryME.WILLOW_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.LEBETHRON_LEAVES, NatureBlockRegistryME.LEBETHRON_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.UMBRELLA_THORN_LEAVES, NatureBlockRegistryME.UMBRELLA_THORN_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.BERRY_HOLLY_LEAVES, NatureBlockRegistryME.HOLLY_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.CINNAMON_SET.leaves, NatureBlockRegistryME.CINNAMON_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.CLOVE_SET.leaves, NatureBlockRegistryME.CLOVE_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.CLOVE_BUD_LEAVES, NatureBlockRegistryME.CLOVE_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.NUTMEG_SET.leaves, NatureBlockRegistryME.NUTMEG_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.NUTMEG_FRUIT_LEAVES, NatureBlockRegistryME.NUTMEG_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.OLIVE_SET.leaves, NatureBlockRegistryME.OLIVE_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.OLIVE_BLOSSOM_LEAVES, NatureBlockRegistryME.OLIVE_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.OLIVE_FRUIT_LEAVES, NatureBlockRegistryME.OLIVE_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.APPLE_SET.leaves, NatureBlockRegistryME.APPLE_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.APPLE_BLOSSOM_LEAVES, NatureBlockRegistryME.APPLE_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.APPLE_FRUIT_LEAVES, NatureBlockRegistryME.APPLE_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.PEAR_SET.leaves, NatureBlockRegistryME.PEAR_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.PEAR_BLOSSOM_LEAVES, NatureBlockRegistryME.PEAR_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.PEAR_FRUIT_LEAVES, NatureBlockRegistryME.PEAR_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.PLUM_SET.leaves, NatureBlockRegistryME.PLUM_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.PLUM_BLOSSOM_LEAVES, NatureBlockRegistryME.PLUM_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.PLUM_FRUIT_LEAVES, NatureBlockRegistryME.PLUM_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.CHERRY_LEAVES, Blocks.CHERRY_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.CHERRY_BLOSSOM_LEAVES, Blocks.CHERRY_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.CHERRY_FRUIT_LEAVES, Blocks.CHERRY_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.ALMOND_SET.leaves, NatureBlockRegistryME.ALMOND_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.ALMOND_BLOSSOM_LEAVES, NatureBlockRegistryME.ALMOND_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.ALMOND_FRUIT_LEAVES, NatureBlockRegistryME.ALMOND_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.FIG_SET.leaves, NatureBlockRegistryME.FIG_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.BAY_LAUREL_LEAVES, NatureBlockRegistryME.BAY_LAUREL_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.BAY_LAUREL_FRESH_LEAVES, NatureBlockRegistryME.BAY_LAUREL_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.DATE_BLOSSOM_LEAVES, NatureBlockRegistryME.PALM_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.DATE_FRUIT_LEAVES, NatureBlockRegistryME.PALM_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.FIG_BLOSSOM_LEAVES, NatureBlockRegistryME.FIG_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.FIG_FRUIT_LEAVES, NatureBlockRegistryME.FIG_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.LEMON_SET.leaves, NatureBlockRegistryME.LEMON_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.LEMON_BLOSSOM_LEAVES, NatureBlockRegistryME.LEMON_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.LEMON_FRUIT_LEAVES, NatureBlockRegistryME.LEMON_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.POMEGRANATE_SET.leaves, NatureBlockRegistryME.POMEGRANATE_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.POMEGRANATE_BLOSSOM_LEAVES, NatureBlockRegistryME.POMEGRANATE_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.POMEGRANATE_FRUIT_LEAVES, NatureBlockRegistryME.POMEGRANATE_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.APRICOT_SET.leaves, NatureBlockRegistryME.APRICOT_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.APRICOT_BLOSSOM_LEAVES, NatureBlockRegistryME.APRICOT_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.APRICOT_FRUIT_LEAVES, NatureBlockRegistryME.APRICOT_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.WALNUT_SET.leaves, NatureBlockRegistryME.WALNUT_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.WALNUT_BLOSSOM_LEAVES, NatureBlockRegistryME.WALNUT_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.WALNUT_FRUIT_LEAVES, NatureBlockRegistryME.WALNUT_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.MULBERRY_SET.leaves, NatureBlockRegistryME.MULBERRY_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.MULBERRY_BLOSSOM_LEAVES, NatureBlockRegistryME.MULBERRY_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.MULBERRY_FRUIT_LEAVES, NatureBlockRegistryME.MULBERRY_SAPLING));
            add(new LeavesDrop(WoodBlockSetRegistryME.POPLAR_SET.leaves, NatureBlockRegistryME.POPLAR_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.DRY_LARCH_LEAVES, NatureBlockRegistryME.LARCH_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.FLOWERING_MALLORN_LEAVES, NatureBlockRegistryME.MALLORN_SAPLING));
            add(new LeavesDrop(NatureBlockRegistryME.DRY_PINE_LEAVES, NatureBlockRegistryME.PINE_SAPLING));
        }
    };
}
