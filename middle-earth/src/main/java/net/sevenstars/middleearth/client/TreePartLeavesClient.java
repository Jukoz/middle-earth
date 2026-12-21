package net.sevenstars.middleearth.client;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadTransform;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import net.sevenstars.middleearth.client.trees.LeafDetail;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * "Leaf-logged" tree parts: a generated branch piece touching leaves also draws a leaf cube around itself,
 * like waterlogged blocks show water. Nothing is stored; the leaf type is read from the neighbours each time
 * the chunk is drawn, so the overlay goes away when the surrounding leaves are cut. Player-placed pieces never get it.
 */
public final class TreePartLeavesClient {
    // touching leaves on at least this many faces
    private static final int MIN_LEAF_NEIGHBOURS = 1;

    private TreePartLeavesClient() {
    }

    public static void register() {
        LeafDetail.register();
        ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register((model, ctx) ->
                TreeParts.isTreePart(ctx.state()) ? new LeafOverlayModel(model) : model));

        // the leaf faces keep their tint index; colour them as the leaves they copy
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> {
            if (view == null || pos == null || !TreeParts.isTreePart(state)) return -1;
            BlockState leaves = neighbourLeaves(view, pos);
            return leaves == null ? -1 : MinecraftClient.getInstance().getBlockColors().getColor(leaves, view, pos, tintIndex);
        }, TreeParts.parts().toArray(Block[]::new));
    }

    // The most common leaves on the six faces, or null when fewer than MIN_LEAF_NEIGHBOURS faces touch leaves
    // (per-thread scratch: chunk meshing runs this for every branch piece, so it must not allocate)
    @Nullable
    static BlockState neighbourLeaves(BlockRenderView view, BlockPos pos) {
        Scratch scratch = SCRATCH.get();
        BlockState[] found = scratch.found;
        int[] counts = scratch.counts;
        java.util.Arrays.fill(counts, 0);
        int kinds = 0, total = 0;
        BlockPos.Mutable side = scratch.neighbourSide;
        for (Direction direction : DIRECTIONS) {
            BlockState state = view.getBlockState(side.set(pos, direction));
            if (!(state.getBlock() instanceof LeavesBlock)) continue;
            total++;
            int i = 0;
            while (i < kinds && found[i].getBlock() != state.getBlock()) i++;
            if (i == kinds) found[kinds++] = state;
            counts[i]++;
        }
        if (total < MIN_LEAF_NEIGHBOURS) return null;
        int best = 0;
        for (int i = 1; i < kinds; i++) {
            if (counts[i] > counts[best]) best = i;
        }
        BlockState leaves = found[best];
        java.util.Arrays.fill(found, null);
        return leaves;
    }

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    // Reused per meshing thread. The overlay's transform and cull test are fields here rather than lambdas so a
    // branch piece costs no new objects; emitQuads is never re-entered on one thread, neighbourLeaves runs inside it
    // but uses its own fields.
    private static final class Scratch {
        final BlockState[] found = new BlockState[6];
        final int[] counts = new int[6];
        final BlockPos.Mutable neighbourSide = new BlockPos.Mutable();
        final BlockPos.Mutable overlaySide = new BlockPos.Mutable();
        int hidden;
        BlockRenderLayer layer;
        final QuadTransform transform = quad -> {
            quad.renderLayer(layer);
            quad.cullFace(null); // culling is decided in emitQuads, the renderer must not cull again by the wood
            // push the faces a hair out from the centre so they never sit flush with the wood's faces
            for (int i = 0; i < 4; i++) {
                quad.pos(i, inflate(quad.x(i)), inflate(quad.y(i)), inflate(quad.z(i)));
            }
            return true;
        };
        final Predicate<@Nullable Direction> cull = direction -> direction != null && (hidden & (1 << direction.ordinal())) != 0;
    }

    private static final float INFLATE = 1.004f; // each face moves out 0.002 of a block

    private static float inflate(float coordinate) {
        return 0.5f + (coordinate - 0.5f) * INFLATE;
    }

    private static final class LeafOverlayModel extends WrapperBlockStateModel {
        LeafOverlayModel(BlockStateModel wrapped) {
            super(wrapped);
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockRenderView view, BlockPos pos, BlockState state, Random random,
                              Predicate<@Nullable Direction> cullTest) {
            wrapped.emitQuads(emitter, view, pos, state, random, cullTest);
            BlockState leaves = neighbourLeaves(view, pos);
            if (leaves == null) return;
            BlockStateModel leafModel = MinecraftClient.getInstance().getBlockRenderManager().getModel(leaves);

            // A leaf face is hidden only where it meets leaves or another leaf-filled piece (or a full opaque block,
            // where it could never be seen); the wood block's own culling would drop faces that should show
            Scratch scratch = SCRATCH.get();
            BlockPos.Mutable side = scratch.overlaySide;
            int hidden = 0;
            for (Direction direction : DIRECTIONS) {
                side.set(pos, direction);
                if (hidesLeafFace(view, side, view.getBlockState(side))) hidden |= 1 << direction.ordinal();
            }

            LeafDetail.Build build = LeafDetail.current();
            scratch.layer = build == null ? BlockRenderLayer.CUTOUT : LeafDetail.leafLayer(build, pos);
            scratch.hidden = hidden;
            emitter.pushTransform(scratch.transform);
            leafModel.emitQuads(emitter, view, pos, leaves, random, scratch.cull);
            emitter.popTransform();
        }

        private static boolean hidesLeafFace(BlockRenderView view, BlockPos neighbourPos, BlockState neighbour) {
            if (neighbour.getBlock() instanceof LeavesBlock) return true;
            if (neighbour.isOpaqueFullCube()) return true;
            return TreeParts.isTreePart(neighbour) && neighbourLeaves(view, neighbourPos) != null;
        }

        // the result depends on the neighbours, so it must never be cached by state alone
        @Nullable
        @Override
        public Object createGeometryKey(BlockRenderView view, BlockPos pos, BlockState state, Random random) {
            return null;
        }
    }
}
