package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.util.TriState;
import net.fabricmc.fabric.impl.client.indigo.Indigo;
import net.fabricmc.fabric.impl.client.indigo.renderer.aocalc.AoConfig;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.BlockRenderInfo;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.LightDataProvider;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.model.BakedGeometry;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BlockModelPart;
import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.client.render.model.GeometryBakedModel;
import net.minecraft.client.render.model.SimpleBlockStateModel;
import net.minecraft.client.render.model.WeightedBlockStateModel;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.Vector2f;
import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.sevenstars.middleearth.client.settings.OptionsFile;
import org.joml.Vector3fc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.function.Function;

/**
 * A short meshing path for plain blocks, taken inside Indigo's own per-block entry. Blocks whose model is vanilla's
 * single or random-variant model over vanilla baked quads are written straight into the section's layer buffers;
 * every other block goes through Indigo unchanged.
 *
 * The output is meant to match Indigo's byte for byte: the same culling (vanilla's shouldDrawSide), layer, tint, face
 * shade, flat light and the same smooth-lighting maths (a port of Indigo's whole-face case, reading Indigo's own
 * light and AO caches). Smooth-lit blocks only qualify when every quad is a whole block face; flat-lit blocks
 * (plants, emissive blocks, AO off) take any quad shape.
 *
 * While the check is on, a sample of fast-path blocks is also meshed through Indigo into scratch buffers and the bytes
 * compared; a model that ever differs is logged once and left to Indigo for the rest of the session.
 */
@Environment(EnvType.CLIENT)
public final class FastMesher {
    private static final Logger LOGGER = LoggerFactory.getLogger("MiddleEarth/FastMesher");

    private static final boolean ACTIVE = computeActive();
    private static final boolean CHECK = Boolean.parseBoolean(System.getProperty("middleearth.fastMesherCheck", "true"));
    private static final boolean FIX_OFFSET = Indigo.FIX_SMOOTH_LIGHTING_OFFSET;
    private static final boolean FIX_MEAN = Indigo.FIX_MEAN_LIGHT_CALCULATION;

    private static final Object REJECT = new Object();
    private static final Object WEIGHTED_OK = new Object();

    private static final Direction[] DIRS = Direction.values();
    // AoFace neighbours and vertex maps, in Direction order (down, up, north, south, west, east)
    private static final Direction[][] NEIGHBORS = {
            {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH},
            {Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH},
            {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST},
            {Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP},
            {Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH},
            {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH},
    };
    private static final int[][] VERTEX_MAP = {
            {0, 1, 2, 3}, {2, 3, 0, 1}, {3, 0, 1, 2}, {0, 1, 2, 3}, {3, 0, 1, 2}, {1, 2, 3, 0},
    };

    private static final int AXIS_ALIGNED = 2;
    private static final int LIGHT_FACE = 4;
    private static final int WHOLE_FACE = 7;
    private static final float EPS_MIN = 1.0E-4F;
    private static final float EPS_MAX = 0.9999F;

    private FastMesher() {
    }

    private static boolean computeActive() {
        if (!OptionsFile.engineSwitch(FabricLoader.getInstance().getGameDir(), "fastMesher", "mesher")) return false;
        AoConfig mode = Indigo.AMBIENT_OCCLUSION_MODE;
        if (mode != AoConfig.HYBRID && mode != AoConfig.EMULATE) {
            LOGGER.info("Fast chunk meshing off: Indigo's ambient occlusion mode is {}", mode);
            return false;
        }
        return true;
    }

    public static boolean active() {
        return ACTIVE;
    }

    /** Per-model cache slot, added to vanilla's two plain block-state model classes. */
    public interface ModelSlot {
        Object middleearth$fastMesh();

        void middleearth$setFastMesh(Object value);
    }

    public interface SimpleModel extends ModelSlot {
        BlockModelPart middleearth$part();
    }

    public interface WeightedModel extends ModelSlot {
        WeightedPool<BlockStateModel> middleearth$models();
    }

    /** What the mixin into Indigo's terrain context hands over for one block. */
    public interface Context {
        BlockRenderInfo middleearth$info();

        LightDataProvider middleearth$light();

        Random middleearth$random();

        Function<BlockRenderLayer, BufferBuilder> middleearth$buffers();

        void middleearth$setBuffers(Function<BlockRenderLayer, BufferBuilder> buffers);

