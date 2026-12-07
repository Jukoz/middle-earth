package net.sevenstars.middleearth.features.smithing.block.castingbench;

import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.MiddleEarth;

/**
 * The stones a Casting Bench can be built of: every cobbled stone, brickwork and smooth stone. A bench shows its
 * stone block's own texture on its sides and the 1 px rim of its top, so no stone needs a texture of its own.
 */
public enum BenchStone implements StringIdentifiable {
    COBBLED_ANDESITE, COBBLED_ASHENSTONE, COBBLED_BASALT, COBBLED_BLACKSTONE, COBBLED_BLUE_TUFF, COBBLED_CALCITE,
    COBBLED_DEEPSLATE, COBBLED_DIORITE, COBBLED_DOLOMITE, COBBLED_GABBRO, COBBLED_GALONN, COBBLED_GNEISS,
    COBBLED_GRANITE, COBBLED_HEMATITE, COBBLED_IRONSTONE, COBBLED_IZHERABAN, COBBLED_JADEITE, COBBLED_KHAGALABAN,
    COBBLED_LIMESTONE, COBBLED_MEDGON, COBBLED_NURGON, COBBLED_PUMICE, COBBLED_QUARTZITE, COBBLED_SCHIST,
    COBBLED_SLATE, COBBLED_TUFF, COBBLED_ZIGILABAN, ANDESITE_BRICKWORK, ASHENSTONE_BRICKWORK, BASALT_BRICKWORK,
    BLACKSTONE_BRICKWORK, BLUE_TUFF_BRICKWORK, CALCITE_BRICKWORK, DEEPSLATE_BRICKWORK, DIORITE_BRICKWORK,
    DOLOMITE_BRICKWORK, GABBRO_BRICKWORK, GALONN_BRICKWORK, GNEISS_BRICKWORK, GRANITE_BRICKWORK, HEMATITE_BRICKWORK,
    IRONSTONE_BRICKWORK, IZHERABAN_BRICKWORK, KHAGALABAN_BRICKWORK, LIMESTONE_BRICKWORK, MEDGON_BRICKWORK,
    MIXED_STONES_BRICKWORK, NURGON_BRICKWORK, PUMICE_BRICKWORK, SLATE_BRICKWORK, STONE_BRICKWORK, TAN_CLAY_BRICKWORK,
    TUFF_BRICKWORK, ZIGILABAN_BRICKWORK, SMOOTH_STONE, SMOOTH_ANDESITE, SMOOTH_ASHENSTONE, SMOOTH_BLACKSTONE,
    SMOOTH_BLUE_TUFF, SMOOTH_CALCITE, SMOOTH_DEEPSLATE, SMOOTH_DIORITE, SMOOTH_DOLOMITE, SMOOTH_DRIPSTONE,
    SMOOTH_GABBRO, SMOOTH_GALONN, SMOOTH_GNEISS, SMOOTH_GRANITE, SMOOTH_GREEN_TUFF, SMOOTH_HEMATITE,
    SMOOTH_IRONSTONE, SMOOTH_IZHERABAN, SMOOTH_KHAGALABAN, SMOOTH_LIMESTONE, SMOOTH_MEDGON, SMOOTH_NURGON,
    SMOOTH_PUMICE, SMOOTH_SLATE, SMOOTH_TRAVERTINE, SMOOTH_TUFF, SMOOTH_ZIGILABAN;

    private final String name = name().toLowerCase(java.util.Locale.ROOT);

    @Override
    public String asString() {
        return name;
    }

    /** The stone's block; cobbled deepslate and smooth stone are vanilla's. */
    public Identifier id() {
        return this == COBBLED_DEEPSLATE || this == SMOOTH_STONE ? Identifier.ofVanilla(name) : MiddleEarth.id(name);
    }

    public Block block() {
        return Registries.BLOCK.get(id());
    }
}
