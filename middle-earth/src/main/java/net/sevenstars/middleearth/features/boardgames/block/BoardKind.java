package net.sevenstars.middleearth.features.boardgames.block;

import net.sevenstars.middleearth.features.boardgames.rules.CellGame;
import net.sevenstars.middleearth.features.boardgames.rules.HuntGame;
import net.sevenstars.middleearth.features.boardgames.rules.MerelsGame;
import net.sevenstars.middleearth.features.boardgames.rules.SoldiersGame;
import net.sevenstars.middleearth.features.boardgames.rules.SowingGame;

import java.util.function.Supplier;

/**
 * The four cell boards: their footprint in blocks, their height, their rules and where each cell sits on the board.
 * <p>Board coordinates are in pixels (1/16 block) with u running left to right and v running from the near edge (the
 * side the board was placed from, where seat 0 sits) to the far edge.</p>
 */
public enum BoardKind {
    HUNT(2, 2, 2, HuntGame::new, "hunt"),
    SOLDIERS(2, 2, 3, SoldiersGame::new, "soldiers"),
    SOWING(2, 1, 3, SowingGame::new, "sowing"),
    MERELS(2, 2, 0.1, MerelsGame::new, "merels");

    /** Grid boards: the playing area starts this far in from the near-left corner, with cells this wide. */
    private static final double HUNT_MARGIN = 2, SOLDIERS_MARGIN = 0, STEP = 4;
    /** Sowing slab: pit columns start after the left store; near row, then far row. */
    private static final double SOW_LEFT = 4, SOW_ROW = 6, SOW_NEAR = 2;

    public final int width, depth;
    /** Top of the board surface, in pixels. */
    public final double height;
    private final Supplier<CellGame> rules;
    public final String key;

    BoardKind(int width, int depth, double height, Supplier<CellGame> rules, String key) {
        this.width = width;
        this.depth = depth;
        this.height = height;
        this.rules = rules;
        this.key = key;
    }

    public CellGame newGame() {
        return rules.get();
    }

    public int parts() {
        return width * depth;
    }

    private int gridSize() {
        return this == SOLDIERS ? SoldiersGame.SIZE : HuntGame.SIZE;
    }

    private double margin() {
        return this == SOLDIERS ? SOLDIERS_MARGIN : HUNT_MARGIN;
    }

    /** The cell at a board position, or {@link CellGame#NONE}. */
    public int cellAt(double u, double v) {
        if (this == SOWING) {
            int col = (int) Math.floor((u - SOW_LEFT) / STEP);
            int row = (int) Math.floor((v - SOW_NEAR) / SOW_ROW);
            if (col < 0 || col > 5 || row < 0 || row > 1) return CellGame.NONE;
            return row == 0 ? col : 6 + (5 - col);
        }
        int n = gridSize();
        double m = margin();
        double far = depth * 16 - v;
        int gx = (int) Math.floor((u - m) / STEP), gy = (int) Math.floor((far - m) / STEP);
        if (gx < 0 || gy < 0 || gx >= n || gy >= n) return CellGame.NONE;
        if (this == MERELS) return MerelsGame.pointAt(gx, gy);
        return gy * n + gx;
    }

    /** Centre of a cell as {u, v} in board pixels. */
    public double[] centre(int cell) {
        if (this == SOWING) {
            int row = cell < 6 ? 0 : 1;
            int col = cell < 6 ? cell : 5 - (cell - 6);
            return new double[]{SOW_LEFT + col * STEP + STEP / 2, SOW_NEAR + row * SOW_ROW + SOW_ROW / 2};
        }
        int gx, gy;
        if (this == MERELS) {
            gx = MerelsGame.GRID[cell][0];
            gy = MerelsGame.GRID[cell][1];
        } else {
            gx = cell % gridSize();
            gy = cell / gridSize();
        }
        double m = margin();
        return new double[]{m + gx * STEP + STEP / 2, depth * 16 - (m + gy * STEP + STEP / 2)};
    }

    /** Width and depth of the highlight drawn over a cell, in pixels. */
    public double[] cellBox() {
        return this == SOWING ? new double[]{STEP, SOW_ROW} : new double[]{STEP, STEP};
    }

    /** Centre of a seat's store on the sowing slab: seat 0 keeps it on the right, seat 1 (facing the other way) too. */
    public static double[] storeCentre(int seat) {
        return seat == 0 ? new double[]{30, 8} : new double[]{2, 8};
    }
}