        /** Runs Indigo's own bufferModel for this block, skipping the fast path. */
        void middleearth$indigo(BlockStateModel model, BlockState state, BlockPos pos);
    }

    /** One model part's quads, flattened with everything Indigo would work out per quad. */
    private static final class PartPlan {
        final boolean ao;
        final boolean wholeFaces;
        final int[] start = new int[8];
        final float[] pos;
        final float[] uv;
        final float[] normal;
        final byte[] face;
        final byte[] flags;
        final byte[] firstCubic;
        final int[] tint;
        final boolean[] shade;
        final int[] emission;
        // held below 64 + 256 so a hot model never wraps; checks run for the first 64 uses, then one in 256
        int uses;

        PartPlan(GeometryBakedModel part) {
            ao = part.useAmbientOcclusion();
            int count = 0;
            for (int i = 0; i <= 6; i++) count += part.getQuads(i < 6 ? DIRS[i] : null).size();
            pos = new float[count * 12];
            uv = new float[count * 8];
            normal = new float[count * 3];
            face = new byte[count];
            flags = new byte[count];
            firstCubic = new byte[count];
            tint = new int[count];
            shade = new boolean[count];
            emission = new int[count];
            boolean whole = true;
            int q = 0;
            for (int i = 0; i <= 6; i++) {
                start[i] = q;
                List<BakedQuad> quads = part.getQuads(i < 6 ? DIRS[i] : null);
                for (BakedQuad quad : quads) {
                    fill(q, quad);
                    if (flags[q] != WHOLE_FACE) whole = false;
                    q++;
                }
            }
            start[7] = q;
            wholeFaces = whole;
        }

        private void fill(int q, BakedQuad quad) {
            for (int v = 0; v < 4; v++) {
                Vector3fc p = quad.getPosition(v);
                pos[q * 12 + v * 3] = p.x();
                pos[q * 12 + v * 3 + 1] = p.y();
                pos[q * 12 + v * 3 + 2] = p.z();
                long packed = quad.getTexcoords(v);
                uv[q * 8 + v * 2] = Vector2f.getX(packed);
                uv[q * 8 + v * 2 + 1] = Vector2f.getY(packed);
            }
            tint[q] = quad.tintIndex();
            shade[q] = quad.shade();
            emission[q] = quad.lightEmission();

            // Indigo's face normal: the nominal face when the quad lies parallel to it, else the diagonals' cross product
            Direction nominal = quad.face();
            float nx, ny, nz;
            if (nominal != null && parallel(q, nominal)) {
                nx = nominal.getOffsetX();
                ny = nominal.getOffsetY();
                nz = nominal.getOffsetZ();
            } else {
                int b = q * 12;
                float dx0 = pos[b + 6] - pos[b], dy0 = pos[b + 7] - pos[b + 1], dz0 = pos[b + 8] - pos[b + 2];
                float dx1 = pos[b + 9] - pos[b + 3], dy1 = pos[b + 10] - pos[b + 4], dz1 = pos[b + 11] - pos[b + 5];
                nx = dy0 * dz1 - dz0 * dy1;
                ny = dz0 * dx1 - dx0 * dz1;
                nz = dx0 * dy1 - dy0 * dx1;
                float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (l != 0.0F) {
                    nx /= l;
                    ny /= l;
                    nz /= l;
                }
            }
            normal[q * 3] = nx;
            normal[q * 3 + 1] = ny;
            normal[q * 3 + 2] = nz;

            Direction light = lightFace(nx, ny, nz);
            face[q] = (byte) light.ordinal();
            int bits = 0;
            if (parallel(q, light)) {
                bits |= AXIS_ALIGNED;
                float c = pos[q * 12 + light.getAxis().ordinal()];
                if (light.getDirection() == Direction.AxisDirection.POSITIVE ? c >= EPS_MAX : c <= EPS_MIN) bits |= LIGHT_FACE;
            }
            if (cubic(q, light)) bits |= 1;
            flags[q] = (byte) bits;
            firstCubic[q] = (byte) firstCubicVertex(q, light);
        }

        private boolean parallel(int q, Direction face) {
            int axis = face.getAxis().ordinal();
            float val = pos[q * 12 + axis];
            return MathHelper.approximatelyEquals(val, pos[q * 12 + 3 + axis])
                    && MathHelper.approximatelyEquals(val, pos[q * 12 + 6 + axis])
                    && MathHelper.approximatelyEquals(val, pos[q * 12 + 9 + axis]);
        }

