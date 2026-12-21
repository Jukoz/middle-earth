package net.sevenstars.middleearth.features.cooking.showpiece;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.ArrayList;
import java.util.List;

/** Decor showpieces from the asset repo, too big for one block. */
public class Showpieces {
    private static final ItemRegistrar DECOR = ItemRegistrar.forGroup(ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);

    // the brewer's table: 3 wide, 2 deep, 2 high, laden with bottles and tankards, more bottles on the floor beside it
    public static final Showpiece ALCOHOL_TABLE_SHAPE = new Showpiece(footprint(-1, 1, 0, 1, 0, 1),
        List.of(new Box(-14, 0, 1, 32, 24, 26), new Box(-3, 24, 18, 0, 32, 24), new Box(17.5, 24, 18, 21, 32, 24)));
    public static final Block ALCOHOL_TABLE = BlockRegistrar.register("alcohol_table",
        settings -> new ShowpieceBlock(settings, () -> ALCOHOL_TABLE_SHAPE, () -> Showpieces.ALCOHOL_TABLE_PART),
        AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(1.5F).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block ALCOHOL_TABLE_PART = BlockRegistrar.register("alcohol_table_part",
        settings -> new ShowpiecePartBlock(settings, () -> ALCOHOL_TABLE_SHAPE, () -> ALCOHOL_TABLE),
        AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(1.5F).nonOpaque().pistonBehavior(PistonBehavior.BLOCK).dropsNothing());
    public static final Item ALCOHOL_TABLE_ITEM = DECOR.register("alcohol_table",
        settings -> new ShowpieceItem(ALCOHOL_TABLE, ALCOHOL_TABLE_PART, settings), new Item.Settings().useBlockPrefixedTranslationKey());

    // the long rack: 2 wide, 2 high, five weapons between its posts
    public static final Showpiece WEAPON_RACK_DOUBLE_SHAPE = new Showpiece(footprint(0, 1, 0, 1, 0, 0),
        List.of(new Box(0, 0, 2, 32, 26, 14)));
    public static final Block WEAPON_RACK_DOUBLE = BlockRegistrar.register("weapon_rack_double",
        settings -> new WeaponRackBlock(settings, () -> WEAPON_RACK_DOUBLE_SHAPE, () -> Showpieces.WEAPON_RACK_PART, 1F, 6, 11, 16, 21, 26),
        AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(1.5F).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block WEAPON_RACK_PART = BlockRegistrar.register("weapon_rack_part",
        settings -> new ShowpiecePartBlock(settings, () -> WEAPON_RACK_DOUBLE_SHAPE, () -> WEAPON_RACK_DOUBLE),
        AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(1.5F).nonOpaque().pistonBehavior(PistonBehavior.BLOCK).dropsNothing());
    public static final Item WEAPON_RACK_DOUBLE_ITEM = DECOR.register("weapon_rack_double",
        settings -> new ShowpieceItem(WEAPON_RACK_DOUBLE, WEAPON_RACK_PART, settings), new Item.Settings().useBlockPrefixedTranslationKey());

    // the short rack: one block, three weapons
    public static final Showpiece WEAPON_RACK_SHAPE = new Showpiece(List.of(), List.of(new Box(0, 0, 4, 16, 16, 12)));
    public static final Block WEAPON_RACK = BlockRegistrar.register("weapon_rack",
        settings -> new WeaponRackBlock(settings, () -> WEAPON_RACK_SHAPE, () -> Showpieces.WEAPON_RACK_PART, 0.7F, 4.5F, 8, 11.5F),
        AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(1.5F).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Item WEAPON_RACK_ITEM = DECOR.register("weapon_rack",
        settings -> new ShowpieceItem(WEAPON_RACK, WEAPON_RACK_PART, settings), new Item.Settings().useBlockPrefixedTranslationKey());

    public static final BlockEntityType<WeaponRackBlockEntity> WEAPON_RACK_ENTITY = BlockEntityRegistryME.register("weapon_rack",
        WeaponRackBlockEntity::new, WEAPON_RACK, WEAPON_RACK_DOUBLE);

    /** Every block in the box except the core at the origin, facing north. */
    private static List<BlockPos> footprint(int x0, int x1, int y0, int y1, int z0, int z1) {
        List<BlockPos> parts = new ArrayList<>();
        for (int y = y0; y <= y1; y++)
            for (int z = z0; z <= z1; z++)
                for (int x = x0; x <= x1; x++)
                    if (x != 0 || y != 0 || z != 0) parts.add(new BlockPos(x, y, z));
        return parts;
    }
}
