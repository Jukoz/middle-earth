package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.sevenstars.middleearth.block.registration.StoneTransitionsME;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.BiomeDataConfigsME;
import net.sevenstars.middleearth.features.generation.biomes.BlocksLayeringData;
import net.sevenstars.middleearth.features.generation.noise.SimplexNoise;

import java.util.List;

// The rock between the deepslate band and the soil, fitted to real geology.
// About 8 m a block, squeezed the same both ways so real dips and fold shapes hold. Every column is worked out on its
// own from world coordinates, so nothing seams at chunk edges.
//  DIPPING   the biome's layers, tilted 2-5 degrees over kilometres, each thickening and thinning (pinch and swell)
//  FOLDED    mountain belts: upright folds, height 0.3-0.5 of the width, limbs 30-60 degrees, axes along the range;
//            granite cores (thickness ~0.6 L^0.6) and 1-block quartz veins
//  CHALK     the English Chalk: nodular flint bands, discontinuous, every few blocks
//  VOLCANIC  flood basalt: flows 3-5 blocks with a rubbly ashen top, thin tuff beds between, 1-block feeder dikes
//  BANDED    banded iron: iron-rich and hematite bands of 2-3 blocks alternating, about half and half
// Where two rocks meet, a 1-3 block band of their transition stone; around granite cores a contact shell of the
// granite transition, or marble where the core meets limestone, travertine, chalk or calcite.
public final class Geology {
    public enum Style { DIPPING, FOLDED, CHALK, VOLCANIC, BANDED }

    private static final double DIP_SCALE = 2600, DIP_AMPLITUDE = 40;    // ~2-5 degrees at its steepest
    private static final double SWELL_SCALE = 90, SWELL = 0.3;
    private static final double FOLD_WAVELENGTH = 150, FOLD_RATIO = 0.2; // amplitude 0.2 of the wavelength: 0.4 crest to trough
    private static final double FOLD_AXIS_SCALE = 1800, FOLD_AXIS_SWING = 0.55; // radians either side of north-south
    private static final double PLUTON_SCALE = 520, PLUTON_EDGE = 0.45;
    private static final double VEIN_SCALE = 140, VEIN_WIDTH = 0.012;
    private static final double DIKE_SCALE = 320, DIKE_WIDTH = 0.006;
    private static final int FLINT_SPACING = 5;
    private static final double AUREOLE = 0.012;                          // the contact shell's reach past the core, in noise

    private static final BlockState GRANITE = StoneBlockSetRegistryME.GRANITE_SET.baseBlocks.base().getDefaultState();
    private static final BlockState QUARTZITE = StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base().getDefaultState();
    private static final BlockState FLINT = Blocks.TUFF.getDefaultState();
    private static final BlockState BASALT = StoneBlockSetRegistryME.BASALT_SET.baseBlocks.base().getDefaultState();
    private static final BlockState ASHEN = StoneBlockSetRegistryME.ASHENSTONE_SET.baseBlocks.base().getDefaultState();
    private static final BlockState TUFF = StoneBlockSetRegistryME.TUFF_SET.baseBlocks.base().getDefaultState();
    private static final BlockState BLACKSTONE = StoneBlockSetRegistryME.BLACKSTONE_SET.baseBlocks.base().getDefaultState();

    private static final BlockState DEEPSLATE = Blocks.DEEPSLATE.getDefaultState();
    private static final java.util.Set<Block> CARBONATES = java.util.Set.copyOf(java.util.List.of(Blocks.CALCITE,
            StoneBlockSetRegistryME.CALCITE_SET.baseBlocks.base(), StoneBlockSetRegistryME.CHALK_SET.baseBlocks.base(),
            StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base(), StoneBlockSetRegistryME.TRAVERTINE_SET.baseBlocks.base()));

    private static final ThreadLocal<Column> COLUMN = ThreadLocal.withInitial(Column::new);
    private static final ThreadLocal<Column> NEIGHBOUR = ThreadLocal.withInitial(Column::new);

    private Geology() {
    }

    public static Style style(BlocksLayeringData layers) {
        if (layers == BiomeDataConfigsME.mistyMountainsLayers || layers == BiomeDataConfigsME.greyMountainsLayers || layers == BiomeDataConfigsME.whiteMountainsLayers) return Style.FOLDED;
        if (layers == BiomeDataConfigsME.chalkLayers) return Style.CHALK;
        if (layers == BiomeDataConfigsME.ashenStoneLayers) return Style.VOLCANIC;
        if (layers == BiomeDataConfigsME.ironhills) return Style.BANDED;
        return Style.DIPPING;
    }

    // mountains with granite cores but no folding
    private static boolean plutons(BlocksLayeringData layers) {
        return layers == BiomeDataConfigsME.gonluinLayers || layers == BiomeDataConfigsME.lonelyMountainLayers;
    }

