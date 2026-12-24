package net.sevenstars.middleearth.features.instruments;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.datageneration.content.models.SimpleItemModel;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.registries.RegistryAliasesME;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Instruments found broken in old ruins and rebuilt at the artisan table: the Himring signal horn, the Eregion harp,
 * the flute of the sunken Gondolinian halls and the dwarven drum of the misty caves. They are purely musical. Each is
 * also a display block, set down without a stand.
 */
public class Instruments implements Feature {
    public static final InstrumentBlock SIGNAL_HORN = block("signal_horn", InstrumentKind.SIGNAL_HORN,
        new double[]{1, 0, 5, 15, 6, 11}, BlockSoundGroup.COPPER, MapColor.ORANGE);
    public static final InstrumentBlock ELVEN_HARP = block("elven_harp", InstrumentKind.HARP,
        new double[]{2, 0, 6, 14, 16, 10}, BlockSoundGroup.WOOD, MapColor.OAK_TAN);
    public static final InstrumentBlock ELVEN_FLUTE = block("elven_flute", InstrumentKind.FLUTE,
        new double[]{1, 0, 6, 15, 3, 10}, BlockSoundGroup.METAL, MapColor.IRON_GRAY);
    public static final InstrumentBlock DWARVEN_DRUM = block("dwarven_drum", InstrumentKind.DRUM,
        new double[]{2, 0, 2, 14, 12, 14}, BlockSoundGroup.WOOD, MapColor.BROWN);

    public static final Item SIGNAL_HORN_ITEM = item("signal_horn", SIGNAL_HORN);
    public static final Item ELVEN_HARP_ITEM = item("elven_harp", ELVEN_HARP);
    public static final Item ELVEN_FLUTE_ITEM = item("elven_flute", ELVEN_FLUTE);
    public static final Item DWARVEN_DRUM_ITEM = item("dwarven_drum", DWARVEN_DRUM);

    // Pieces found in ruins: three per instrument, rebuilt with one fresh material at the artisan table.
    private static final ItemRegistrar PIECES = ItemRegistrar.forGroup(ItemGroupsME.RESOURCES_CONTENTS);
    public static final Item SIGNAL_HORN_MOUTHPIECE = piece("signal_horn_mouthpiece");
    public static final Item SIGNAL_HORN_BODY = piece("signal_horn_body");
    public static final Item SIGNAL_HORN_BELL = piece("signal_horn_bell");
    public static final Item ELVEN_HARP_PILLAR = piece("elven_harp_pillar");
    public static final Item ELVEN_HARP_NECK = piece("elven_harp_neck");
    public static final Item ELVEN_HARP_SOUNDBOX = piece("elven_harp_soundbox");
    public static final Item ELVEN_FLUTE_HEAD_JOINT = piece("elven_flute_head_joint");
    public static final Item ELVEN_FLUTE_BODY = piece("elven_flute_body");
    public static final Item ELVEN_FLUTE_FOOT_JOINT = piece("elven_flute_foot_joint");
    public static final Item DWARVEN_DRUM_SHELL = piece("dwarven_drum_shell");
    public static final Item DWARVEN_DRUM_RIM = piece("dwarven_drum_rim");
    public static final Item DWARVEN_DRUM_BEATER = piece("dwarven_drum_beater");

    public static final List<InstrumentBlock> BLOCKS = List.of(SIGNAL_HORN, ELVEN_HARP, ELVEN_FLUTE, DWARVEN_DRUM);

    private static final Map<String, String> NAMES = names();

    private static InstrumentBlock block(String name, InstrumentKind kind, double[] outline, BlockSoundGroup sound, MapColor color) {
        return (InstrumentBlock) BlockRegistrar.register(name, settings -> new InstrumentBlock(settings, kind, outline),
            AbstractBlock.Settings.create().mapColor(color).strength(0.8f).sounds(sound).nonOpaque()
                .pistonBehavior(PistonBehavior.DESTROY));
    }

    // registered by hand so the item is an InstrumentItem that keeps the block's name
    private static Item item(String name, InstrumentBlock block) {
        var key = BlockRegistrar.keyOfItem(name);
        Item item = Registry.register(Registries.ITEM, key,
            new InstrumentItem(block, new Item.Settings().maxCount(1).useBlockPrefixedTranslationKey().registryKey(key)));
        Item.BLOCK_ITEMS.put(block, item);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        ItemGroupsME.TOOLS_CONTENTS.add(item.getDefaultStack());
        return item;
    }

    private static Item piece(String name) {
        Item item = PIECES.register(name, Item::new, new Item.Settings().maxCount(16));
        SimpleItemModel.items.add(item);
        return item;
    }

    private static Map<String, String> names() {
        Map<String, String> names = new LinkedHashMap<>();
        String mod = MiddleEarth.MOD_ID;
        names.put("block." + mod + ".signal_horn", "Romba");
        names.put("block." + mod + ".elven_harp", "Gannel");
        names.put("block." + mod + ".elven_flute", "Simpina");
        names.put("block." + mod + ".dwarven_drum", "Mazrlafm");
        names.put("block." + mod + ".signal_horn.gloss", "Signal horn of Himring");
        names.put("block." + mod + ".elven_harp.gloss", "Harp of Eregion");
        names.put("block." + mod + ".elven_flute.gloss", "Flute of Gondolin");
        names.put("block." + mod + ".dwarven_drum.gloss", "Dwarven drum");
        names.put("item." + mod + ".instrument.tooltip", "Use to play. Sneak and use on the ground to set it down.");
        names.put("sounds." + mod + ".instrument.signal_horn", "Signal horn sounds");
        names.put("sounds." + mod + ".instrument.harp", "Harp plays");
        names.put("sounds." + mod + ".instrument.flute", "Flute plays");
        names.put("sounds." + mod + ".instrument.drum", "Drum beats");
        names.put("screen." + mod + ".artisan_table.instrument", "Instruments");
        names.put("screen." + mod + ".instrument.keys_chromatic", "Keys 1-8 play the scale. Shift: octave up. Ctrl: sharp.");
        names.put("screen." + mod + ".instrument.keys_fixed", "Keys 1-%s play the notes.");
        names.put("screen." + mod + ".instrument.click", "Or click a note.");
        names.put("screen." + mod + ".instrument.note.signal_horn.1", "Low call");
        names.put("screen." + mod + ".instrument.note.signal_horn.2", "Fifth");
        names.put("screen." + mod + ".instrument.note.signal_horn.3", "Octave");
        names.put("screen." + mod + ".instrument.note.signal_horn.4", "Third");
        names.put("screen." + mod + ".instrument.note.signal_horn.5", "High call");
        names.put("screen." + mod + ".instrument.note.drum.centre", "Centre");
        names.put("screen." + mod + ".instrument.note.drum.edge", "Edge");
        names.put("screen." + mod + ".instrument.note.drum.rim", "Rim");
        names.put("screen." + mod + ".instrument.note.drum.muffled", "Muffled");
        return names;
    }

    @Override
    public void register() {
        InstrumentKind.registerSounds();
        InstrumentNotePayload.register();
        NAMES.forEach(TranslationEntries.manualEntries::put);
    }
}
