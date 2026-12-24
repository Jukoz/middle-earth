package net.sevenstars.middleearth.features.boardgames.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.boardgames.BoardGames;
import net.sevenstars.middleearth.features.boardgames.block.BoardPieceBlock;
import net.sevenstars.middleearth.features.boardgames.block.KnucklebonesBlock;
import net.sevenstars.middleearth.features.boardgames.block.KnucklebonesBlockEntity;
import net.sevenstars.middleearth.features.boardgames.rules.KnucklebonesGame;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws the four bones on the mat, each rolled onto the side it landed on. When a new throw arrives the bones tumble
 * through the air for a moment before settling where the server says they fell.
 * <p>The bone model's long axis runs east–west; turning it about that axis brings a different long side up: the top
 * face reads 1, north 3, south 4 and the underside 6.</p>
 */
@Environment(EnvType.CLIENT)
public class KnucklebonesRenderer implements BlockEntityRenderer<KnucklebonesBlockEntity, KnucklebonesRenderer.State> {
    private static final float TUMBLE_TICKS = 14;
    /** Resting spots on the mat (pixels from the mat's near-left corner) and a resting twist for each bone. */
    private static final float[][] SPOTS = {{5, 6, 20}, {9.5f, 5, -35}, {6.5f, 10.5f, 70}, {11, 10, -10}};
    private static final Map<KnucklebonesBlockEntity, Seen> SEEN = new WeakHashMap<>();

    private final BlockRenderManager blocks;

    public KnucklebonesRenderer(BlockEntityRendererFactory.Context context) {
        this.blocks = context.renderManager();
    }

    /** The last throw this client has seen on a mat, and the world time it arrived. */
    private static final class Seen {
        int throwCount;
        float since = -1000;
    }

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        final int[] faces = new int[KnucklebonesGame.BONES];
        float tumble;
        int seed;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(KnucklebonesBlockEntity mat, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(mat, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState block = mat.getCachedState();
        state.facing = block.contains(KnucklebonesBlock.FACING) ? block.get(KnucklebonesBlock.FACING) : Direction.SOUTH;
        KnucklebonesGame game = mat.game();
        float now = mat.getWorld() == null ? 0 : mat.getWorld().getTime() + tickProgress;
        Seen seen = SEEN.computeIfAbsent(mat, m -> {
            Seen s = new Seen();
            s.throwCount = game.throwCount();
            return s;
        });
        if (seen.throwCount != game.throwCount()) {
            seen.throwCount = game.throwCount();
            seen.since = now;
        }
        state.tumble = MathHelper.clamp(1 - (now - seen.since) / TUMBLE_TICKS, 0, 1);
        state.seed = game.throwCount();
        for (int i = 0; i < KnucklebonesGame.BONES; i++) state.faces[i] = game.face(i);
    }

    /** Turn about the bone's long axis that brings a side up. */
    private static float roll(int side) {
        return switch (side) {
            case 3 -> 90;
            case 4 -> -90;
            case 6 -> 180;
            default -> 0;
        };
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        int light = state.lightmapCoordinates;
        BlockState bone = BoardGames.BOARD_GAME_PIECE.getDefaultState().with(BoardPieceBlock.PIECE, BoardPieceBlock.Piece.BONE);
        float t = state.tumble;
        matrices.push();
        matrices.translate(0.5, 0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.facing.getPositiveHorizontalDegrees()));
        for (int i = 0; i < KnucklebonesGame.BONES; i++) {
            float[] spot = SPOTS[i];
            int jitter = (state.seed * 7 + i * 13) % 5 - 2;
            matrices.push();
            // a short hop: up and down once while the tumble runs out
            float hop = (float) Math.sin(t * Math.PI) * 5 / 16f;
            matrices.translate((spot[0] + jitter * 0.4f) / 16 - 0.5, 2 / 16f + hop, 0.5 - (spot[1] - jitter * 0.3f) / 16);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spot[2] + jitter * 9 + t * 540 * (i % 2 == 0 ? 1 : -1)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(roll(state.faces[i]) + t * (720 + i * 90)));
            matrices.translate(-0.5, -1 / 16f, -0.5);
            queue.submitBlockStateModel(matrices, RenderLayers.cutout(), blocks.getModel(bone), 1, 1, 1,
                light, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
        matrices.pop();
    }
}
