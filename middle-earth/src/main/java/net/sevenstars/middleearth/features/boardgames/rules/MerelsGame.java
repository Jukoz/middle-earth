package net.sevenstars.middleearth.features.boardgames.rules;

import java.util.Arrays;

/**
 * Merels, nine men's morris, as scratched into floors and steps by Men and Elves alike.
 * <p>The board has 24 points on three nested squares. Point index = ring * 8 + k, ring 0 outermost, k running clockwise
 * from the ring's top-left corner, so even k are corners and odd k are side midpoints; midpoints join the same
 * midpoint on the next ring.</p>
 * <ul>
 * <li>Each player places nine men in turn, then slides them along a line to a free neighbouring point. A player down to
 * three men may fly to any free point.</li>
 * <li>Three in a row along a line (a mill) lets the player remove one enemy man, never one standing in a mill unless
 * every enemy man is in one.</li>
 * <li>A player left with two men, or with no legal move, loses. Fifty moves each without a mill, once all men are
 * placed, end the game in a draw.</li>
 * </ul>
 */
public class MerelsGame implements CellGame {
    public static final int POINTS = 24, MEN = 9;
    public static final int QUIET_LIMIT = 100;
    private static final int VERSION = 1;
    /** Grid position (column, row) on a 7×7 lattice for each point, for drawing and click mapping. */
    public static final int[][] GRID = grid();
    private static final int[][] MILLS = mills();

    private final int[] board = new int[POINTS];
    private final int[] inHand = new int[2];
    private int toMove;
    private int winner = NONE;
    private int selected = NONE;
    private boolean removing;
    private int quiet;

    public MerelsGame() {
        reset();
    }

    private static int[][] grid() {
        int[][] grid = new int[POINTS][];
        int[][] ring = {{0, 0}, {1, 0}, {2, 0}, {2, 1}, {2, 2}, {1, 2}, {0, 2}, {0, 1}};
        for (int r = 0; r < 3; r++) {
            int step = 3 - r;
            for (int k = 0; k < 8; k++) {
                grid[r * 8 + k] = new int[]{r + ring[k][0] * step, r + ring[k][1] * step};
            }
        }
        return grid;
    }

    private static int[][] mills() {
        int[][] mills = new int[16][];
        int i = 0;
        for (int r = 0; r < 3; r++) {
            for (int side = 0; side < 4; side++) {
                int k = side * 2;
                mills[i++] = new int[]{r * 8 + k, r * 8 + k + 1, r * 8 + (k + 2) % 8};
            }
        }
        for (int k = 1; k < 8; k += 2) mills[i++] = new int[]{k, 8 + k, 16 + k};
        return mills;
    }

    /** Whether two points are joined by a line. */
    public static boolean adjacent(int a, int b) {
        int ra = a / 8, ka = a % 8, rb = b / 8, kb = b % 8;
        if (ra == rb) return (ka + 1) % 8 == kb || (kb + 1) % 8 == ka;
        return ka == kb && ka % 2 == 1 && Math.abs(ra - rb) == 1;
    }

    /** The point at a lattice position, or {@link #NONE}. */
    public static int pointAt(int col, int row) {
        for (int p = 0; p < POINTS; p++) {
            if (GRID[p][0] == col && GRID[p][1] == row) return p;
        }
        return NONE;
    }

    @Override
    public int cells() {
        return POINTS;
    }

    @Override
    public int toMove() {
        return toMove;
    }

    @Override
    public int winner() {
        return winner;
    }

    @Override
    public int pieceAt(int cell) {
        return board[cell];
    }

    @Override
    public int selected() {
        return selected;
    }

    public boolean removing() {
        return removing;
    }

    public int inHand(int seat) {
        return inHand[seat];
    }

    public int onBoard(int seat) {
        int n = 0;
        for (int v : board) if (v == seat + 1) n++;
        return n;
    }

    private boolean flying(int seat) {
        return inHand[seat] == 0 && onBoard(seat) == 3;
    }

    private boolean inMill(int point) {
        int man = board[point];
        if (man == 0) return false;
        for (int[] mill : MILLS) {
            if ((mill[0] == point || mill[1] == point || mill[2] == point)
                && board[mill[0]] == man && board[mill[1]] == man && board[mill[2]] == man) return true;
        }
        return false;
    }

    private boolean removable(int point) {
        int enemy = 2 - toMove;
        if (board[point] != enemy) return false;
        if (!inMill(point)) return true;
        for (int p = 0; p < POINTS; p++) {
            if (board[p] == enemy && !inMill(p)) return false;
        }
        return true;
    }

