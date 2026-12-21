package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.generation.noise.SimplexNoise;

// Other rocks through the nurgon and medgon, about a fifth of the band, placed as they sit in real crust:
//  gneiss bands (basalt flows in volcanic country), schist lenses in the nurgon, 1-block quartzite sheets,
//  granite / diorite plutons with a contact shell (gabbro bodies in the medgon), vertical basalt dikes in the medgon.
// Everything is worked out per column from 2D noise, so it costs a few samples a column and never seams.
final class DeepRock {
    private static final double PLUTON_SCALE = 260, PLUTON_EDGE = 0.5, PLUTON_EDGE_MOUNTAINS = 0.4, AUREOLE = 0.03;
    private static final double DIKE_SCALE = 320, DIKE_WIDTH = 0.006;
    private static final double SHEET_SCALE = 140, SHEET_MASK = 0.2;
    private static final int SHEET_SPACING = 37;
    private static final int BAND_PERIOD = 13;
    private static final double LENS_SCALE = 70, LENS_FROM = 0.55;

    private static final BlockState GNEISS = StoneBlockSetRegistryME.GNEISS_SET.baseBlocks.base().getDefaultState();
    private static final BlockState SCHIST = StoneBlockSetRegistryME.SCHIST_SET.baseBlocks.base().getDefaultState();
    private static final BlockState QUARTZITE = StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base().getDefaultState();
    private static final BlockState GRANITE = StoneBlockSetRegistryME.GRANITE_SET.baseBlocks.base().getDefaultState();
    private static final BlockState DIORITE = StoneBlockSetRegistryME.DIORITE_SET.baseBlocks.base().getDefaultState();
    private static final BlockState GABBRO = StoneBlockSetRegistryME.GABBRO_SET.baseBlocks.base().getDefaultState();
    private static final BlockState BASALT = Blocks.BASALT.getDefaultState();

    private static final ThreadLocal<Column> COLUMN = ThreadLocal.withInitial(Column::new);

    private DeepRock() {
    }

    static Column column(int x, int z, long seed, Geology.Style style) {
        return COLUMN.get().set(x, z, seed, style);
    }

    static final class Column {
        private boolean volcanic;
        private float bandWarp;
        private int bandThickness;
        private boolean dike;
        private boolean sheets;
        private int sheetBase;
        private int lensCentre, lensHalf;
        private int plutonTop, plutonBottom;
        private boolean aureole;
        private double plutonKind;

        private Column set(int x, int z, long seed, Geology.Style style) {
            long ox = seed % 10007, oz = seed % 9973;
            boolean mountains = style == Geology.Style.FOLDED;
            volcanic = style == Geology.Style.VOLCANIC;
            double b = SimplexNoise.noise((x + ox) / 90.0, (z - oz) / 90.0);
            bandWarp = (float) (6 * b);
            double t = SimplexNoise.noise((x - oz) / 400.0, (z + ox) / 400.0);
            bandThickness = (int) Math.round((mountains || volcanic ? 3 : 1.5) + t);

            double d = SimplexNoise.noise((x + ox * 2) / DIKE_SCALE, (z + oz * 2) / DIKE_SCALE);
            dike = Math.abs(d) < DIKE_WIDTH * (volcanic ? 2 : 1);

            double s = SimplexNoise.noise((x - ox * 3) / SHEET_SCALE, (z - oz * 3) / SHEET_SCALE);
            sheetBase = (int) Math.round(60 * s);
            sheets = SimplexNoise.noise((x + ox * 3) / 50.0, (z + oz * 3) / 50.0) > SHEET_MASK;

            double l = SimplexNoise.noise((x + 777 + ox) / LENS_SCALE, (z - 777 - oz) / LENS_SCALE);
            lensHalf = l > LENS_FROM ? (int) ((l - LENS_FROM) * 14) + 1 : 0;
            lensCentre = -16 + (int) Math.round(12 * SimplexNoise.noise((x - 555) / 150.0, (z + 555) / 150.0));

            double p = SimplexNoise.noise((x + 4000 + ox) / PLUTON_SCALE, (z - 4000 - oz) / PLUTON_SCALE);
            double edge = mountains ? PLUTON_EDGE_MOUNTAINS : PLUTON_EDGE;
            if (p > edge) {
                plutonTop = -8 + (int) Math.round(20 * SimplexNoise.noise((x + 900) / 300.0, (z - 900) / 300.0));
                plutonBottom = plutonTop - 70 - (int) Math.round(60 * (0.5 + 0.5 * SimplexNoise.noise((x - 1300) / 300.0, (z + 1300) / 300.0)));
                aureole = p < edge + AUREOLE;
                plutonKind = SimplexNoise.noise((x + 9000) / 700.0, (z - 9000) / 700.0);
            } else {
                plutonTop = Integer.MIN_VALUE;
                plutonBottom = Integer.MAX_VALUE;
            }
            return this;
        }

        // the rock at y in place of base (nurgon or medgon)
        BlockState at(int y, BlockState base) {
            boolean medgon = y < MiddleEarthChunkGenerator.MEDGON_LEVEL;
            if (dike && medgon) return BASALT;
            if (y <= plutonTop && y >= plutonBottom) {
                BlockState rock = plutonKind < -0.3 ? DIORITE : plutonKind > 0.3 && medgon ? GABBRO : GRANITE;
                if (!aureole) return rock;
                BlockState joint = Geology.transition(base, rock);
                return joint != null ? joint : rock;
            }
            if (sheets && Math.floorMod(y - sheetBase, SHEET_SPACING) == 0) return QUARTZITE;
            if (!medgon && lensHalf > 0 && Math.abs(y - lensCentre) < lensHalf) return SCHIST;
            if (Math.floorMod(Math.round(y + bandWarp), BAND_PERIOD) < bandThickness) return volcanic ? BASALT : GNEISS;
            return base;
        }
    }
}