    private static BlockState marble(BlocksLayeringData layers) {
        if (layers == BiomeDataConfigsME.gonluinLayers) return StoneTransitionsME.BLUE_MARBLE.getDefaultState();
        if (layers == BiomeDataConfigsME.lonelyMountainLayers) return StoneTransitionsME.GREEN_MARBLE.getDefaultState();
        if (layers == BiomeDataConfigsME.whiteMountainsLayers) return StoneTransitionsME.RED_MARBLE.getDefaultState();
        return null;
    }

    // the transition band's thickness here, 1-3 blocks, wandering over a few dozen
    public static int bandWidth(int x, int z, long seed) {
        double n = SimplexNoise.noise((x + seed % 7919) / 40.0, (z - seed % 7907) / 40.0);
        return Math.max(1, Math.min(3, 2 + (int) Math.round(1.4 * n)));
    }

    // the transition stone between two rocks, or null
    public static BlockState transition(BlockState a, BlockState b) {
        return a.getBlock() == b.getBlock() ? null : StoneTransitionsME.between(a.getBlock(), b.getBlock());
    }

    // the rock pattern for one column from bottom (inclusive) to top (inclusive); reused per thread
    public static Column column(int x, int z, long seed, BlocksLayeringData layering, int bottom, int top) {
        return COLUMN.get().set(x, z, seed, layering, bottom, top);
    }

    // a second column per thread, for the rock across a biome border
    public static Column neighbour(int x, int z, long seed, BlocksLayeringData layering, int bottom, int top) {
        return NEIGHBOUR.get().set(x, z, seed, layering, bottom, top);
    }

    // the deep bands' undulation, on top of the old small wobble: tens of blocks over a few hundred
    public static float deepWarp(int x, int z, long seed) {
        return (float) (8 * SimplexNoise.noise((x + seed % 100003) / 260.0, (z - seed % 99991) / 260.0));
    }

    public static final class Column {
        private BlockState[] states = new BlockState[8];
        private int[] tops = new int[8];
        private int count, cursor, bottom;
        private double offset, x, z;
        private Style style;
        private int plutonTop = Integer.MIN_VALUE, shellTop = Integer.MIN_VALUE, band;
        private BlockState marble;
        private boolean vein, dike, flintHere;

        Column set(int x, int z, long seed, BlocksLayeringData layering, int bottom, int top) {
            double sx = x + (seed % 65521), sz = z - (seed % 65519);
            this.x = sx;
            this.z = sz;
            this.bottom = bottom;
            this.cursor = 0;
            this.style = style(layering);
            this.plutonTop = this.shellTop = Integer.MIN_VALUE;
            this.vein = this.dike = false;
            this.band = bandWidth(x, z, seed);
            this.marble = marble(layering);
            List<BlocksLayeringData.LayerData> layers = layering.layers;
            int total = Math.max(1, top - bottom + 1);

            offset = DIP_AMPLITUDE * SimplexNoise.noise(sx / DIP_SCALE, sz / DIP_SCALE);
            if (style == Style.FOLDED) {
                double axis = FOLD_AXIS_SWING * SimplexNoise.noise(sx / FOLD_AXIS_SCALE, sz / FOLD_AXIS_SCALE);
                // distance across the axis, wandering a little so crests aren't ruled lines
                double across = sx * Math.cos(axis) - sz * Math.sin(axis) + 25 * SimplexNoise.noise(sx / 400, sz / 400);
                double amplitude = FOLD_RATIO * FOLD_WAVELENGTH * (0.7 + 0.3 * SimplexNoise.noise(sx / 700, sz / 700));
                offset += amplitude * Math.sin(2 * Math.PI * across / FOLD_WAVELENGTH);
                vein = Math.abs(SimplexNoise.noise(sx / VEIN_SCALE - 7.1, sz / VEIN_SCALE + 3.3)) < VEIN_WIDTH;
            }
            if (style == Style.FOLDED || plutons(layering)) {
                double p = SimplexNoise.noise(sx / PLUTON_SCALE + 31.7, sz / PLUTON_SCALE - 12.3);
                if (p > PLUTON_EDGE) {
                    // domed roof, flattening as the core grows: a mid-sized core reaches ~0.6 of the column
                    double rise = Math.sqrt((p - PLUTON_EDGE) / (1 - PLUTON_EDGE));
                    plutonTop = bottom + (int) (total * 0.65 * rise);
                }
                // the same dome a little wider: the shell between them is the contact
                double outer = PLUTON_EDGE - AUREOLE;
                if (p > outer) shellTop = bottom + (int) (total * 0.65 * Math.sqrt((p - outer) / (1 - outer)));
            }
            if (style == Style.VOLCANIC) {
                dike = Math.abs(SimplexNoise.noise(sx / DIKE_SCALE + 5.5, sz / DIKE_SCALE - 9.9)) < DIKE_WIDTH
                        || Math.abs(SimplexNoise.noise(sx / (DIKE_SCALE * 1.7) - 2.2, sz / (DIKE_SCALE * 1.7) + 4.4)) < DIKE_WIDTH * 0.6;
            } else if (style == Style.CHALK) {
                flintHere = SimplexNoise.noise(sx / 6.0, sz / 6.0) > 0.15;
            }

            count = 0;
            if (style == Style.VOLCANIC) {
                // flows from the bottom up, each with a rubbly top, the odd ash bed between
                int y = bottom;
                for (int flow = 0; y <= top + (int) Math.abs(offset) + 8; flow++) {
                    double n = SimplexNoise.noise(flow * 3.1 + sx / 500, sz / 500 + flow * 1.7);
                    int body = 3 + (int) Math.round(1.2 + 1.2 * n);
                    add(BASALT, y += body - 1);
                    add(ASHEN, ++y);
                    if (n > 0.35) add(TUFF, ++y);
                    y++;
                }
                tops[count - 1] = Integer.MAX_VALUE;
                return this;
            }

            // the biome's layers, each thickening and thinning on its own
            double[] weights = new double[layers.size()];
            double sum = 0;
            for (int i = 0; i < layers.size(); i++) {
                double swell = 1 + SWELL * SimplexNoise.noise(sx / SWELL_SCALE + i * 17.3, sz / SWELL_SCALE - i * 11.9);
                weights[i] = layers.get(i).percentage * swell;
                sum += weights[i];
            }
            double y = bottom;
            int first = 0;
            if (style == Style.BANDED && layers.size() >= 3) {
                // the iron-rich and hematite layers share their span in alternating bands of 2-3 blocks
                double end = y + total * (weights[0] + weights[1]) / sum;
                BlockState iron = layers.get(0).block.getDefaultState(), hematite = layers.get(1).block.getDefaultState();
                for (int k = 0; y < end; k++) {
                    y = Math.min(end, y + 2 + (Math.floorMod(k * 7 + (int) (sx / 300), 3) == 0 ? 1 : 0));
                    add((k & 1) == 0 ? iron : hematite, (int) Math.round(y) - 1);
                }
                first = 2;
            }
            for (int i = first; i < layers.size(); i++) {
                y += total * weights[i] / sum;
                add(layers.get(i).block.getDefaultState(), (int) Math.round(y) - 1);
            }
            tops[count - 1] = Integer.MAX_VALUE;
            return this;
        }