        private boolean cubic(int q, Direction light) {
            int a, b;
            switch (light) {
                case EAST, WEST -> { a = 1; b = 2; }
                case UP, DOWN -> { a = 0; b = 2; }
                default -> { a = 1; b = 0; }
            }
            int corners = 0;
            for (int v = 0; v < 4; v++) {
                float ca = pos[q * 12 + v * 3 + a];
                float cb = pos[q * 12 + v * 3 + b];
                if (ca <= EPS_MIN) {
                    if (cb <= EPS_MIN) corners |= 1;
                    else if (cb >= EPS_MAX) corners |= 2;
                    else return false;
                } else if (ca >= EPS_MAX) {
                    if (cb <= EPS_MIN) corners |= 4;
                    else if (cb >= EPS_MAX) corners |= 8;
                    else return false;
                } else {
                    return false;
                }
            }
            return corners == 15;
        }

        private int firstCubicVertex(int q, Direction light) {
            float x = pos[q * 12], y = pos[q * 12 + 1], z = pos[q * 12 + 2];
            boolean a, b;
            switch (light) {
                case EAST -> { a = z < EPS_MAX; b = y < EPS_MAX; }
                case WEST -> { a = z > EPS_MIN; b = y < EPS_MAX; }
                case UP -> { a = x > EPS_MIN; b = z > EPS_MIN; }
                case DOWN -> { a = x > EPS_MIN; b = z < EPS_MAX; }
                case SOUTH -> { a = x > EPS_MIN; b = y < EPS_MAX; }
                default -> { a = x < EPS_MAX; b = y < EPS_MAX; }
            }
            int result = 0;
            if (a) result ^= 1;
            if (b) result ^= 3;
            return result;
        }

        private static Direction lightFace(float x, float y, float z) {
            // Indigo's longest axis, ties going to y, then x
            float ax = Math.abs(x), ay = Math.abs(y), az = Math.abs(z);
            int axis = 1;
            float longest = ay;
            if (ax > longest) {
                axis = 0;
                longest = ax;
            }
            if (az > longest) axis = 2;
            return switch (axis) {
                case 0 -> x > 0.0F ? Direction.EAST : Direction.WEST;
                case 2 -> z > 0.0F ? Direction.SOUTH : Direction.NORTH;
                default -> y > 0.0F ? Direction.UP : Direction.DOWN;
            };
        }
    }

    private static PartPlan simplePlan(SimpleModel model) {
        Object cached = model.middleearth$fastMesh();
        if (cached instanceof PartPlan plan) return plan;
        if (cached == REJECT) return null;
        BlockModelPart part = model.middleearth$part();
        PartPlan plan = null;
        if (part != null && part.getClass() == GeometryBakedModel.class
                && ((GeometryBakedModel) part).quads().getClass() == BakedGeometry.class) {
            plan = new PartPlan((GeometryBakedModel) part);
        }
        model.middleearth$setFastMesh(plan == null ? REJECT : plan);
        return plan;
    }

    private static boolean weightedOk(WeightedModel model) {
        Object cached = model.middleearth$fastMesh();
        if (cached == WEIGHTED_OK) return true;
        if (cached == REJECT) return false;
        boolean ok = true;
        for (Weighted<BlockStateModel> entry : model.middleearth$models().getEntries()) {
            BlockStateModel inner = entry.value();
            if (inner.getClass() != SimpleBlockStateModel.class || simplePlan((SimpleModel) inner) == null) {
                ok = false;
                break;
            }
        }
        model.middleearth$setFastMesh(ok ? WEIGHTED_OK : REJECT);
        return ok;
    }

    /** Cheap pre-test: could this model ever take the fast path? */
    public static boolean candidate(BlockStateModel model) {
        if (!ACTIVE) return false;
        Class<?> type = model.getClass();
        if (type == SimpleBlockStateModel.class) return simplePlan((SimpleModel) model) != null;
        if (type == WeightedBlockStateModel.class) return weightedOk((WeightedModel) model);
        return false;
    }

