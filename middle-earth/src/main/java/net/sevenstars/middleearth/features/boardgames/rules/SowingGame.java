package net.sevenstars.middleearth.features.boardgames.rules;

import java.util.Arrays;

/**
 * The dwarven sowing game, played by the old abapa rules of oware on two rows of six pits with four counters in each.
 * <p>Pits 0–5 are seat 0's row and 6–11 seat 1's, each numbered from its owner's left, so sowing counter-clockwise
 * simply runs up the indices and wraps. Seat 0 moves first.</p>
 * <ul>
 * <li>A player lifts every counter from one of their pits and sows them one by one into the following pits, skipping
 * the emptied pit when a lap comes round (only possible with 12 or more).</li>
 * <li>If the last counter lands in an enemy pit that then holds 2 or 3, those are captured, along with each unbroken
 * run of 2s and 3s in the enemy pits just before it. A move that would capture every enemy counter (a grand slam) is
 * allowed but captures nothing.</li>
 * <li>A player whose opponent has no counters must sow into the opponent's row if any move can. When the player to
 * move has no legal move, each player takes the counters left on their own side and the game ends.</li>
 * <li>25 captured wins; 24 each is a draw. A hundred moves without a capture also end it, each taking their own side.</li>
 * </ul>
 */
public class SowingGame implements CellGame {
    public static final int PITS = 12, START = 4, TOTAL = PITS * START, TO_WIN = TOTAL / 2 + 1;
    public static final int QUIET_LIMIT = 100;
    private static final int VERSION = 1;

    private final int[] pits = new int[PITS];
    private final int[] stores = new int[2];
    private int toMove;
    private int winner = NONE;
    private int quiet;
    private int lastSown = NONE;

    public SowingGame() {
        reset();
    }

    public static int owner(int pit) {
        return pit < 6 ? 0 : 1;
    }

    @Override
    public int cells() {
        return PITS;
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
        return pits[cell];
    }

    public int store(int seat) {
        return stores[seat];
    }

    /** The pit sown from on the last move, for drawing; {@link #NONE} at the start. */
    public int lastSown() {
        return lastSown;
    }

    @Override
    public int selected() {
        return NONE;
    }

    private int sideTotal(int[] board, int seat) {
        int n = 0;
        for (int p = seat * 6; p < seat * 6 + 6; p++) n += board[p];
        return n;
    }

    /** Sows a pit on a copy of the board; returns the copy with the last pit index in slot {@link #PITS}. */
    private int[] sow(int pit) {
        int[] b = Arrays.copyOf(pits, PITS + 1);
        int seeds = b[pit];
        b[pit] = 0;
        int i = pit;
        while (seeds > 0) {
            i = (i + 1) % PITS;
            if (i == pit) continue;
            b[i]++;
            seeds--;
        }
        b[PITS] = i;
        return b;
    }

    /** Whether the seat to move may sow this pit now, feeding rule included. */
    public boolean legal(int pit) {
        if (winner != NONE || pit < 0 || pit >= PITS || owner(pit) != toMove || pits[pit] == 0) return false;
        if (sideTotal(pits, 1 - toMove) > 0) return true;
        return sideTotal(sow(pit), 1 - toMove) > 0;
    }

    private boolean anyLegal() {
        for (int p = toMove * 6; p < toMove * 6 + 6; p++) if (legal(p)) return true;
        return false;
    }

    @Override
    public boolean isTarget(int cell) {
        return legal(cell);
    }

    @Override
    public Click click(int cell) {
        if (winner != NONE) return Click.refused("over");
        if (cell < 0 || cell >= PITS) return Click.refused("off_board");
        if (owner(cell) != toMove) return Click.refused("not_your_pit");
        if (pits[cell] == 0) return Click.refused("empty_pit");
        if (!legal(cell)) return Click.refused("must_feed");
        return Click.moved(Click.Kind.SOW, play(cell));
    }

    /** Plays a legal pit and passes the turn; returns the counters captured. */
    public int play(int pit) {
        int[] b = sow(pit);
        int last = b[PITS];
        int enemy = 1 - toMove;
        int taken = 0;
        if (owner(last) == enemy) {
            for (int j = last; j >= 0 && owner(j) == enemy && (b[j] == 2 || b[j] == 3); j--) taken += b[j];
            if (taken > 0 && taken < sideTotal(b, enemy)) {
                for (int j = last; j >= 0 && owner(j) == enemy && (b[j] == 2 || b[j] == 3); j--) b[j] = 0;
            } else {
                taken = 0;
            }
        }
        System.arraycopy(b, 0, pits, 0, PITS);
        stores[toMove] += taken;
        lastSown = pit;
        quiet = taken > 0 ? 0 : quiet + 1;
        toMove = enemy;
        if (stores[0] >= TO_WIN || stores[1] >= TO_WIN) {
            decide();
        } else if (quiet >= QUIET_LIMIT || !anyLegal()) {
            stores[0] += sideTotal(pits, 0);
            stores[1] += sideTotal(pits, 1);
            Arrays.fill(pits, 0);
            decide();
        }
        return taken;
    }

    private void decide() {
        winner = stores[0] == stores[1] ? DRAW : stores[0] > stores[1] ? 0 : 1;
    }

    @Override
    public void reset() {
        Arrays.fill(pits, START);
        stores[0] = stores[1] = 0;
        toMove = 0;
        winner = NONE;
        quiet = 0;
        lastSown = NONE;
    }

    /** Test and setup hook: replaces the position outright. */
    public void set(int[] pitCounts, int store0, int store1, int seat) {
        System.arraycopy(pitCounts, 0, pits, 0, PITS);
        stores[0] = store0;
        stores[1] = store1;
        toMove = seat;
        winner = NONE;
        quiet = 0;
    }

    @Override
    public int[] save() {
        int[] data = new int[7 + PITS];
        data[0] = VERSION;
        data[1] = toMove;
        data[2] = winner;
        data[3] = quiet;
        data[4] = stores[0];
        data[5] = stores[1];
        data[6] = lastSown;
        System.arraycopy(pits, 0, data, 7, PITS);
        return data;
    }

    @Override
    public void load(int[] data) {
        if (data == null || data.length != 7 + PITS || data[0] != VERSION) {
            reset();
            return;
        }
        toMove = data[1] & 1;
        winner = data[2];
        quiet = data[3];
        stores[0] = data[4];
        stores[1] = data[5];
        lastSown = data[6];
        System.arraycopy(data, 7, pits, 0, PITS);
    }
}
