package net.sevenstars.middleearth.features.boardgames.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The Noldorin king's game, a 7×7 hunt game like brandubh. Eight attackers (seat 0, moving first) hunt a king and his four
 * defenders (seat 1), who start in a cross on the centre throne. Every piece moves like a rook.
 * <ul>
 * <li>Only the king may stop on the throne or a corner; any piece may slide over the empty throne.</li>
 * <li>Custodial capture: a piece sandwiched along a rank or file between the moving piece and a friend, a corner or the
 * empty throne is taken. Moving into a sandwich is safe. The king is armed and helps capture.</li>
 * <li>The king is taken by two attackers like any piece, but on or beside the throne he must be closed in on all four
 * sides (the empty throne counts as one of them).</li>
 * <li>The king wins on reaching a corner; the attackers win by taking him. A seat with no legal move loses, and the
 * third time the same position comes round with the same seat to move the game is drawn.</li>
 * </ul>
 */
public class HuntGame extends RookGridGame {
    public static final int SIZE = 7;
    public static final int ATTACKER = 1, DEFENDER = 2, KING = 3;
    public static final int THRONE = 3 * SIZE + 3;
    private static final int VERSION = 1;

    /** Position hashes since the last capture; a capture makes every earlier position unreachable. */
    private final List<Integer> history = new ArrayList<>();

    public HuntGame() {
        super(SIZE);
        reset();
    }

    @Override
    protected void setUp() {
        history.clear();
        board[THRONE] = KING;
        for (int[] d : new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) {
            board[at(3 + d[0], 3 + d[1])] = DEFENDER;
            board[at(3 + 2 * d[0], 3 + 2 * d[1])] = ATTACKER;
            board[at(3 + 3 * d[0], 3 + 3 * d[1])] = ATTACKER;
        }
        history.add(hash());
    }

    @Override
    protected int owner(int piece) {
        return switch (piece) {
            case ATTACKER -> 0;
            case DEFENDER, KING -> 1;
            default -> NONE;
        };
    }

    public boolean isCorner(int cell) {
        int x = x(cell), y = y(cell);
        return (x == 0 || x == SIZE - 1) && (y == 0 || y == SIZE - 1);
    }

    @Override
    protected boolean canStop(int piece, int cell) {
        return piece == KING || (cell != THRONE && !isCorner(cell));
    }

    @Override
    protected boolean canPass(int piece, int cell) {
        return cell == THRONE || canStop(piece, cell);
    }

    /** Whether a cell counts against a piece of {@code victimSeat}: a piece of the other seat, a corner or the empty throne. */
    private boolean hostile(int cell, int victimSeat) {
        if (cell == NONE) return false;
        if (board[cell] != 0) return owner(board[cell]) == 1 - victimSeat;
        return isCorner(cell) || cell == THRONE;
    }

    @Override
    protected int afterMove(int to) {
        int mover = owner(board[to]);
        if (board[to] == KING && isCorner(to)) {
            winner = 1;
            return 0;
        }
        int captured = 0;
        int tx = x(to), ty = y(to);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int n = at(tx + d[0], ty + d[1]);
            if (n == NONE || board[n] == 0 || owner(board[n]) != 1 - mover) continue;
            if (board[n] == KING) {
                if (kingTaken(n, d)) {
                    board[n] = 0;
                    winner = 0;
                    return captured + 1;
                }
                continue;
            }
            if (hostile(at(tx + 2 * d[0], ty + 2 * d[1]), 1 - mover)) {
                board[n] = 0;
                captured++;
            }
        }
        return captured;
    }

    /** Whether the king on {@code king}, just reached by an attacker moving in direction {@code d}, is taken. */
    private boolean kingTaken(int king, int[] d) {
        int kx = x(king), ky = y(king);
        boolean nearThrone = king == THRONE || Math.abs(kx - 3) + Math.abs(ky - 3) == 1;
        if (!nearThrone) {
            int beyond = at(kx + d[0], ky + d[1]);
            return beyond != NONE && (board[beyond] == ATTACKER || (board[beyond] == 0 && isCorner(beyond)));
        }
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int c = at(kx + s[0], ky + s[1]);
            if (c == NONE) return false;
            if (board[c] != ATTACKER && !(c == THRONE && board[c] == 0)) return false;
        }
        return true;
    }

    @Override
    public void set(int[] cells, int seat) {
        super.set(cells, seat);
        history.clear();
        history.add(hash());
    }

    @Override
    protected void afterTurn(int captured) {
        if (captured > 0) history.clear();
        int h = hash();
        history.add(h);
        int seen = 0;
        for (int earlier : history) {
            if (earlier == h) seen++;
        }
        if (seen >= 3) winner = DRAW;
    }

    private int hash() {
        return Arrays.hashCode(board) * 31 + toMove;
    }

    @Override
    public int[] save() {
        int[] data = new int[5 + board.length + history.size()];
        data[0] = VERSION;
        data[1] = toMove;
        data[2] = winner;
        data[3] = selected;
        System.arraycopy(board, 0, data, 4, board.length);
        data[4 + board.length] = history.size();
        for (int i = 0; i < history.size(); i++) data[5 + board.length + i] = history.get(i);
        return data;
    }

    @Override
    public void load(int[] data) {
        if (data == null || data.length < 5 + board.length || data[0] != VERSION) {
            reset();
            return;
        }
        toMove = data[1] & 1;
        winner = data[2];
        selected = data[3];
        System.arraycopy(data, 4, board, 0, board.length);
        int count = Math.min(data[4 + board.length], data.length - 5 - board.length);
        history.clear();
        for (int i = 0; i < count; i++) history.add(data[5 + board.length + i]);
    }
}
