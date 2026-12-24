package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BuiltChunkStorage;
import net.minecraft.client.render.ChunkRenderingDataPreparer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Leashable;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.mixin.perf.BuiltChunkStorageInvoker;
import net.sevenstars.middleearth.mixin.perf.EntityRendererInvoker;
import net.sevenstars.middleearth.mixin.perf.WorldRendererChunksAccessor;

/**
 * Entity culling. Vanilla prepares and draws every entity inside the view cone, even behind a hill
 * or in a closed room. Each frame vanilla already works out which chunk sections can be seen from the camera (through
 * air and openings); an entity whose sections are all outside that set is skipped before its render state is built.
 * Big entities and anything while the set isn't ready skip that test. Hi-Z occlusion (HiZ) also hides entities of any
 * size behind the terrain on screen, by the box their renderer draws within, whether or not this culling is turned on.
 * Glowing entities, riders, their mounts and the camera's own are always drawn.
 */
@Environment(EnvType.CLIENT)
public final class EntityCulling {
    private static final BlockPos.Mutable POS = new BlockPos.Mutable();
    private static int culled, culledLastFrame;
    private static boolean unavailable;

    private EntityCulling() {
    }

    public static void frame() {
        culledLastFrame = culled;
        culled = 0;
    }

    public static int culledLastFrame() {
        return culledLastFrame;
    }

    public static boolean visible(WorldRenderer renderer, EntityRenderManager manager, Entity entity, double camX, double camY, double camZ) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (entity == client.getCameraEntity() || entity.isGlowing() || entity.hasPassengers() || entity.hasVehicle()) return true;
        Box box = entity.getBoundingBox();
        if (!hiZVisible(manager, entity, camX, camY, camZ)) return false;
        if (unavailable || !MeOptions.ENTITY_CULLING.getValue()) return true;
        if (box.getLengthX() > 12 || box.getLengthY() > 12 || box.getLengthZ() > 12) return true;
        // without the section accessors (another mod replaced the renderer) everything is drawn
        if (!(renderer instanceof WorldRendererChunksAccessor chunks)) {
            unavailable = true;
            return true;
        }
        BuiltChunkStorage storage = chunks.middleearth$chunks();
        if (!(storage instanceof BuiltChunkStorageInvoker)) return true;
        ChunkRenderingDataPreparer graph = renderer.getChunkRenderingDataPreparer();
        ChunkBuilder.BuiltChunk own = ((BuiltChunkStorageInvoker) storage).middleearth$chunkAt(POS.set(client.gameRenderer.getCamera().getCameraPos().x,
                client.gameRenderer.getCamera().getCameraPos().y, client.gameRenderer.getCamera().getCameraPos().z));
        if (own == null || graph.getInfo(own) == null) return true; // graph not ready (or camera outside the world)
        if (seen(storage, graph, box.minX, box.minY, box.minZ) || seen(storage, graph, box.maxX, box.maxY, box.maxZ)
                || seen(storage, graph, box.minX, box.maxY, box.maxZ) || seen(storage, graph, box.maxX, box.minY, box.minZ)) return true;
        culled++;
        return false;
    }

    // Hi-Z on the box the entity's renderer draws within, grown for models that overhang it. Renderers that may not be
    // culled (lightning, beams, fishing lines), leashed entities and players whose name label shows are left alone
    private static boolean hiZVisible(EntityRenderManager manager, Entity entity, double camX, double camY, double camZ) {
        if (!HiZ.testing() || (entity instanceof Leashable leashable && leashable.isLeashed())) return true;
        if (!(manager.getRenderer(entity) instanceof EntityRendererInvoker renderer) || !renderer.middleearth$canBeCulled(entity)) return true;
        if (entity instanceof PlayerEntity && renderer.middleearth$hasLabel(entity, entity.squaredDistanceTo(camX, camY, camZ))) return true;
        Box box = renderer.middleearth$renderBox(entity);
        double size = Math.max(box.getLengthX(), Math.max(box.getLengthY(), box.getLengthZ()));
        return HiZ.entityVisible(box.expand(Math.max(0.5, 0.25 * size)));
    }

    private static boolean seen(BuiltChunkStorage storage, ChunkRenderingDataPreparer graph, double x, double y, double z) {
        ChunkBuilder.BuiltChunk chunk = ((BuiltChunkStorageInvoker) storage).middleearth$chunkAt(POS.set(x, y, z));
        return chunk == null || graph.getInfo(chunk) != null;
    }
}
