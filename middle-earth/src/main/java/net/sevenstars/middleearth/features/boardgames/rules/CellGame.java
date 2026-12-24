package net.sevenstars.middleearth.features.boardgames.rules;

/**
 * Rules for a two-player game played by clicking cells: the hunt game, the soldiers' game, merels and the sowing game.
 * Implementations hold the whole position, enforce every rule and know nothing of blocks or players; the block entity
 * maps clicks to cells and players to seats. Seat 0 always moves first.
 */
public interface CellGame {
    int NONE = -1;
    int DRAW = -2;

    /** Number of clickable cells; cells are numbered from 0. */
    int cells();

    /** Seat whose turn it is. */
    int toMove();

    /** {@link #NONE} while the game runs, {@link #DRAW}, or the winning seat. */
    int winner();

    default boolean over() {
        return winner() != NONE;
    }

    /** What sits on a cell, as a game-specific piece code (0 = empty); the sowing game returns the pit's count. */
    int pieceAt(int cell);

    /** The cell picked up for a move, or {@link #NONE}. */
    int selected();

    /** Whether clicking this cell now would be a legal move or step for the seat to move (used for glowing targets). */
    boolean isTarget(int cell);

    /** One click by the seat to move. Never changes anything when refused. */
    Click click(int cell);

    /** Back to the start position. */
    void reset();

    int[] save();

    /** Restores {@link #save()}; anything malformed resets the game. */
    void load(int[] data);
}