    /**
     * Meshes one candidate block. Returns false, having written nothing, when this block has to go through Indigo after
     * all; the caller then lets Indigo run, which reseeds the random itself.
     */
    public static boolean mesh(Context ctx, Scratch scratch, BlockStateModel model, BlockState state, BlockPos pos) {
        FastMesherStats.CANDIDATES.increment();
        Random random = ctx.middleearth$random();
        random.setSeed(state.getRenderingSeed(pos));
        SimpleBlockStateModel chosen;
        if (model.getClass() == WeightedBlockStateModel.class) {
            BlockStateModel pick = ((WeightedModel) model).middleearth$models().get(random);
            if (pick.getClass() != SimpleBlockStateModel.class) return false;
            chosen = (SimpleBlockStateModel) pick;
        } else {
            chosen = (SimpleBlockStateModel) model;
        }
        PartPlan plan = simplePlan((SimpleModel) chosen);
        if (plan == null) return false;

        BlockRenderInfo info = ctx.middleearth$info();
        info.prepareForBlock(pos, state);
        boolean ao = info.effectiveAo(plan.ao ? TriState.DEFAULT : TriState.FALSE);
        if (ao && !plan.wholeFaces) return false;

        if (CHECK && shouldCheck(plan)) {
            String diff = check(ctx, scratch, plan, ao, model, state, pos);
            if (diff != null) {
                LOGGER.warn("Fast chunk meshing differs from Indigo for {} ({}); that model is meshed by Indigo from now on",
                        state, diff);
                ((ModelSlot) model).middleearth$setFastMesh(REJECT);
                ((ModelSlot) chosen).middleearth$setFastMesh(REJECT);
                FastMesherStats.REJECTED_MODELS.incrementAndGet();
                return false;
            }
            // the check ran Indigo for this block, which reset the shared per-block state
            info.prepareForBlock(pos, state);
        }

        write(ctx, scratch, plan, ao, state, pos, ctx.middleearth$buffers());
        FastMesherStats.FAST.increment();
        return true;
    }

    private static boolean shouldCheck(PartPlan plan) {
        int n = plan.uses;
        plan.uses = n < 64 ? n + 1 : 64 + ((n - 63) & 255);
        return n < 64 || n == 64;
    }

    private static String check(Context ctx, Scratch scratch, PartPlan plan, boolean ao, BlockStateModel model,
                                BlockState state, BlockPos pos) {
        Function<BlockRenderLayer, BufferBuilder> real = ctx.middleearth$buffers();
        try {
            scratch.begin();
            write(ctx, scratch, plan, ao, state, pos, scratch.fast);
            ctx.middleearth$setBuffers(scratch.indigo);
            ctx.middleearth$indigo(model, state, pos);
            return scratch.compare();
        } finally {
            ctx.middleearth$setBuffers(real);
            scratch.end();
        }
    }

