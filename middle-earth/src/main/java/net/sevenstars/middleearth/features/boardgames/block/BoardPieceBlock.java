package net.sevenstars.middleearth.features.boardgames.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.StringIdentifiable;

/**
 * Never placed in the world: its states only carry the models of the pieces, counters, bones and cell markers that
 * the board renderers draw on top of the boards.
 */
public class BoardPieceBlock extends Block {
    public static final EnumProperty<Piece> PIECE = EnumProperty.of("piece", Piece.class);

    public BoardPieceBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(PIECE, Piece.MARKER));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PIECE);
    }

    public enum Piece implements StringIdentifiable {
        HUNT_ATTACKER, HUNT_DEFENDER, HUNT_KING,
        SOLDIER_LIGHT, SOLDIER_DARK, LEADER_LIGHT, LEADER_DARK,
        MEREL_LIGHT, MEREL_DARK,
        COUNTER_GARNET, COUNTER_BERYL, COUNTER_IRON, COUNTER_GOLD,
        BONE,
        MARKER;

        private final String id = name().toLowerCase();

        @Override
        public String asString() {
            return id;
        }
    }
}
