package net.sevenstars.middleearth.features.boardgames.rules;

import java.util.Arrays;

/**
 * Shared base for square-grid games whose pieces all move like rooks: pick up a piece of yours, then click an empty cell
 * along its rank or file with nothing in between. Subclasses decide which cells a piece may cross or stop on, and
 * what a finished move captures or wins. Cell index = row * size + column.
 */
public abstract class RookGridGame implements CellGame {
    protected final int size;
    protected final int[] board;
    protected int toMove;
    protected int winner = NONE;
    protected int selected = NONE;

    protected RookGridGame(int size) {
        this.size = size;
        this.board = new int[size * size];
    }

    /** Seat owning a piece code, or {@link #NONE} for an empty cell. */
    protected abstract int owner(int piece);

    /** Whether this piece may end its move on the cell (it is known to be empty). */
    protected boolean canStop(int piece, int cell) {
        return true;
    }

    /** Whether this piece may slide over the cell on its way (it is known to be empty). */
    protected boolean canPass(int piece, int cell) {
        return canStop(piece, cell);
    }

    /** Applies captures and win checks after a piece arrived on a cell; returns the number of pieces taken. */
    protected abstract int afterMove(int to);

    /** Fills the start position into {@link #board}. */
    protected abstract void setUp();

    /** Called once the turn has passed, so a subclass can declare a draw (repetition, move limit). */
    protected void afterTurn(int captured) {
    }

    @Override
    public int cells() {
        return board.length;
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

    public int size() {
        return size;
    }

    protected int x(int cell) {
        return cell % size;
    }

    protected int y(int cell) {
        return cell / size;
    }

    protected int at(int x, int y) {
        return x < 0 || y < 0 || x >= size || y >= size ? NONE : y * size + x;
    }

    /** Whether the piece on {@code from} may move to {@code to} this turn. */
    public boolean legal(int from, int to) {
        if (from < 0 || to < 0 || from >= board.length || to >= board.length || from == to) return false;
        int piece = board[from];
        if (piece == 0 || board[to] != 0) return false;
        int fx = x(from), fy = y(from), tx = x(to), ty = y(to);
        if (fx != tx && fy != ty) return false;
        int dx = Integer.signum(tx - fx), dy = Integer.signum(ty - fy);
        for (int cx = fx + dx, cy = fy + dy; cx != tx || cy != ty; cx += dx, cy += dy) {
            int c = at(cx, cy);
            if (board[c] != 0 || !canPass(piece, c)) return false;
        }
        return canStop(piece, to);
    }

    /** Whether the piece on a cell has at least one legal move. */
    public boolean canMove(int from) {
        int fx = x(from), fy = y(from);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            for (int cx = fx + d[0], cy = fy + d[1]; at(cx, cy) != NONE; cx += d[0], cy += d[1]) {
                int c = at(cx, cy);
                if (board[c] != 0) break;
                if (legal(from, c)) return true;
            }
        }
        return false;
    }

    /** Whether a seat has any legal move at all. */
    public boolean hasMove(int seat) {
        for (int c = 0; c < board.length; c++) {
            if (board[c] != 0 && owner(board[c]) == seat && canMove(c)) return true;
        }
        return false;
    }

    @Override
    public boolean isTarget(int cell) {
        return winner == NONE && selected != NONE && legal(selected, cell);
    }

    @Override
    public Click click(int cell) {
        if (winner != NONE) return Click.refused("over");
        if (cell < 0 || cell >= board.length) return Click.refused("off_board");
        int piece = board[cell];
        if (piece != 0 && owner(piece) == toMove) {
            if (cell == selected) {
                selected = NONE;
                return Click.of(Click.Kind.DESELECT);
            }
            if (!canMove(cell)) return Click.refused("stuck");
            selected = cell;
            return Click.of(Click.Kind.SELECT);
        }
        if (piece != 0) return Click.refused("not_yours");
        if (selected == NONE) return Click.refused("pick_first");
        if (!legal(selected, cell)) return Click.refused("illegal");
        return Click.moved(Click.Kind.MOVE, move(selected, cell));
    }

    /** Makes a move known to be legal and passes the turn; returns the number of pieces captured. */
    public int move(int from, int to) {
        board[to] = board[from];
        board[from] = 0;
        selected = NONE;
        int captured = afterMove(to);
        if (winner == NONE) {
            toMove = 1 - toMove;
            if (!hasMove(toMove)) {
                winner = 1 - toMove;
            } else {
                afterTurn(captured);
            }
        }
        return captured;
    }

    /** Test and setup hook: replaces the position outright, with the given seat to move. */
    public void set(int[] cells, int seat) {
        System.arraycopy(cells, 0, board, 0, board.length);
        toMove = seat;
        winner = NONE;
        selected = NONE;
    }

    @Override
    public void reset() {
        Arrays.fill(board, 0);
        toMove = 0;
        winner = NONE;
        selected = NONE;
        setUp();
    }
}