    private static void write(Context ctx, Scratch s, PartPlan plan, boolean ao, BlockState state, BlockPos pos,
                              Function<BlockRenderLayer, BufferBuilder> buffers) {
        BlockRenderInfo info = ctx.middleearth$info();
        LightDataProvider light = ctx.middleearth$light();
        BlockRenderView view = info.blockView;
        // fetched on the first drawn quad, like Indigo, so a fully culled block starts no layer
        VertexConsumer out = null;
        s.faceDone = 0;
        s.tintIndex = -1;

        Vec3d offset = state.getModelOffset(pos);
        float tx = (float) ChunkSectionPos.getLocalCoord(pos.getX()) + (float) offset.x;
        float ty = (float) ChunkSectionPos.getLocalCoord(pos.getY()) + (float) offset.y;
        float tz = (float) ChunkSectionPos.getLocalCoord(pos.getZ()) + (float) offset.z;

        for (int list = 0; list <= 6; list++) {
            int from = plan.start[list], to = plan.start[list + 1];
            if (from == to) continue;
            Direction cull = list < 6 ? DIRS[list] : null;
            if (cull != null && !info.shouldDrawSide(cull)) continue;
            for (int q = from; q < to; q++) {
                int color = -1;
                int tintIndex = plan.tint[q];
                if (tintIndex != -1) {
                    if (tintIndex != s.tintIndex) {
                        s.tint = info.blockColor(tintIndex);
                        s.tintIndex = tintIndex;
                    }
                    color = ColorHelper.mix(color, s.tint);
                }
                int e = plan.emission[q];
                int quadLight = LightmapTextureManager.pack(e, e);
                boolean emissive = e == 15;
                Direction lightFace = DIRS[plan.face[q]];
                int[] colors = s.colors;
                int[] lights = s.lights;
                if (ao) {
                    int f = face(s, light, view, state, pos, lightFace, plan.shade[q]);
                    int[] map = VERTEX_MAP[lightFace.ordinal()];
                    int off = plan.firstCubic[q];
                    for (int k = 0; k < 4; k++) {
                        int v = map[(off + k) & 3];
                        colors[v] = ColorHelper.scaleRgb(color, s.ao[f * 4 + k]);
                        lights[v] = emissive ? LightmapTextureManager.MAX_LIGHT_COORDINATE : maxLight(quadLight, s.light[f * 4 + k]);
                    }
                } else {
                    float faceShade = view.getBrightness(lightFace, plan.shade[q]);
                    if (faceShade != 1.0F) color = ColorHelper.scaleRgb(color, faceShade);
                    int l;
                    if (emissive) {
                        l = LightmapTextureManager.MAX_LIGHT_COORDINATE;
                    } else {
                        BlockPos.Mutable at = s.lightPos.set(pos);
                        int flags = plan.flags[q];
                        if (cull != null) at.move(cull);
                        else if ((flags & LIGHT_FACE) != 0 || (flags & AXIS_ALIGNED) != 0 && state.isFullCube(view, pos)) at.move(lightFace);
                        l = maxLight(quadLight, light.light(at, state));
                    }
                    for (int k = 0; k < 4; k++) {
                        colors[k] = color;
                        lights[k] = l;
                    }
                }
                if (out == null) out = buffers.apply(info.effectiveRenderLayer(null));
                float nx = plan.normal[q * 3], ny = plan.normal[q * 3 + 1], nz = plan.normal[q * 3 + 2];
                int p = q * 12, t = q * 8;
                for (int v = 0; v < 4; v++) {
                    out.vertex(plan.pos[p + v * 3] + tx, plan.pos[p + v * 3 + 1] + ty, plan.pos[p + v * 3 + 2] + tz,
                            colors[v], plan.uv[t + v * 2], plan.uv[t + v * 2 + 1], OverlayTexture.DEFAULT_UV, lights[v], nx, ny, nz);
                }
            }
        }
    }

    private static int maxLight(int l0, int l1) {
        if (l0 == 0) return l1;
        if (l1 == 0) return l0;
        return Math.max(l0 & 0xFFFF, l1 & 0xFFFF) | Math.max(l0 & 0xFFFF0000, l1 & 0xFFFF0000);
    }

