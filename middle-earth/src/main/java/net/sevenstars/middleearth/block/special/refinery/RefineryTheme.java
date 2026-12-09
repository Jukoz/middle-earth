package net.sevenstars.middleearth.block.special.refinery;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.MiddleEarth;
import com.mojang.serialization.Codec;

/**
 * The four refinery looks. A refinery takes the theme of the stone its base is built from; each theme also names the
 * bars, slabs, table and the steel block its Hearth recipe uses.
 */
public enum RefineryTheme implements StringIdentifiable {
    BLACK_SPEECH("black_speech", "morgul", "ashenstone_brickwork", "ashenstone_brickwork", "burzum_bars", "ashenstone_table", "burzum_steel_block"),
    KHUZDUL("khuzdul", "khazad", "izheraban_brickwork", "izheraban_brickwork", "treated_steel_bars", "izheraban_table", "khazad_steel_block"),
    SINDARIN("sindarin", "edhel", "galonn_tiles", "dolomite_brick", "treated_steel_bars", "galonn_table", "edhel_steel_block"),
    ADUNAIC("adunaic", "edain", "andesite_brickwork", "andesite_brickwork", "treated_steel_bars", "andesite_table", "steel_block");

    public static final Codec<RefineryTheme> CODEC = StringIdentifiable.createCodec(RefineryTheme::values);

    private final String id;
    private final String people;
    private final String base;
    private final String slabFamily;
    private final String bars;
    private final String table;
    private final String steel;

    RefineryTheme(String id, String people, String base, String slabFamily, String bars, String table, String steel) {
        this.id = id;
        this.people = people;
        this.base = base;
        this.slabFamily = slabFamily;
        this.bars = bars;
        this.table = table;
        this.steel = steel;
    }

    /** Whose make a Refinery of this theme is, for race-gated alloys (the Edain one counts as standard). */
    public net.sevenstars.middleearth.features.smithing.block.SmithingStyle style() {
        return switch (this) {
            case BLACK_SPEECH -> net.sevenstars.middleearth.features.smithing.block.SmithingStyle.ORCISH;
            case KHUZDUL -> net.sevenstars.middleearth.features.smithing.block.SmithingStyle.DWARVEN;
            case SINDARIN -> net.sevenstars.middleearth.features.smithing.block.SmithingStyle.ELVEN;
            case ADUNAIC -> net.sevenstars.middleearth.features.smithing.block.SmithingStyle.STANDARD;
        };
    }

    @Override
    public String asString() {
        return id;
    }

    public String partId() {
        return people + "_refinery_part";
    }

    public Block part() {
        return block(partId());
    }

    public Block base() {
        return block(base);
    }

    public Block slab() {
        return block(slabFamily + "_slab");
    }

    public Block verticalSlab() {
        return block(slabFamily + "_vertical_slab");
    }

    public Block bars() {
        return block(bars);
    }

    public Block table() {
        return block(table);
    }

    public Block steelBlock() {
        return block(steel);
    }

    private static Block block(String path) {
        Block block = Registries.BLOCK.get(MiddleEarth.id(path));
        return block == Blocks.AIR ? Blocks.BARRIER : block;
    }

    public static RefineryTheme byId(String id) {
        for (RefineryTheme theme : values()) {
            if (theme.id.equals(id)) {
                return theme;
            }
        }
        return null;
    }

    public Identifier id() {
        return MiddleEarth.id(id);
    }
}
