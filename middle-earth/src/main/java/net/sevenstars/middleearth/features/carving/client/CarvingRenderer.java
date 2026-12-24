package net.sevenstars.middleearth.features.carving.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.features.carving.CarvingStore;
import net.sevenstars.middleearth.features.carving.StoneCarving;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws carvings as text decals with the polygon-offset text layer (the one signs and block cracks use), so they never
 * z-fight. Each line is drawn twice: a lit lip a fraction lower, then the shadowed groove over it. Ithildin skips both
 * and glows by night where sky light reaches the face, brighter towards full moon.
 */
@Environment(EnvType.CLIENT)
public final class CarvingRenderer {
    private static final int RANGE_CHUNKS = 3;
    private static final double RANGE = 48;
    private static final float MARGIN = 0.875F;
    private static final float LIP = 0.75F;
    private static final float LIFT = 0.002F;
    // the cut sits this far in front of its lit edge, more with distance, so depth precision always keeps them apart
    private static final float STEP_MIN = 0.002F;
    private static final float STEP_PER_BLOCK = 0.0004F;

    private CarvingRenderer() {
    }

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(CarvingRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientWorld world = client.world;
        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (world == null || matrices == null || consumers == null) return;
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        int cx = ChunkSectionPos.getSectionCoordFloored(camera.x);
        int cz = ChunkSectionPos.getSectionCoordFloored(camera.z);
        float night = nightGlow(world);
        for (int dx = -RANGE_CHUNKS; dx <= RANGE_CHUNKS; dx++) {
            for (int dz = -RANGE_CHUNKS; dz <= RANGE_CHUNKS; dz++) {
                WorldChunk chunk = world.getChunkManager().getChunk(cx + dx, cz + dz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                List<StoneCarving> carvings = chunk.getAttached(CarvingStore.CARVINGS);
                if (carvings == null) continue;
                for (StoneCarving carving : carvings) {
                    if (carving.pos().toCenterPos().squaredDistanceTo(camera) < RANGE * RANGE) {
                        draw(client.textRenderer, world, matrices.peek().getPositionMatrix(), consumers, camera, carving, night);
                    }
                }
            }
        }
    }

    private static void draw(TextRenderer font, ClientWorld world, Matrix4f view, VertexConsumerProvider consumers, Vec3d camera,
                             StoneCarving carving, float night) {
        BlockPos pos = carving.pos();
        Direction face = carving.face();
        BlockState state = world.getBlockState(pos);
        Box box = CarvingStore.carvable(state) ? CarvingStore.box(world, pos, state) : null;
        if (box == null) return;

        Vector3f n = face.getUnitVector();
        Vector3f u = carving.up().getUnitVector();
        Vector3f r = new Vector3f(u).cross(n);
        double half = Math.abs(n.x) * box.getLengthX() + Math.abs(n.y) * box.getLengthY() + Math.abs(n.z) * box.getLengthZ();
        Vec3d centre = box.getCenter().add(n.x * half / 2, n.y * half / 2, n.z * half / 2).add(pos.getX(), pos.getY(), pos.getZ());
        if (camera.subtract(centre).dotProduct(new Vec3d(n.x, n.y, n.z)) <= 0) return;
        boolean flush = Math.abs(centre.getComponentAlongAxis(face.getAxis()) - pos.toCenterPos().getComponentAlongAxis(face.getAxis())) > 0.499;
        if (flush && world.getBlockState(pos.offset(face)).isOpaqueFullCube()) return;

        int color;
        int lip = 0;
        int light;
        if (carving.ithildin()) {
            float glow = night * world.getLightLevel(LightType.SKY, pos.offset(face)) / 15F;
            if (glow < 0.03F) return;
            color = Math.round(0x20 + glow * 0xDF) << 24 | CarvedText.ITHILDIN;
            light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        } else {
            color = CarvedText.groove(state, world, pos);
            lip = CarvedText.lip(state, world, pos);
            light = WorldRenderer.getLightmapCoordinates(world, pos.offset(face));
        }

        float width = (float) (Math.abs(r.x) * box.getLengthX() + Math.abs(r.y) * box.getLengthY() + Math.abs(r.z) * box.getLengthZ());
        float height = (float) (Math.abs(u.x) * box.getLengthX() + Math.abs(u.y) * box.getLengthY() + Math.abs(u.z) * box.getLengthZ());
        List<String> lines = carving.lines();
        int lineHeight = CarvedText.lineHeight(carving.script());
        int widest = 1;
        List<CarvedText.Line> laid = new ArrayList<>();
        for (String line : lines) {
            CarvedText.Line l = CarvedText.layout(font, carving.script(), line);
            laid.add(l);
            widest = Math.max(widest, l.width());
        }
        float scale = Math.min(height * MARGIN / (StoneCarving.maxLines(carving.large()) * lineHeight), width * MARGIN / widest);

        Matrix4f m = new Matrix4f(view)
            .translate((float) (centre.x - camera.x) + n.x * LIFT, (float) (centre.y - camera.y) + n.y * LIFT, (float) (centre.z - camera.z) + n.z * LIFT)
            .mul(new Matrix4f(r.x, r.y, r.z, 0, -u.x, -u.y, -u.z, 0, n.x, n.y, n.z, 0, 0, 0, 0, 1))
            .scale(scale, scale, 1);
        float step = Math.max(STEP_MIN, (float) camera.distanceTo(centre) * STEP_PER_BLOCK);
        Matrix4f cut = new Matrix4f(m).translate(0, 0, step);
        float y = -lines.size() * lineHeight / 2F + CarvedText.topOffset(carving.script());
        for (CarvedText.Line line : laid) {
            float x = -line.width() / 2F;
            for (CarvedText.Piece piece : line.pieces()) {
                if (!carving.ithildin()) {
                    font.draw(piece.text(), x + piece.x(), y + LIP, lip, false, m, consumers, TextRenderer.TextLayerType.POLYGON_OFFSET, 0, light);
                }
                font.draw(piece.text(), x + piece.x(), y, color, false, cut, consumers, TextRenderer.TextLayerType.POLYGON_OFFSET, 0, light);
            }
            y += lineHeight;
        }
    }

    /** 0 by day, up to 1 at night under a full moon, 0.25 at new moon. */
    private static float nightGlow(ClientWorld world) {
        long time = world.getTimeOfDay();
        float t = time % 24000L;
        float dark = t < 12500 || t > 23500 ? 0 : t < 13500 ? (t - 12500) / 1000F : t > 22500 ? (23500 - t) / 1000F : 1;
        int phase = (int) (time / 24000L % 8L);
        return dark * (0.25F + 0.75F * Math.abs(phase - 4) / 4F);
    }
}
