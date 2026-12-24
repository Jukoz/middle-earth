package net.sevenstars.middleearth.features.boardgames.rules;

/**
 * The soldiers' game of Cardolan, played on an 8×8 slab like the old game of latrunculi. Each side lines up seven
 * soldiers and a leader on its back row; seat 0 (light, row 7) moves first. Every piece moves like a rook.
 * <ul>
 * <li>Custodial capture along ranks and files: an enemy soldier caught between the moving piece and a friendly piece
 * (soldier or leader) is taken. Moving in between two enemies is safe.</li>
 * <li>Leaders cannot be taken, only hemmed in.</li>
 * <li>A side that cannot move loses. Fifty moves each with no capture end the game in a draw.</li>
 * </ul>
 */
public class SoldiersGame extends RookGridGame {
    public static final int SIZE = 8;
    public static final int LIGHT_SOLDIER = 1, LIGHT_LEADER = 2, DARK_SOLDIER = 3, DARK_LEADER = 4;
    /** Plies (single moves) without a capture before the game is drawn: fifty moves for each side. */
    public static final int QUIET_LIMIT = 100;
    private static final int VERSION = 1;

    private int quiet;

    public SoldiersGame() {
        super(SIZE);
        reset();
    }

    @Override
    protected void setUp() {
        quiet = 0;
        for (int x = 0; x < SIZE; x++) {
            board[at(x, SIZE - 1)] = x == 3 ? LIGHT_LEADER : LIGHT_SOLDIER;
            board[at(x, 0)] = x == 4 ? DARK_LEADER : DARK_SOLDIER;
        }
    }

    @Override
    protected int owner(int piece) {
        return switch (piece) {
            case LIGHT_SOLDIER, LIGHT_LEADER -> 0;
            case DARK_SOLDIER, DARK_LEADER -> 1;
            default -> NONE;
        };
    }

    public static boolean isLeader(int piece) {
        return piece == LIGHT_LEADER || piece == DARK_LEADER;
    }

    @Override
    protected int afterMove(int to) {
        int mover = owner(board[to]);
        int captured = 0;
        int tx = x(to), ty = y(to);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int n = at(tx + d[0], ty + d[1]);
            int beyond = at(tx + 2 * d[0], ty + 2 * d[1]);
            if (n == NONE || beyond == NONE || board[n] == 0 || isLeader(board[n])) continue;
            if (owner(board[n]) == 1 - mover && owner(board[beyond]) == mover) {
                board[n] = 0;
                captured++;
            }
        }
        return captured;
    }

    @Override
    protected void afterTurn(int captured) {
        quiet = captured > 0 ? 0 : quiet + 1;
        if (quiet >= QUIET_LIMIT) winner = DRAW;
    }

    public int quietPlies() {
        return quiet;
    }

    @Override
    public int[] save() {
        int[] data = new int[5 + board.length];
        data[0] = VERSION;
        data[1] = toMove;
        data[2] = winner;
        data[3] = selected;
        data[4] = quiet;
        System.arraycopy(board, 0, data, 5, board.length);
        return data;
    }

    @Override
    public void load(int[] data) {
        if (data == null || data.length != 5 + board.length || data[0] != VERSION) {
            reset();
            return;
        }
        toMove = data[1] & 1;
        winner = data[2];
        selected = data[3];
        quiet = data[4];
        System.arraycopy(data, 5, board, 0, board.length);
    }
}