    private boolean canStep(int from, int to) {
        return board[to] == 0 && (flying(toMove) || adjacent(from, to));
    }

    private boolean hasMove(int seat) {
        if (inHand[seat] > 0) {
            for (int v : board) if (v == 0) return true;
            return false;
        }
        boolean fly = inHand[seat] == 0 && onBoard(seat) == 3;
        for (int from = 0; from < POINTS; from++) {
            if (board[from] != seat + 1) continue;
            for (int to = 0; to < POINTS; to++) {
                if (board[to] == 0 && (fly || adjacent(from, to))) return true;
            }
        }
        return false;
    }

    @Override
    public boolean isTarget(int cell) {
        if (winner != NONE) return false;
        if (removing) return removable(cell);
        if (inHand[toMove] > 0) return board[cell] == 0;
        return selected != NONE && canStep(selected, cell);
    }

    @Override
    public Click click(int cell) {
        if (winner != NONE) return Click.refused("over");
        if (cell < 0 || cell >= POINTS) return Click.refused("off_board");
        int own = toMove + 1;
        if (removing) {
            if (board[cell] != 2 - toMove) return Click.refused("remove_enemy");
            if (!removable(cell)) return Click.refused("in_mill");
            board[cell] = 0;
            removing = false;
            endTurn(true);
            return Click.moved(Click.Kind.REMOVE, 1);
        }
        if (inHand[toMove] > 0) {
            if (board[cell] != 0) return Click.refused("occupied");
            board[cell] = own;
            inHand[toMove]--;
            return arrived(cell, Click.Kind.PLACE);
        }
        if (board[cell] == own) {
            if (cell == selected) {
                selected = NONE;
                return Click.of(Click.Kind.DESELECT);
            }
            boolean any = false;
            for (int to = 0; to < POINTS && !any; to++) any = canStep(cell, to);
            if (!any) return Click.refused("stuck");
            selected = cell;
            return Click.of(Click.Kind.SELECT);
        }
        if (board[cell] != 0) return Click.refused("not_yours");
        if (selected == NONE) return Click.refused("pick_first");
        if (!canStep(selected, cell)) return Click.refused("illegal");
        board[cell] = own;
        board[selected] = 0;
        selected = NONE;
        return arrived(cell, Click.Kind.MOVE);
    }

    private Click arrived(int cell, Click.Kind kind) {
        if (inMill(cell) && onBoard(1 - toMove) > 0) {
            removing = true;
            return Click.of(kind);
        }
        endTurn(false);
        return Click.of(kind);
    }

    private void endTurn(boolean mill) {
        int enemy = 1 - toMove;
        if (inHand[enemy] + onBoard(enemy) < 3) {
            winner = toMove;
            return;
        }
        boolean placing = inHand[0] + inHand[1] > 0;
        quiet = mill || placing ? 0 : quiet + 1;
        toMove = enemy;
        if (!hasMove(toMove)) {
            winner = 1 - toMove;
        } else if (quiet >= QUIET_LIMIT) {
            winner = DRAW;
        }
    }

    @Override
    public void reset() {
        Arrays.fill(board, 0);
        inHand[0] = inHand[1] = MEN;
        toMove = 0;
        winner = NONE;
        selected = NONE;
        removing = false;
        quiet = 0;
    }

    /** Test and setup hook: replaces the position outright. */
    public void set(int[] points, int hand0, int hand1, int seat) {
        System.arraycopy(points, 0, board, 0, POINTS);
        inHand[0] = hand0;
        inHand[1] = hand1;
        toMove = seat;
        winner = NONE;
        selected = NONE;
        removing = false;
        quiet = 0;
    }

    @Override
    public int[] save() {
        int[] data = new int[9 + POINTS];
        data[0] = VERSION;
        data[1] = toMove;
        data[2] = winner;
        data[3] = selected;
        data[4] = removing ? 1 : 0;
        data[5] = quiet;
        data[6] = inHand[0];
        data[7] = inHand[1];
        data[8] = 0;
        System.arraycopy(board, 0, data, 9, POINTS);
        return data;
    }

    @Override
    public void load(int[] data) {
        if (data == null || data.length != 9 + POINTS || data[0] != VERSION) {
            reset();
            return;
        }
        toMove = data[1] & 1;
        winner = data[2];
        selected = data[3];
        removing = data[4] != 0;
        quiet = data[5];
        inHand[0] = data[6];
        inHand[1] = data[7];
        System.arraycopy(data, 9, board, 0, POINTS);
    }
}
