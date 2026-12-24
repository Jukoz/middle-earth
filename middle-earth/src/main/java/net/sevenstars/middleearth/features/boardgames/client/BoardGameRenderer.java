package net.sevenstars.middleearth.features.boardgames.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.boardgames.BoardGames;
import net.sevenstars.middleearth.features.boardgames.block.BoardGameBlock;
import net.sevenstars.middleearth.features.boardgames.block.BoardGameBlockEntity;
import net.sevenstars.middleearth.features.boardgames.block.BoardKind;
import net.sevenstars.middleearth.features.boardgames.block.BoardPieceBlock;
import net.sevenstars.middleearth.features.boardgames.block.BoardPieceBlock.Piece;
import net.sevenstars.middleearth.features.boardgames.rules.CellGame;
import net.sevenstars.middleearth.features.boardgames.rules.HuntGame;
import net.sevenstars.middleearth.features.boardgames.rules.MerelsGame;
import net.sevenstars.middleearth.features.boardgames.rules.SoldiersGame;
import net.sevenstars.middleearth.features.boardgames.rules.SowingGame;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the pieces on a cell board, plus three kinds of cell marker: an outline under the crosshair, a gold mark on the
 * piece that is picked up, and green marks on every legal target. All positions are in board pixels (see
 * {@link BoardKind}) and are turned into the board's own frame once per frame.
 */
@Environment(EnvType.CLIENT)
public class BoardGameRenderer implements BlockEntityRenderer<BoardGameBlockEntity, BoardGameRenderer.State> {
    private static final float LIFT = 1.5f;
    private static final float[] HOVER = {1, 1, 1}, SELECTED = {1, 0.82f, 0.3f}, TARGET = {0.45f, 1, 0.45f};
    /** Counters drawn in a pit before they start to stack, as a 2 × 3 grid of offsets in pixels. */
    private static final double[][] PIT_SPOTS = {{-1, -1.6}, {1, -1.6}, {-1, 0}, {1, 0}, {-1, 1.6}, {1, 1.6}};
    private static final int PIT_DRAWN = 18, STORE_DRAWN = 36;
    private static final Piece[] COUNTERS = {Piece.COUNTER_GARNET, Piece.COUNTER_BERYL, Piece.COUNTER_IRON, Piece.COUNTER_GOLD};

    private final BlockRenderManager blocks;

    public BoardGameRenderer(BlockEntityRendererFactory.Context context) {
        this.blocks = context.renderManager();
    }

    public static class State extends BlockEntityRenderState {
        BoardKind kind = BoardKind.HUNT;
        Direction facing = Direction.SOUTH;
        final List<Placed> pieces = new ArrayList<>();
        final List<Mark> marks = new ArrayList<>();
    }

    /** A piece model at a board position (pixels), {@code y} above the board surface. */
    record Placed(Piece piece, double u, double v, double y, float turn) {
    }

    record Mark(double u, double v, double w, double d, float[] colour) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(BoardGameBlockEntity board, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(board, state, tickProgress, cameraPos, crumblingOverlay);
        state.kind = board.kind();
        state.facing = board.facing();
        state.pieces.clear();
        state.marks.clear();
        CellGame game = board.game();
        if (state.kind == BoardKind.SOWING) {
            sowing(state, (SowingGame) game, board.getPos());
        } else {
            for (int cell = 0; cell < game.cells(); cell++) {
                Piece piece = piece(state.kind, game.pieceAt(cell));
                if (piece == null) continue;
                double[] c = state.kind.centre(cell);
                state.pieces.add(new Placed(piece, c[0], c[1], cell == game.selected() ? LIFT : 0, turn(board.getPos(), cell)));
            }
        }
        double[] box = state.kind.cellBox();
        if (!game.over()) {
            boolean showTargets = game.selected() != CellGame.NONE
                || (game instanceof MerelsGame merels && merels.removing());
            for (int cell = 0; showTargets && cell < game.cells(); cell++) {
                if (game.isTarget(cell)) mark(state, cell, box, TARGET);
            }
            if (game.selected() != CellGame.NONE) mark(state, game.selected(), box, SELECTED);
        }
        int hover = hoveredCell(board);
        if (hover != CellGame.NONE) mark(state, hover, box, HOVER);
    }

    private static void mark(State state, int cell, double[] box, float[] colour) {
        double[] c = state.kind.centre(cell);
        state.marks.add(new Mark(c[0], c[1], box[0], box[1], colour));
    }

