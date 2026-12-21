package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.StringIdentifiable;

/**
 * Never placed: its states only carry the crucible's moving pieces as baked block models, which the crucible's
 * renderer draws lifted, tipped and turned; one set per {@link SmithingStyle}.
 */
public class CruciblePieceBlock extends Block {
    public enum Piece implements StringIdentifiable {
        LID, POT, GEAR, CRANK;

        @Override
        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Piece> PIECE = EnumProperty.of("piece", Piece.class);
    public static final EnumProperty<SmithingStyle> STYLE = EnumProperty.of("style", SmithingStyle.class);

    public CruciblePieceBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(PIECE, Piece.LID).with(STYLE, SmithingStyle.STANDARD));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PIECE, STYLE);
    }
}
