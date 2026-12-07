package net.sevenstars.middleearth.features.smithing.block.coalforge;

import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

/**
 * The stones a coal forge can be built of: every cobbled stone and every brickwork. A forge of one shows that block's
 * own texture, so no stone needs a texture of its own.
 */
public enum ForgeStone implements StringIdentifiable {
    COBBLED_ANDESITE, COBBLED_ASHENSTONE, COBBLED_BASALT, COBBLED_BLACKSTONE, COBBLED_BLUE_TUFF, COBBLED_CALCITE,
    COBBLED_DEEPSLATE, COBBLED_DIORITE, COBBLED_DOLOMITE, COBBLED_GABBRO, COBBLED_GALONN, COBBLED_GNEISS, COBBLED_GRANITE,
    COBBLED_HEMATITE, COBBLED_IRONSTONE, COBBLED_IZHERABAN, COBBLED_JADEITE, COBBLED_KHAGALABAN, COBBLED_LIMESTONE,
    COBBLED_MEDGON, COBBLED_NURGON, COBBLED_PUMICE, COBBLED_QUARTZITE, COBBLED_SCHIST, COBBLED_SLATE, COBBLED_TUFF,
    COBBLED_ZIGILABAN,
    ANDESITE_BRICKWORK, ASHENSTONE_BRICKWORK, BASALT_BRICKWORK, BLACKSTONE_BRICKWORK, BLUE_TUFF_BRICKWORK,
    CALCITE_BRICKWORK, DEEPSLATE_BRICKWORK, DIORITE_BRICKWORK, DOLOMITE_BRICKWORK, GABBRO_BRICKWORK, GALONN_BRICKWORK,
    GNEISS_BRICKWORK, GRANITE_BRICKWORK, HEMATITE_BRICKWORK, IRONSTONE_BRICKWORK, IZHERABAN_BRICKWORK,
    KHAGALABAN_BRICKWORK, LIMESTONE_BRICKWORK, MEDGON_BRICKWORK, MIXED_STONES_BRICKWORK, NURGON_BRICKWORK,
    PUMICE_BRICKWORK, SLATE_BRICKWORK, STONE_BRICKWORK, TAN_CLAY_BRICKWORK, TUFF_BRICKWORK, ZIGILABAN_BRICKWORK;

    private final String name = name().toLowerCase(java.util.Locale.ROOT);

    @Override
    public String asString() {
        return name;
    }

    /** The stone's block; cobbled deepslate is vanilla's. */
    public Identifier id() {
        return this == COBBLED_DEEPSLATE ? Identifier.ofVanilla(name) : MiddleEarth.id(name);
    }

    public Block block() {
        return Registries.BLOCK.get(id());
    }

    public Identifier texture() {
        return id().withPrefixedPath("block/");
    }

    public static @Nullable ForgeStone of(Block block) {
        Identifier id = Registries.BLOCK.getId(block);
        for (ForgeStone stone : values()) {
            if (stone.id().equals(id)) return stone;
        }
        return null;
    }
}