    /** The cell under the local player's crosshair, if it rests on this board. */
    static int hoveredCell(BoardGameBlockEntity board) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(client.crosshairTarget instanceof BlockHitResult hit) || client.world == null) return CellGame.NONE;
        BlockState hitState = client.world.getBlockState(hit.getBlockPos());
        if (!(hitState.getBlock() instanceof BoardGameBlock)) return CellGame.NONE;
        if (!BoardGameBlock.originPos(hitState, hit.getBlockPos()).equals(board.getPos())) return CellGame.NONE;
        return board.cellAt(hit.getPos());
    }

    private static @Nullable Piece piece(BoardKind kind, int code) {
        return switch (kind) {
            case HUNT -> switch (code) {
                case HuntGame.ATTACKER -> Piece.HUNT_ATTACKER;
                case HuntGame.DEFENDER -> Piece.HUNT_DEFENDER;
                case HuntGame.KING -> Piece.HUNT_KING;
                default -> null;
            };
            case SOLDIERS -> switch (code) {
                case SoldiersGame.LIGHT_SOLDIER -> Piece.SOLDIER_LIGHT;
                case SoldiersGame.LIGHT_LEADER -> Piece.LEADER_LIGHT;
                case SoldiersGame.DARK_SOLDIER -> Piece.SOLDIER_DARK;
                case SoldiersGame.DARK_LEADER -> Piece.LEADER_DARK;
                default -> null;
            };
            case MERELS -> code == 1 ? Piece.MEREL_LIGHT : code == 2 ? Piece.MEREL_DARK : null;
            case SOWING -> null;
        };
    }

    /** A small fixed twist per piece so a row of men doesn't look stamped out. */
    private static float turn(BlockPos pos, int cell) {
        long h = pos.asLong() * 31 + cell * 0x9E3779B97F4A7C15L;
        return (float) ((h >>> 40) % 25) - 12;
    }

    private static void sowing(State state, SowingGame game, BlockPos pos) {
        for (int pit = 0; pit < SowingGame.PITS; pit++) {
            double[] c = state.kind.centre(pit);
            int n = Math.min(game.pieceAt(pit), PIT_DRAWN);
            for (int i = 0; i < n; i++) {
                double[] spot = PIT_SPOTS[i % PIT_SPOTS.length];
                double layer = i / PIT_SPOTS.length;
                double jx = layer * 0.5 * ((i & 1) == 0 ? 1 : -1);
                state.pieces.add(new Placed(counter(pos, pit, i), c[0] + spot[0] + jx, c[1] + spot[1] - layer * 0.4,
                    -1.5 + layer, turn(pos, pit * 64 + i)));
            }
        }
        for (int seat = 0; seat < 2; seat++) {
            double[] c = BoardKind.storeCentre(seat);
            int n = Math.min(game.store(seat), STORE_DRAWN);
            for (int i = 0; i < n; i++) {
                int col = i % 2, row = (i / 2) % 6, layer = i / 12;
                state.pieces.add(new Placed(counter(pos, 20 + seat, i), c[0] - 0.8 + col * 1.6 + layer * 0.3,
                    c[1] - 4.5 + row * 1.8, -1.5 + layer, turn(pos, 2000 + seat * 64 + i)));
            }
        }
    }

    private static Piece counter(BlockPos pos, int pit, int i) {
        long h = (pos.asLong() ^ (pit * 0x632BE59BD9B4E019L)) + i * 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        return COUNTERS[(int) Math.floorMod(h, (long) COUNTERS.length)];
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        int light = state.lightmapCoordinates;
        int overlay = OverlayTexture.DEFAULT_UV;
        BlockState base = BoardGames.BOARD_GAME_PIECE.getDefaultState();
        double surface = state.kind.height / 16.0;
        matrices.push();
        matrices.translate(0.5, 0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.facing.getPositiveHorizontalDegrees()));
        for (Placed p : state.pieces) {
            matrices.push();
            matrices.translate(p.u / 16 - 0.5, surface + p.y / 16, 0.5 - p.v / 16);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p.turn));
            matrices.translate(-0.5, 0, -0.5);
            queue.submitBlockStateModel(matrices, RenderLayers.cutout(),
                blocks.getModel(base.with(BoardPieceBlock.PIECE, p.piece)), 1, 1, 1, light, overlay, 0);
            matrices.pop();
        }
        BlockState marker = base.with(BoardPieceBlock.PIECE, Piece.MARKER);
        for (Mark m : state.marks) {
            matrices.push();
            matrices.translate(m.u / 16 - 0.5, surface + 0.004, 0.5 - m.v / 16);
            matrices.scale((float) (m.w / 16), 1, (float) (m.d / 16));
            matrices.translate(-0.5, 0, -0.5);
            queue.submitBlockStateModel(matrices, TexturedRenderLayers.getBlockTranslucentCull(), blocks.getModel(marker),
                m.colour[0], m.colour[1], m.colour[2], light, overlay, 0);
            matrices.pop();
        }
        matrices.pop();
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }
}
