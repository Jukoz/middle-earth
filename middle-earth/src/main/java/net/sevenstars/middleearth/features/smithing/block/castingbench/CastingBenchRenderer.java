package net.sevenstars.middleearth.features.smithing.block.castingbench;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.SpriteHolder;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleMould;
import net.sevenstars.middleearth.features.smithing.client.CrucibleCarryPose;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.features.smithing.item.CruciblePour;
import net.sevenstars.middleearth.features.smithing.item.PourStance;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.minecraft.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a bench's cast on its top. A fresh pour spreads through the moulds and the channels cell by cell as the metal
 * reaches them (BenchFlow) and lies liquid {@link CastingBenchBlockEntity#LIQUID_TICKS} once full; then the channels and gates have drained to plain clay grooves and the
 * cast is set metal of its own colour under the hot-item overlay, which fades with its heat on the hot items' curve, as
 * does the warm halo it throws on the clay round it. While a player pours onto this bench, it also draws their stream.
 */
@Environment(EnvType.CLIENT)
public class CastingBenchRenderer implements BlockEntityRenderer<CastingBenchBlockEntity, CastingBenchRenderer.State> {
    private static final SpriteIdentifier MOLTEN = block("block/foundry_molten");
    private static final int FULL_BRIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    // molten metal in the thin runners, a touch redder than in the slots
    private static final int RUNNER = 0xFFF2B49A;
    private static final SpriteIdentifier STREAM = block("block/crucible_pour_stream");
    private static final float Y = CastingBenchBlock.TOP;
    // the stream's voxel in px (its bar is two across), texel rows scrolled per tick, and the tongue over the lip in px
    private static final float VOXEL = 0.85F, SCROLL = 1.5F, TONGUE = 2 * VOXEL;
    private static final Map<CrucibleMould, SpriteIdentifier> CAST = new EnumMap<>(CrucibleMould.class),
        HOT = new EnumMap<>(CrucibleMould.class), HALO = new EnumMap<>(CrucibleMould.class);
    // the mirrored plates' own art (BenchCells.mirrored), shaded as lit from the same side
    private static final SpriteIdentifier[] PLATE_MIRRORED = {block("block/casting_bench/cast_armor_plate_mirror"),
        block("block/casting_bench/hot_armor_plate_mirror"), block("block/casting_bench/halo_armor_plate_mirror")};
    private static final Map<CrucibleMould, Map<BenchShape, SpriteIdentifier>> DRAINED = new EnumMap<>(CrucibleMould.class);

    static {
        for (CrucibleMould mould : CrucibleMould.values()) {
            CAST.put(mould, block("block/casting_bench/cast_" + mould.asString()));
            HOT.put(mould, block("block/casting_bench/hot_" + mould.asString()));
            HALO.put(mould, block("block/casting_bench/halo_" + mould.asString()));
            Map<BenchShape, SpriteIdentifier> drained = new EnumMap<>(BenchShape.class);
            for (BenchShape shape : BenchShape.values()) {
                drained.put(shape, block("block/casting_bench/drained/" + mould.asString() + "_" + shape.asString()));
            }
            DRAINED.put(mould, drained);
        }
    }

    private final SpriteHolder sprites;

    public CastingBenchRenderer(BlockEntityRendererFactory.Context context) {
        this.sprites = context.spriteHolder();
    }

    private static SpriteIdentifier block(String path) {
        return new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, MiddleEarth.id(path));
    }

    public static class State extends BlockEntityRenderState {
        boolean cast, liquid;
        CrucibleMould mould = CrucibleMould.INGOT;
        BenchShape shape = BenchShape.SINGLE;
        int[] arrival;
        // the cells of the pieces the cast holds; the rest of the mould stays empty
        boolean[] filled;
        boolean mirrored;
        float steps;
        // each pouring player's stream, from the crucible's lip to the landing cell, in pixels from this bench
        final List<float[]> streams = new ArrayList<>();
        float time;
        int tint = 0xFFFFFFFF;
        float glow;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(CastingBenchBlockEntity bench, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(bench, state, tickProgress, cameraPos, crumblingOverlay);
        World world = bench.getWorld();
        BlockState block = bench.getCachedState();
        state.streams.clear();
        if (world != null && block.getBlock() instanceof CastingBenchBlock) {
            streams(world, bench.getPos(), tickProgress, state.streams);
            state.time = world.getTime() + tickProgress;
        }
        state.cast = world != null && bench.hasCast() && block.getBlock() instanceof CastingBenchBlock;
        if (!state.cast) return;
        state.mould = bench.castMould();
        state.shape = block.get(CastingBenchBlock.SHAPE);
        state.liquid = bench.liquid(world.getTime());
        state.arrival = BenchFlow.arrival(state.mould, bench.sourceShape(), bench.fromSource());
        state.steps = (world.getTime() - bench.landed() + tickProgress) * BenchFlow.SPEED;
        state.mirrored = BenchCells.mirrored(state.mould, state.shape);
        state.filled = filled(state.mould, state.shape, state.arrival, bench.cast().getCount());
        MetalTypes metal = bench.metal();
        state.tint = 0xFF000000 | (metal == null || metal == MetalTypes.EMPTY ? 0xFFFFFF : metal.getColor());
        state.glow = state.liquid ? reached(state.arrival, state.steps) : fade(bench.heat());
    }

    // the cells of the first count pieces the metal reaches
    private static boolean[] filled(CrucibleMould mould, BenchShape shape, int[] arrival, int count) {
        List<int[]> pieces = new ArrayList<>(BenchCells.pieces(mould, shape));
        pieces.sort(java.util.Comparator.comparingInt(p -> {
            int first = Integer.MAX_VALUE;
            for (int c : p) if (arrival[c] >= 0) first = Math.min(first, arrival[c]);
            return first;
        }));
        boolean[] out = new boolean[256];
        for (int k = 0; k < Math.min(count, pieces.size()); k++) for (int c : pieces.get(k)) out[c] = true;
        return out;
    }

    // whether a liquid cell shows: gates and channels always, piece cells only for the pieces poured
    private static boolean shown(State state, boolean[] cavities, int i) {
        return !cavities[i] || state.filled[i] || BenchCells.gate(state.mould, state.shape, i);
    }

    // how much of the bench the spreading metal has reached; the halo follows it while the metal is liquid
    private static float reached(int[] arrival, float steps) {
        int wet = 0, in = 0;
        for (int a : arrival) {
            if (a < 0) continue;
            wet++;
            if (a <= steps) in++;
        }
        return wet == 0 ? 1 : (float) in / wet;
    }

    /** The hot items' overlay strength at heat h: full from 85, falling steeply below. */
    static float fade(int heat) {
        float t = 1 - MathHelper.clamp(heat / 85F, 0, 1);
        return 1 - t * t * t;
    }

    /** Each pouring player's stream into the target at {@code pos}, for {@link #stream}, in pixels from it. */
    public static void streams(World world, BlockPos pos, float tickProgress, List<float[]> out) {
        for (PlayerEntity player : world.getPlayers()) {
            ItemStack tongs = player.getMainHandStack();
            CruciblePour pour = tongs.get(DataComponentTypesME.CRUCIBLE_POUR);
            if (pour == null || !pos.equals(pour.bench()) || !CruciblePour.streaming(CrucibleCarryPose.age(player, tickProgress))) continue;
            CrucibleLoad load = CrucibleTongsItem.load(tongs);
            // from the stance's lip, not the player's, so the stream stays put whatever the walk did
            PourStance stance = PourStance.of(player, pos, net.sevenstars.middleearth.features.smithing.item.PourTarget.land(world, pos), pour.side());
            float yaw = stance.yaw() * MathHelper.RADIANS_PER_DEGREE, rx = -MathHelper.cos(yaw), rz = -MathHelper.sin(yaw);
            Vec3d hand = player == net.minecraft.client.MinecraftClient.getInstance().player
                ? net.sevenstars.middleearth.features.smithing.client.PourClient.handLip() : null;
            Vec3d lip = hand != null ? hand : stance.lip();
            Vec3d from = lip.subtract(Vec3d.of(pos)).multiply(16);
            Vec3d to = stance.land().subtract(Vec3d.of(pos)).multiply(16);
            out.add(new float[]{(float) from.x, (float) from.y, (float) from.z, (float) to.x, (float) to.y, (float) to.z, rx, rz,
                load == null ? 0 : load.heatAt(world.getTime())});
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        if (!state.streams.isEmpty()) {
            matrices.push();
            matrices.scale(1 / 16F, 1 / 16F, 1 / 16F);
            Sprite pour = sprites.getSprite(STREAM);
            queue.submitCustom(matrices, RenderLayers.beaconBeam(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, false), (entry, buffer) -> {
                for (float[] s : state.streams) stream(buffer, entry, pour, s, state.time);
            });
            matrices.pop();
        }
        if (!state.cast) return;
        matrices.push();
        matrices.scale(1 / 16F, 1 / 16F, 1 / 16F);
        RenderLayer glow = RenderLayers.beaconBeam(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, true);
        int alpha = (int) (255 * state.glow) << 24;
        if (state.liquid) {
            Sprite molten = sprites.getSprite(MOLTEN);
            boolean[] cells = BenchCells.liquid(state.mould, state.shape), cavities = BenchCells.cavities(state.mould, state.shape);
            queue.submitCustom(matrices, RenderLayers.beaconBeam(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, false), (entry, buffer) -> {
                for (int i = 0; i < 256; i++) {
                    if (cells[i] && shown(state, cavities, i) && state.arrival[i] >= 0 && state.arrival[i] <= state.steps) top(buffer, entry, molten, i % 16, i / 16, i % 16 + 1, i / 16 + 1, Y + 0.02F, FULL_BRIGHT,
                        cavities[i] && !BenchCells.gate(state.mould, state.shape, i) ? 0xFFFFFFFF : RUNNER);
                }
            });
        } else {
            Sprite cast = sprites.getSprite(state.mirrored ? PLATE_MIRRORED[0] : CAST.get(state.mould)), drained = sprites.getSprite(DRAINED.get(state.mould).get(state.shape));
            queue.submitCustom(matrices, RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE),
                (entry, buffer) -> {
                    top(buffer, entry, drained, 0, 0, 16, 16, Y + 0.015F, state.lightmapCoordinates, 0xFFFFFFFF);
                    cells(buffer, entry, cast, state.filled, Y + 0.02F, state.lightmapCoordinates, state.tint);
                });
            if (alpha != 0) {
                Sprite hot = sprites.getSprite(state.mirrored ? PLATE_MIRRORED[1] : HOT.get(state.mould));
                queue.getBatchingQueue(1).submitCustom(matrices, glow,
                    (entry, buffer) -> cells(buffer, entry, hot, state.filled, Y + 0.03F, FULL_BRIGHT, alpha | 0xFFFFFF));
            }
        }
        if (alpha != 0) {
            Sprite halo = sprites.getSprite(state.mirrored ? PLATE_MIRRORED[2] : HALO.get(state.mould));
            queue.getBatchingQueue(1).submitCustom(matrices, glow,
                (entry, buffer) -> top(buffer, entry, halo, 0, 0, 16, 16, Y + 0.01F, FULL_BRIGHT, alpha | 0xFFFFFF));
        }
        matrices.pop();
    }

    /*
     * The stream as a bar of 2x2 voxels, one texel of crucible_pour_stream per voxel face: a short level tongue over the
     * rim out to the lip (toward the player's right), then one straight fall to the landing point, the tongue run past
     * the turn by the bar's half width so the corner closes. The texel rows run on unbroken and scroll down a row at a
     * time; the metal whitens at the lip and cools to orange in four steps as it falls, and the whole by its heat.
     * s: lip xyz, landing xyz (px from the bench), the player's right (x, z), heat 0..1.
     */
    public static void stream(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, float[] s, float time) {
        Vector3f lip = new Vector3f(s[0], s[1], s[2]), land = new Vector3f(s[3], s[4], s[5]);
        Vector3f right = new Vector3f(s[6], 0, s[7]), fall = new Vector3f(land).sub(lip);
        float length = fall.length();
        if (length < VOXEL || fall.y >= 0) return;
        fall.div(length);
        float turn = miter(right, fall);
        int scroll = (int) Math.floor(time * SCROLL);
        Vector3f tongue = new Vector3f(right).mul(-TONGUE).add(lip);
        int row = leg(buffer, entry, sprite, tongue, right, TONGUE, 0, turn, 0, scroll, s, new Vector3f(0, 1, 0));
        row = leg(buffer, entry, sprite, lip, fall, length, turn, 0, row, scroll, s, right);
        // the splash: a 4x4 voxel pool where it lands
        float h = 2 * VOXEL, y = land.y + 0.04F;
        int color = streamColor(row, s[8]);
        float u0 = sprite.getFrameU(0), u1 = sprite.getFrameU(4 / 16F), v0 = sprite.getFrameV(0), v1 = sprite.getFrameV(4 / 16F);
        quad(buffer, entry, color, land.x - h, y, land.z - h, u0, v0, land.x + h, y, land.z - h, u1, v0,
            land.x + h, y, land.z + h, u1, v1, land.x - h, y, land.z + h, u0, v1);
    }

    // how far a leg runs past the joint where the bar turns from a to b, so the outer corner closes
    private static float miter(Vector3f a, Vector3f b) {
        float turn = (float) Math.acos(MathHelper.clamp(a.dot(b), -1, 1));
        return VOXEL * (float) Math.tan(turn / 2);
    }

    // one straight leg from p along d for len px, run back by before and on by after, its faces squared to hint;
    // returns the next texel row
    private static int leg(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, Vector3f p, Vector3f d, float len,
                           float before, float after, int row, int scroll, float[] s, Vector3f hint) {
        Vector3f side = new Vector3f(hint);
        side.sub(new Vector3f(d).mul(side.dot(d)));
        if (side.lengthSquared() < 1e-4F) side.set(1, 0, 0);
        side.normalize(VOXEL);
        Vector3f across = new Vector3f(d).cross(side).normalize(VOXEL);
        float start = -before, end = len + after;
        float u0 = sprite.getFrameU(0), u1 = sprite.getFrameU(2 / 16F);
        int n = 0;
        for (float t = start; t < end - 1e-3F; t += VOXEL, n++) {
            float t1 = Math.min(end, t + VOXEL);
            int r = Math.floorMod(row + n - scroll, 16), color = streamColor(row + n, s[8]);
            float v0 = sprite.getFrameV(r / 16F), v1 = sprite.getFrameV((r + (t1 - t) / VOXEL) / 16F);
            Vector3f a = new Vector3f(d).mul(t).add(p), b = new Vector3f(d).mul(t1).add(p);
            for (int f = 0; f < 4; f++) {
                Vector3f out = f % 2 == 0 ? side : across, w = f % 2 == 0 ? across : side;
                float k = f < 2 ? 1 : -1, ox = out.x * k, oy = out.y * k, oz = out.z * k;
                quad(buffer, entry, color, a.x + ox - w.x, a.y + oy - w.y, a.z + oz - w.z, u0, v0, a.x + ox + w.x, a.y + oy + w.y, a.z + oz + w.z, u1, v0,
                    b.x + ox + w.x, b.y + oy + w.y, b.z + oz + w.z, u1, v1, b.x + ox - w.x, b.y + oy - w.y, b.z + oz - w.z, u0, v1);
            }
        }
        // the next leg's rows go on from where this leg's own length (not its joint overrun) ends
        return row + Math.round(len / VOXEL);
    }

    // white at the lip, cooling to orange in four steps down the stream, and toward orange as the pot's heat fades
    private static int streamColor(int row, float heat) {
        float t = Math.min(3, row / 6) / 3F * 0.6F + (1 - MathHelper.clamp(heat, 0, 1)) * 0.4F;
        int g = (int) MathHelper.lerp(t, 255, 0x8A), b = (int) MathHelper.lerp(t, 255, 0x4A);
        return 0xFFFF0000 | g << 8 | b;
    }

    // a quad drawn from both sides
    private static void quad(VertexConsumer buffer, MatrixStack.Entry entry, int color, float... p) {
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                int k = (side == 0 ? i : 3 - i) * 5;
                vertex(buffer, entry, p[k], p[k + 1], p[k + 2], p[k + 3], p[k + 4], FULL_BRIGHT, color);
            }
        }
    }

    // an upward face per marked cell
    private static void cells(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, boolean[] on, float y, int light, int color) {
        for (int i = 0; i < 256; i++) if (on[i]) top(buffer, entry, sprite, i % 16, i / 16, i % 16 + 1, i / 16 + 1, y, light, color);
    }

    // an upward face over model pixels x0..x1, z0..z1, taking the sprite's texels at the same place
    private static void top(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, float x0, float z0, float x1, float z1,
                            float y, int light, int color) {
        float u0 = sprite.getFrameU(x0 / 16), u1 = sprite.getFrameU(x1 / 16), v0 = sprite.getFrameV(z0 / 16), v1 = sprite.getFrameV(z1 / 16);
        vertex(buffer, entry, x0, y, z0, u0, v0, light, color);
        vertex(buffer, entry, x0, y, z1, u0, v1, light, color);
        vertex(buffer, entry, x1, y, z1, u1, v1, light, color);
        vertex(buffer, entry, x1, y, z0, u1, v0, light, color);
    }

    private static void vertex(VertexConsumer buffer, MatrixStack.Entry entry, float x, float y, float z, float u, float v, int light, int color) {
        buffer.vertex(entry, x, y, z).color(color).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
    }
}
