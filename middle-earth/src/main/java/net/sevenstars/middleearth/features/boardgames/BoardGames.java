package net.sevenstars.middleearth.features.boardgames;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.features.boardgames.block.BoardGameBlock;
import net.sevenstars.middleearth.features.boardgames.block.BoardGameBlockEntity;
import net.sevenstars.middleearth.features.boardgames.block.BoardKind;
import net.sevenstars.middleearth.features.boardgames.block.BoardPieceBlock;
import net.sevenstars.middleearth.features.boardgames.block.KnucklebonesBlock;
import net.sevenstars.middleearth.features.boardgames.block.KnucklebonesBlockEntity;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.registries.RegistryAliasesME;

import java.util.List;

/**
 * The everyday games of the peoples whose ruins lie across the land, each a real board placed in the world and played
 * on the spot with every rule enforced: the Noldorin king's board, the Cardolan soldiers' slab, the dwarven sowing slab,
 * merels scratched into floors and steps, and the knucklebones of the Tol Fuin camps.
 */
public class BoardGames implements Feature {
    public static final BoardGameBlock NOLDORIN_KINGS_BOARD = board("noldorin_kings_board", BoardKind.HUNT,
        BlockSoundGroup.WOOD, MapColor.OAK_TAN, 1.0f);
    public static final BoardGameBlock CARDOLAN_SOLDIERS_SLAB = board("cardolan_soldiers_slab", BoardKind.SOLDIERS,
        BlockSoundGroup.STONE, MapColor.STONE_GRAY, 1.5f);
    public static final BoardGameBlock DWARVEN_SOWING_SLAB = board("dwarven_sowing_slab", BoardKind.SOWING,
        BlockSoundGroup.STONE, MapColor.DEEPSLATE_GRAY, 1.5f);
    public static final BoardGameBlock MERELS_BOARD = board("merels_board", BoardKind.MERELS,
        BlockSoundGroup.STONE, MapColor.CLEAR, 0.5f);
    public static final KnucklebonesBlock KNUCKLEBONES = (KnucklebonesBlock) BlockRegistrar.register("knucklebones",
        KnucklebonesBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.BROWN).strength(0.3f)
            .sounds(BlockSoundGroup.BONE).nonOpaque().noCollision().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block BOARD_GAME_PIECE = BlockRegistrar.register("board_game_piece", BoardPieceBlock::new,
        AbstractBlock.Settings.create().noCollision().nonOpaque().dropsNothing().pistonBehavior(PistonBehavior.DESTROY));

    public static final List<BoardGameBlock> BOARDS = List.of(NOLDORIN_KINGS_BOARD, CARDOLAN_SOLDIERS_SLAB, DWARVEN_SOWING_SLAB, MERELS_BOARD);

    public static final Item NOLDORIN_KINGS_BOARD_ITEM = item("noldorin_kings_board", NOLDORIN_KINGS_BOARD, "board");
    public static final Item CARDOLAN_SOLDIERS_SLAB_ITEM = item("cardolan_soldiers_slab", CARDOLAN_SOLDIERS_SLAB, "board");
    public static final Item DWARVEN_SOWING_SLAB_ITEM = item("dwarven_sowing_slab", DWARVEN_SOWING_SLAB, "sowing");
    public static final Item MERELS_BOARD_ITEM = item("merels_board", MERELS_BOARD, "board");
    public static final Item KNUCKLEBONES_ITEM = item("knucklebones", KNUCKLEBONES, "knucklebones");

    public static final BlockEntityType<BoardGameBlockEntity> BOARD_ENTITY = BlockEntityRegistryME.register("board_game",
        BoardGameBlockEntity::new, NOLDORIN_KINGS_BOARD, CARDOLAN_SOLDIERS_SLAB, DWARVEN_SOWING_SLAB, MERELS_BOARD);
    public static final BlockEntityType<KnucklebonesBlockEntity> KNUCKLEBONES_ENTITY = BlockEntityRegistryME.register("knucklebones",
        KnucklebonesBlockEntity::new, KNUCKLEBONES);

    private static BoardGameBlock board(String name, BoardKind kind, BlockSoundGroup sound, MapColor color, float strength) {
        return (BoardGameBlock) BlockRegistrar.register(name, settings -> new BoardGameBlock(settings, kind),
            AbstractBlock.Settings.create().mapColor(color).strength(strength).sounds(sound).nonOpaque()
                .pistonBehavior(PistonBehavior.DESTROY));
    }

    // registered by hand so the item keeps the block's name and carries its how-to-play line
    private static Item item(String name, Block block, String hint) {
        var key = BlockRegistrar.keyOfItem(name);
        Item item = Registry.register(Registries.ITEM, key, new BoardGameItem(block,
            new Item.Settings().maxCount(16).useBlockPrefixedTranslationKey().registryKey(key),
            "boardgame." + MiddleEarth.MOD_ID + ".hint." + hint));
        Item.BLOCK_ITEMS.put(block, item);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        ItemGroupsME.DECORATIVES_BLOCKS_CONTENT.add(item.getDefaultStack());
        return item;
    }

    @Override
    public void register() {
        BoardGameNames.all().forEach(TranslationEntries.manualEntries::put);
    }
}