    // Indigo's smooth light for a face lying on the block side, cached per block by face and shade flag
    private static int face(Scratch s, LightDataProvider data, BlockRenderView world, BlockState blockState, BlockPos pos,
                            Direction lightFace, boolean shade) {
        int index = shade ? lightFace.ordinal() : lightFace.ordinal() + 6;
        int mask = 1 << index;
        if ((s.faceDone & mask) != 0) return index;
        s.faceDone |= mask;

        BlockPos.Mutable lightPos = s.lightPos.set(pos, lightFace);
        BlockPos.Mutable search = s.searchPos;
        Direction[] nb = NEIGHBORS[lightFace.ordinal()];

        search.set(lightPos, nb[0]);
        BlockState st = world.getBlockState(search);
        int light0 = data.light(search, st);
        float ao0 = data.ao(search, st);
        if (!FIX_OFFSET) st = world.getBlockState(search.move(lightFace));
        boolean clear0 = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;

        search.set(lightPos, nb[1]);
        st = world.getBlockState(search);
        int light1 = data.light(search, st);
        float ao1 = data.ao(search, st);
        if (!FIX_OFFSET) st = world.getBlockState(search.move(lightFace));
        boolean clear1 = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;

        search.set(lightPos, nb[2]);
        st = world.getBlockState(search);
        int light2 = data.light(search, st);
        float ao2 = data.ao(search, st);
        if (!FIX_OFFSET) st = world.getBlockState(search.move(lightFace));
        boolean clear2 = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;

        search.set(lightPos, nb[3]);
        st = world.getBlockState(search);
        int light3 = data.light(search, st);
        float ao3 = data.ao(search, st);
        if (!FIX_OFFSET) st = world.getBlockState(search.move(lightFace));
        boolean clear3 = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;

        int cLight0, cLight1, cLight2, cLight3;
        float cAo0, cAo1, cAo2, cAo3;
        boolean cClear0, cClear1, cClear2, cClear3;
        if (!clear2 && !clear0) {
            cAo0 = ao0;
            cLight0 = light0;
            cClear0 = false;
        } else {
            search.set(lightPos, nb[0]).move(nb[2]);
            st = world.getBlockState(search);
            cAo0 = data.ao(search, st);
            cLight0 = data.light(search, st);
            cClear0 = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;
        }
        if (!clear3 && !clear0) {
            cAo1 = ao0;
            cLight1 = light0;
            cClear1 = false;
        } else {
            search.set(lightPos, nb[0]).move(nb[3]);
            st = world.getBlockState(search);
            cAo1 = data.ao(search, st);
            cLight1 = data.light(search, st);
            cClear1 = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;
        }
        if (!clear2 && !clear1) {
            cAo2 = ao1;
            cLight2 = light1;
            cClear2 = false;
        } else {
            search.set(lightPos, nb[1]).move(nb[2]);
            st = world.getBlockState(search);
            cAo2 = data.ao(search, st);
            cLight2 = data.light(search, st);
            cClear2 = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;
        }
        if (!clear3 && !clear1) {
            cAo3 = ao1;
            cLight3 = light1;
            cClear3 = false;
        } else {
            search.set(lightPos, nb[1]).move(nb[3]);
            st = world.getBlockState(search);
            cAo3 = data.ao(search, st);
            cLight3 = data.light(search, st);
            cClear3 = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;
        }

        search.set(pos, lightFace);
        st = world.getBlockState(search);
        int lightCenter;
        boolean clearCenter;
        if (!st.isOpaqueFullCube()) {
            lightCenter = data.light(search, st);
            clearCenter = !st.shouldBlockVision(world, search) || st.getOpacity() == 0;
        } else {
            lightCenter = data.light(pos, blockState);
            clearCenter = !blockState.shouldBlockVision(world, pos) || blockState.getOpacity() == 0;
        }

        float aoCenter = data.ao(lightPos, world.getBlockState(lightPos));
        float shadeBrightness = world.getBrightness(lightFace, shade);
        int o = index * 4;
        s.ao[o] = (ao3 + ao0 + cAo1 + aoCenter) * 0.25F * shadeBrightness;
        s.ao[o + 1] = (ao2 + ao0 + cAo0 + aoCenter) * 0.25F * shadeBrightness;
        s.ao[o + 2] = (ao2 + ao1 + cAo2 + aoCenter) * 0.25F * shadeBrightness;
        s.ao[o + 3] = (ao3 + ao1 + cAo3 + aoCenter) * 0.25F * shadeBrightness;
        s.light[o] = meanLight(light3, light0, cLight1, lightCenter, clear3, clear0, cClear1, clearCenter);
        s.light[o + 1] = meanLight(light2, light0, cLight0, lightCenter, clear2, clear0, cClear0, clearCenter);
        s.light[o + 2] = meanLight(light2, light1, cLight2, lightCenter, clear2, clear1, cClear2, clearCenter);
        s.light[o + 3] = meanLight(light3, light1, cLight3, lightCenter, clear3, clear1, cClear3, clearCenter);
        return index;
    }

    private static int meanLight(int a, int b, int c, int d, boolean clearA, boolean clearB, boolean clearC, boolean clearD) {
        if (!FIX_MEAN) {
            if (a == 0) a = d;
            if (b == 0) b = d;
            if (c == 0) c = d;
            return a + b + c + d >> 2 & 0xFF00FF;
        }
        int aBlock = a & 0xFFFF, aSky = a >>> 16 & 0xFFFF;
        int bBlock = b & 0xFFFF, bSky = b >>> 16 & 0xFFFF;
        int cBlock = c & 0xFFFF, cSky = c >>> 16 & 0xFFFF;
        int dBlock = d & 0xFFFF, dSky = d >>> 16 & 0xFFFF;
        int minBlock = 0x10000, minSky = 0x10000;
        if (clearA) {
            minBlock = aBlock;
            minSky = aSky;
        }
        if (clearB) {
            minBlock = Math.min(minBlock, bBlock);
            minSky = Math.min(minSky, bSky);
        }
        if (clearC) {
            minBlock = Math.min(minBlock, cBlock);
            minSky = Math.min(minSky, cSky);
        }
        if (clearD) {
            minBlock = Math.min(minBlock, dBlock);
            minSky = Math.min(minSky, dSky);
        }
        minBlock &= 0xFFFF;
        minSky &= 0xFFFF;
        a = Math.max(aSky, minSky) << 16 | Math.max(aBlock, minBlock);
        b = Math.max(bSky, minSky) << 16 | Math.max(bBlock, minBlock);
        c = Math.max(cSky, minSky) << 16 | Math.max(cBlock, minBlock);
        d = Math.max(dSky, minSky) << 16 | Math.max(dBlock, minBlock);
        return a + b + c + d >> 2 & 0xFF00FF;
    }