        private void add(BlockState state, int top) {
            if (count == states.length) {
                states = java.util.Arrays.copyOf(states, count * 2);
                tops = java.util.Arrays.copyOf(tops, count * 2);
            }
            states[count] = state;
            tops[count++] = top;
        }

        // asked bottom to top
        public BlockState at(int y) {
            if (y <= plutonTop) return GRANITE;
            if (vein || dike) return vein ? QUARTZITE : BLACKSTONE;
            int shifted = (int) Math.floor(y - offset);
            if (shifted < bottom) shifted = bottom;
            while (cursor < count - 1 && shifted > tops[cursor]) cursor++;
            while (cursor > 0 && shifted <= tops[cursor - 1]) cursor--;
            BlockState state = states[cursor];
            if (style == Style.CHALK && flintHere && state == FLINT_HOST && Math.floorMod(shifted, FLINT_SPACING) == 0) return FLINT;
            if (style == Style.VOLCANIC) return state;
            BlockState joint = contact(y, shifted, state);
            return joint != null ? joint : state;
        }

        private BlockState contact(int y, int shifted, BlockState state) {
            if (shellTop != Integer.MIN_VALUE) {
                boolean carbonate = marble != null && CARBONATES.contains(state.getBlock());
                if (y <= shellTop + band + (carbonate ? 1 : 0)) return carbonate ? marble : transition(GRANITE, state);
            }
            if (y - bottom < band) return transition(DEEPSLATE, state);
            if (cursor < count - 1 && shifted > tops[cursor] - (band + 1) / 2) return transition(state, states[cursor + 1]);
            if (cursor > 0 && shifted <= tops[cursor - 1] + band / 2) return transition(states[cursor - 1], state);
            return null;
        }

        // the band where this column's rock meets a different biome's rock beside it, or null
        public BlockState borderWith(Column other, int y) {
            if (y <= plutonTop || vein || dike || style == Style.VOLCANIC || other.style == Style.VOLCANIC) return null;
            return transition(bedAt(y), other.bedAt(y));
        }

        // the bed rock at y, leaving out the thin veins, dikes and flint bands
        public BlockState bedAt(int y) {
            if (y <= plutonTop) return GRANITE;
            int shifted = Math.max(bottom, (int) Math.floor(y - offset));
            int i = 0;
            while (i < count - 1 && shifted > tops[i]) i++;
            return states[i];
        }
    }

    private static final BlockState FLINT_HOST = StoneBlockSetRegistryME.CHALK_SET.baseBlocks.base().getDefaultState();
}