    /** Per builder-thread working state, kept on Indigo's per-thread terrain context. */
    public static final class Scratch {
        final BlockPos.Mutable lightPos = new BlockPos.Mutable();
        final BlockPos.Mutable searchPos = new BlockPos.Mutable();
        final float[] ao = new float[48];
        final int[] light = new int[48];
        final int[] colors = new int[4];
        final int[] lights = new int[4];
        int faceDone;
        int tintIndex;
        int tint;

        // check mode: one scratch builder per layer for each side of the comparison
        private final BlockRenderLayer[] layers = BlockRenderLayer.values();
        private BufferAllocator[] fastAlloc, indigoAlloc;
        private BufferBuilder[] fastOut, indigoOut;
        final Function<BlockRenderLayer, BufferBuilder> fast = layer -> builder(fastAlloc, fastOut, layer);
        final Function<BlockRenderLayer, BufferBuilder> indigo = layer -> builder(indigoAlloc, indigoOut, layer);

        void begin() {
            if (fastAlloc == null) {
                fastAlloc = new BufferAllocator[layers.length];
                indigoAlloc = new BufferAllocator[layers.length];
                fastOut = new BufferBuilder[layers.length];
                indigoOut = new BufferBuilder[layers.length];
            }
        }

        private static BufferBuilder builder(BufferAllocator[] allocs, BufferBuilder[] outs, BlockRenderLayer layer) {
            int i = layer.ordinal();
            if (outs[i] == null) {
                if (allocs[i] == null) allocs[i] = new BufferAllocator(4096);
                outs[i] = new BufferBuilder(allocs[i], VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL);
            }
            return outs[i];
        }

        String compare() {
            for (int i = 0; i < layers.length; i++) {
                BuiltBuffer a = fastOut[i] == null ? null : fastOut[i].endNullable();
                BuiltBuffer b = indigoOut[i] == null ? null : indigoOut[i].endNullable();
                fastOut[i] = null;
                indigoOut[i] = null;
                try {
                    if (a == null && b == null) continue;
                    if (a == null || b == null) return "layer " + layers[i] + ": only " + (a == null ? "Indigo" : "the fast path") + " wrote quads";
                    ByteBuffer x = a.getBuffer(), y = b.getBuffer();
                    if (x.remaining() != y.remaining())
                        return "layer " + layers[i] + ": " + x.remaining() / 32 + " vertices against Indigo's " + y.remaining() / 32;
                    int at = x.mismatch(y);
                    if (at >= 0) return "layer " + layers[i] + ", vertex " + at / 32 + ", " + element(at % 32);
                } finally {
                    if (a != null) a.close();
                    if (b != null) b.close();
                }
            }
            return null;
        }

        void end() {
            if (fastOut == null) return;
            for (int i = 0; i < layers.length; i++) {
                closeQuietly(fastOut[i]);
                closeQuietly(indigoOut[i]);
                fastOut[i] = null;
                indigoOut[i] = null;
                // the scratch memory is native and the build threads can be replaced, so none is kept between checks
                if (fastAlloc[i] != null) fastAlloc[i].close();
                if (indigoAlloc[i] != null) indigoAlloc[i].close();
                fastAlloc[i] = null;
                indigoAlloc[i] = null;
            }
        }

        private static void closeQuietly(BufferBuilder builder) {
            if (builder == null) return;
            BuiltBuffer built = builder.endNullable();
            if (built != null) built.close();
        }

        private static String element(int offset) {
            if (offset < 12) return "position";
            if (offset < 16) return "colour";
            if (offset < 24) return "texture";
            if (offset < 28) return "light";
            return "normal";
        }
    }
}
