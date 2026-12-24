package net.sevenstars.middleearth.client.shadows;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.DynamicUniforms;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BuiltChunkStorage;
import net.minecraft.client.render.chunk.AbstractChunkRenderData;
import net.minecraft.client.render.chunk.Buffers;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.sevenstars.middleearth.block.special.beamlight.BeamLightBlock;
import net.sevenstars.middleearth.client.render.SectionDraws;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.client.settings.ShaderPacks;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.light.HeldLight;
import net.sevenstars.middleearth.light.HeldLights;
import org.joml.Matrix4f;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Shadows from torches, lanterns and carried lights. Each chosen light near the camera may get six depth faces in one
 * shared atlas: your own carried light's faces redraw once it has moved a set step, another player's after a block,
 * a placed light's only when blocks near it change, two lights at most per frame. me_shadow_contact.fsh reads them,
 * marches the depth buffer toward the strongest lights for the small shadows the faces miss, and darkens only the
 * block-light share of each pixel by the levels an occluded light would lose. Placed lights that are full glowing
 * cubes (glowstone and the like) and fluids cast none: they light from their whole surface.
 */
@Environment(EnvType.CLIENT)
public final class MeLightShadows {
    static final int MAX_LIGHTS = 12;
    static final int UBO_SIZE = 64 + 32 + MAX_LIGHTS * 48;
    private static final float NEAR = 0.5f;
    private static final int MIN_PLACED_LEVEL = 6, MIN_CARRIED_LEVEL = 4;
    private static final long FADE_NS = 250_000_000L;
    private static final long PLACED_WAIT_NS = 250_000_000L;
    private static final double OTHERS_RANGE = 48;
    private static final int MAX_PROXIES = 16;
    // one face's uniforms, spaced for any uniform offset alignment
    private static final int CASTER_STRIDE = 256, ENTITY_STRIDE = 2304;

    private static final RenderPipeline CASTER_SOLID = MeShadowMaps.caster("me_light_caster_solid", false, false);
    private static final RenderPipeline CASTER_CUTOUT = MeShadowMaps.caster("me_light_caster_cutout", true, false);
    private static final RenderPipeline CASTER_SOLID_COMPACT = MeShadowMaps.caster("me_light_caster_solid_compact", false, true);
    private static final RenderPipeline CASTER_CUTOUT_COMPACT = MeShadowMaps.caster("me_light_caster_cutout_compact", true, true);
    private static final RenderPipeline ENTITY = MeShadowMaps.entityPipeline("me_light_caster_entity");

    // per face: forward, right, up. me_shadow_contact.fsh keeps the same table
    private static final float[][] FACES = {
            {1, 0, 0, 0, 0, -1, 0, 1, 0},
            {-1, 0, 0, 0, 0, 1, 0, 1, 0},
            {0, 1, 0, 1, 0, 0, 0, 0, -1},
            {0, -1, 0, 1, 0, 0, 0, 0, 1},
            {0, 0, 1, 1, 0, 0, 0, 1, 0},
            {0, 0, -1, -1, 0, 0, 0, 1, 0}};

    private static final class Light {
        final boolean own, carried;
        double x, y, z;
        int level;
        float score;
        boolean seen, leaving, drawn, dirty, wantsMap, plain;
        long fadeStart = -1, leaveStart, dirtySince;
        int tile = -1;
        // where its faces were drawn from
        double mx, my, mz;
        float far;

        Light(boolean own, boolean carried) {
            this.own = own;
            this.carried = carried;
        }

        float strength(long now) {
            if (fadeStart < 0) return 0;
            float in = Math.min(1, (now - fadeStart) / (float) FADE_NS);
            return leaving ? Math.max(0, Math.min(in, 1 - (now - leaveStart) / (float) FADE_NS)) : in;
        }
    }

    private static final Light OWN = new Light(true, true);
    private static final Int2ObjectOpenHashMap<Light> others = new Int2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap<Light> placed = new Long2ObjectOpenHashMap<>();
    private static final List<Light> shown = new ArrayList<>();
    // per section the placed lights found in it: x, y, z, level each; an empty array for none
    private static final Long2ObjectOpenHashMap<float[]> emitters = new Long2ObjectOpenHashMap<>();
    // per section near a light its blocks hashed at the last rebuild: one for light alone (a carried glow passing, a
    // flicker) leaves them as they were and redraws nothing
    private static final Long2IntOpenHashMap shapes = new Long2IntOpenHashMap();
    private static final float[] NONE = new float[0];
    // sections to scan again: their old lights stay until then, so a rebuild never blinks them out
    private static final LongLinkedOpenHashSet stale = new LongLinkedOpenHashSet();
    private static final ConcurrentLinkedQueue<Long> changed = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger queued = new AtomicInteger();
    private static volatile boolean overflow;

    private static int configured = -1, faceSize, tiles, steps, taps, scanRadius;
    private static double heldStep;
    private static boolean proxies, othersMapped;
    private static int[] scanOrder = new int[0];
    private static int frame;
    private static ClientWorld lastWorld;
    private static float reach;

    private static GpuTexture atlas, atlasColour, ownFaces, ownColour;
    private static GpuTextureView atlasView, atlasColourView, ownFacesView, ownColourView;
    private static GpuBuffer casterUbo, entityUbo;
    private static boolean ownCopied;
    // the face uniforms, written in place each draw
    private static final ByteBuffer CASTER_BYTES = ByteBuffer.allocateDirect(CASTER_STRIDE * 6).order(ByteOrder.nativeOrder());
    private static final ByteBuffer ENTITY_BYTES = ByteBuffer.allocateDirect(ENTITY_STRIDE * 6).order(ByteOrder.nativeOrder());

    private MeLightShadows() {
    }

    /** 0 off, 1 low (screen-space only), 2 medium, 3 high, 4 ultra; 0 while a shader pack draws the world. */
    static int level() {
        if (!MeShadows.ENABLED || ShaderPacks.inUse() || ShaderPacks.sodium()) return 0;
        // with every kind of light switched off there is nothing to look for
        if (!MeOptions.LIGHT_SHADOWS_HELD.getValue() && !MeOptions.LIGHT_SHADOWS_PLACED.getValue() && !MeOptions.LIGHT_SHADOWS_OTHERS.getValue()) return 0;
        return MeOptions.lightShadows();
    }

    static boolean active() {
        return !shown.isEmpty();
    }

    /** A section's geometry changed (any thread). */
    static void sectionChanged(long sectionPos) {
        if (configured <= 0) return;
        if (queued.incrementAndGet() > 4096) {
            queued.decrementAndGet();
            overflow = true;
        } else changed.add(sectionPos);
    }

    /** Picks this frame's lights and redraws the faces that are due. */
    static void update(MinecraftClient client, ClientWorld world, int level, Vec3d cam, float tickProgress) {
        if (world != lastWorld) {
            close();
            lastWorld = world;
        }
        if (level != configured) configure(level);
        if (level <= 0) return;
        frame++;
        long now = System.nanoTime();
        drainChanges(world, now);
        scan(world, cam);
        gather(client, world, cam, tickProgress);
        select(cam, now);
        if (tiles > 0) drawFaces(client, world, now);
    }

    private static void configure(int level) {
        // a step between two levels with maps keeps the lights already found, so none blink out and back
        if (configured > 0 && level > 0) dropMaps();
        else close();
        configured = level;
        if (level <= 0) return;
        int[] face = {0, 0, 128, 256, 320}, count = {0, 0, 3, 6, 8}, march = {0, 6, 8, 10, 12}, tap = {0, 4, 4, 8, 12}, scanned = {0, 24, 32, 40, 48};
        double[] step = {0, 0, 1.0, 0.5, 0.25};
        faceSize = face[level];
        tiles = count[level];
        steps = march[level];
        taps = tap[level];
        scanRadius = scanned[level];
        heldStep = step[level];
        proxies = level >= 3;
        othersMapped = level >= 3;
        // the sections round the camera, nearest first, so a fresh area finds its nearest lights first
        int r = (scanRadius + 15) / 16;
        List<int[]> offsets = new ArrayList<>();
        for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) offsets.add(new int[]{dx, dy, dz});
        offsets.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1] + a[2] * a[2], b[0] * b[0] + b[1] * b[1] + b[2] * b[2]));
        scanOrder = new int[offsets.size() * 3];
        for (int i = 0; i < offsets.size(); i++) System.arraycopy(offsets.get(i), 0, scanOrder, i * 3, 3);
    }

    private static void drainChanges(ClientWorld world, long now) {
        if (overflow) {
            overflow = false;
            emitters.clear();
            shapes.clear();
            for (Light l : placed.values()) markDirty(l, now);
            markDirty(OWN, now);
            for (Light l : others.values()) markDirty(l, now);
        }
        for (Long pos; (pos = changed.poll()) != null; ) {
            queued.decrementAndGet();
            long key = pos;
            if (emitters.containsKey(key)) stale.add(key);
            double sx = ChunkSectionPos.unpackX(pos) * 16, sy = ChunkSectionPos.unpackY(pos) * 16, sz = ChunkSectionPos.unpackZ(pos) * 16;
            boolean any = near(OWN, sx, sy, sz);
            for (Light l : placed.values()) any |= near(l, sx, sy, sz);
            for (Light l : others.values()) any |= near(l, sx, sy, sz);
            if (!any) {
                shapes.remove(key);
                continue;
            }
            int shape = blocksHash(world, key);
            boolean known = shapes.containsKey(key);
            int before = shapes.put(key, shape);
            if (known && before == shape) continue;
            for (Light l : placed.values()) if (near(l, sx, sy, sz)) markDirty(l, now);
            if (near(OWN, sx, sy, sz)) markDirty(OWN, now);
            for (Light l : others.values()) if (near(l, sx, sy, sz)) markDirty(l, now);
        }
    }

    // the section's blocks hashed, the carried lights' invisible light blocks counted as air: a door, a crop or
    // snow changes it, a rebuild for light alone doesn't
    private static int blocksHash(ClientWorld world, long pos) {
        int sx = ChunkSectionPos.unpackX(pos), sy = ChunkSectionPos.unpackY(pos), sz = ChunkSectionPos.unpackZ(pos);
        Chunk chunk = world.getChunkManager().getChunk(sx, sz, ChunkStatus.FULL, false);
        if (chunk == null) return 0;
        ChunkSection[] sections = chunk.getSectionArray();
        int index = world.sectionCoordToIndex(sy);
        if (index < 0 || index >= sections.length || sections[index] == null || sections[index].isEmpty()) return 0;
        ChunkSection section = sections[index];
        int air = Block.getRawIdFromState(Blocks.AIR.getDefaultState());
        int h = 1;
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState state = section.getBlockState(x, y, z);
                    h = h * 31 + (state.getBlock() instanceof BeamLightBlock ? air : Block.getRawIdFromState(state));
                }
            }
        }
        return h;
    }

    private static boolean near(Light l, double sx, double sy, double sz) {
        if (!l.drawn) return false;
        double f = l.far;
        return l.mx + f > sx && l.mx - f < sx + 16 && l.my + f > sy && l.my - f < sy + 16 && l.mz + f > sz && l.mz - f < sz + 16;
    }

    private static void markDirty(Light l, long now) {
        if (!l.dirty) l.dirtySince = now;
        l.dirty = true;
    }

    // a few sections a frame, nearest first; ones whose chunk hasn't arrived are tried again later
    private static void scan(ClientWorld world, Vec3d cam) {
        int cx = MathHelper.floor(cam.x) >> 4, cy = MathHelper.floor(cam.y) >> 4, cz = MathHelper.floor(cam.z) >> 4;
        int bottom = world.getBottomSectionCoord(), top = bottom + world.countVerticalSections();
        int budget = 4;
        while (budget > 0 && !stale.isEmpty()) {
            long key = stale.removeFirstLong();
            if (!emitters.containsKey(key)) continue;
            float[] found = scanSection(world, ChunkSectionPos.unpackX(key), ChunkSectionPos.unpackY(key), ChunkSectionPos.unpackZ(key));
            if (found != null) emitters.put(key, found);
            budget--;
        }
        for (int i = 0; i < scanOrder.length && budget > 0; i += 3) {
            int sx = cx + scanOrder[i], sy = cy + scanOrder[i + 1], sz = cz + scanOrder[i + 2];
            if (sy < bottom || sy >= top) continue;
            long key = ChunkSectionPos.asLong(sx, sy, sz);
            if (emitters.containsKey(key)) continue;
            float[] found = scanSection(world, sx, sy, sz);
            if (found == null) continue;
            emitters.put(key, found);
            budget--;
        }
        if ((frame & 63) == 0) {
            int r = (scanRadius + 15) / 16 + 2;
            emitters.long2ObjectEntrySet().removeIf(e -> Math.abs(ChunkSectionPos.unpackX(e.getLongKey()) - cx) > r
                    || Math.abs(ChunkSectionPos.unpackY(e.getLongKey()) - cy) > r || Math.abs(ChunkSectionPos.unpackZ(e.getLongKey()) - cz) > r);
            shapes.long2IntEntrySet().removeIf(e -> Math.abs(ChunkSectionPos.unpackX(e.getLongKey()) - cx) > r
                    || Math.abs(ChunkSectionPos.unpackY(e.getLongKey()) - cy) > r || Math.abs(ChunkSectionPos.unpackZ(e.getLongKey()) - cz) > r);
        }
    }

    private static float[] scanSection(ClientWorld world, int sx, int sy, int sz) {
        Chunk chunk = world.getChunkManager().getChunk(sx, sz, ChunkStatus.FULL, false);
        if (chunk == null) return null;
        ChunkSection[] sections = chunk.getSectionArray();
        int index = world.sectionCoordToIndex(sy);
        if (index < 0 || index >= sections.length) return NONE;
        ChunkSection section = sections[index];
        if (section == null || section.isEmpty() || !section.getBlockStateContainer().hasAny(MeLightShadows::emits)) return NONE;
        FloatArrayList out = new FloatArrayList();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState state = section.getBlockState(x, y, z);
                    if (!emits(state)) continue;
                    pos.set(sx * 16 + x, sy * 16 + y, sz * 16 + z);
                    // where the flame or glow sits in the block: the middle of its shape, high up. A glowing full
                    // cube lights from its whole surface and casts none, but still counts toward the light round it
                    boolean plain = state.isOpaqueFullCube();
                    double ox = 0.5, oy = plain ? 0.5 : 0.6, oz = 0.5;
                    VoxelShape shape = plain ? null : state.getOutlineShape(world, pos);
                    if (shape != null && !shape.isEmpty()) {
                        Box b = shape.getBoundingBox();
                        ox = (b.minX + b.maxX) * 0.5;
                        oy = b.minY + (b.maxY - b.minY) * 0.7;
                        oz = (b.minZ + b.maxZ) * 0.5;
                    }
                    out.add((float) (pos.getX() + ox));
                    out.add((float) (pos.getY() + oy));
                    out.add((float) (pos.getZ() + oz));
                    out.add(plain ? -state.getLuminance() : state.getLuminance());
                }
            }
        }
        return out.isEmpty() ? NONE : out.toFloatArray();
    }

    // lava and other fluids are left out: a lake would be hundreds of sources
    private static boolean emits(BlockState state) {
        return state.getLuminance() >= MIN_PLACED_LEVEL && !(state.getBlock() instanceof BeamLightBlock) && !(state.getBlock() instanceof FluidBlock);
    }

    private static void gather(MinecraftClient client, ClientWorld world, Vec3d cam, float tickProgress) {
        OWN.seen = false;
        for (Light l : others.values()) l.seen = false;
        for (Light l : placed.values()) l.seen = false;
        PlayerEntity me = client.player;
        if (me != null && MeOptions.LIGHT_SHADOWS_HELD.getValue()) carried(client, world, me, OWN, cam, tickProgress);
        if (MeOptions.LIGHT_SHADOWS_OTHERS.getValue()) {
            for (AbstractClientPlayerEntity p : world.getPlayers()) {
                if (p == me || p.squaredDistanceTo(cam) > OTHERS_RANGE * OTHERS_RANGE) continue;
                Light l = others.get(p.getId());
                boolean fresh = l == null;
                if (fresh) l = new Light(false, true);
                if (carried(client, world, p, l, cam, tickProgress) && fresh) others.put(p.getId(), l);
            }
        }
        if (MeOptions.LIGHT_SHADOWS_PLACED.getValue()) {
            double r2 = (double) scanRadius * scanRadius;
            for (float[] found : emitters.values()) {
                for (int i = 0; i < found.length; i += 4) {
                    double dx = found[i] - cam.x, dy = found[i + 1] - cam.y, dz = found[i + 2] - cam.z;
                    if (dx * dx + dy * dy + dz * dz > r2) continue;
                    long key = BlockPos.asLong(MathHelper.floor(found[i]), MathHelper.floor(found[i + 1]), MathHelper.floor(found[i + 2]));
                    Light l = placed.get(key);
                    if (l == null) placed.put(key, l = new Light(false, false));
                    l.x = found[i];
                    l.y = found[i + 1];
                    l.z = found[i + 2];
                    l.level = Math.abs((int) found[i + 3]);
                    l.plain = found[i + 3] < 0;
                    l.seen = true;
                }
            }
        }
    }

    // where a holder's light shines from; false when they carry none that lights the world
    private static boolean carried(MinecraftClient client, ClientWorld world, PlayerEntity p, Light l, Vec3d cam, float tickProgress) {
        HeldLight light = HeldLights.held(p);
        if (light == null) return false;
        // a carried glow lights the world only where the server allows it; a remote server's choice isn't known here
        var server = client.getServer();
        boolean ambient = server != null ? HeldLights.ambientLight(server) : ClientConfigME.ENABLE_HELD_AMBIENT_LIGHT;
        int level = light instanceof HeldLight.Glow glow ? (ambient ? glow.level() : 0) : ((HeldLight.Beam) light).glowLevel();
        if (level < MIN_CARRIED_LEVEL) return false;
        boolean offHand = HeldLights.active(world, p.getOffHandStack()) != null;
        boolean worn = !offHand && light == HeldLights.worn(p);
        boolean firstPerson = l.own && client.getCameraEntity() == p && client.options.getPerspective().isFirstPerson();
        // a light at the eye throws every shadow straight away from it, out of sight: it only counts toward the light
        l.plain = worn && firstPerson;
        Vec3d eye = firstPerson ? cam : p.getCameraPosVec(tickProgress);
        double yaw = p.getLerpedYaw(tickProgress) * MathHelper.RADIANS_PER_DEGREE;
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        if (worn) {
            l.x = eye.x;
            l.y = eye.y + 0.3;
            l.z = eye.z;
        } else {
            Arm arm = offHand ? p.getMainArm().getOpposite() : p.getMainArm();
            double side = arm == Arm.RIGHT ? 1 : -1;
            boolean gaze = light.hold() == HeldLight.Hold.GAZE;
            double out = gaze ? 0.5 : 0.35, across = (gaze ? 0.25 : 0.4) * side, down = gaze ? 0.3 : 0.4;
            l.x = eye.x + fx * out + rx * across;
            l.y = eye.y - down;
            l.z = eye.z + fz * out + rz * across;
        }
        l.level = level;
        l.seen = true;
        return true;
    }

    private static void select(Vec3d cam, long now) {
        List<Light> all = new ArrayList<>();
        all.add(OWN);
        all.addAll(others.values());
        all.addAll(placed.values());
        List<Light> live = new ArrayList<>();
        for (Light l : all) {
            if (!l.seen) continue;
            double dx = l.x - cam.x, dy = l.y - cam.y, dz = l.z - cam.z;
            // a light whose faces are drawn holds its place until clearly outranked, so close rivals don't trade off
            l.score = l.own ? 1000 : l.level - 0.3f * (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + (l.drawn && l.tile >= 0 ? 2 : 0) - (l.plain ? 4 : 0);
            live.add(l);
        }
        live.sort((a, b) -> Float.compare(b.score, a.score));
        int mappedCount = 0;
        shown.clear();
        for (int i = 0; i < live.size(); i++) {
            Light l = live.get(i);
            if (i >= MAX_LIGHTS) {
                leave(l, now);
                continue;
            }
            if (l.leaving) {
                float s = l.strength(now);
                l.leaving = false;
                l.fadeStart = now - (long) (s * FADE_NS);
            }
            boolean mapped = tiles > 0 && mappedCount < tiles && !l.plain && (!l.carried || l.own || othersMapped);
            l.wantsMap = mapped;
            if (mapped) mappedCount++;
            else freeTile(l);
            // a light waiting for its faces stays out until they're drawn, so it never pops from rough to sharp
            if (!mapped && l.fadeStart < 0) l.fadeStart = now;
            shown.add(l);
        }
        for (Light l : all) if (!l.seen) leave(l, now);
        // ones fading out keep their place until they're gone
        for (Light l : all) {
            if (!l.leaving) continue;
            if (l.strength(now) <= 0) {
                freeTile(l);
                l.leaving = false;
                l.fadeStart = -1;
                l.drawn = false;
                continue;
            }
            if (shown.size() < MAX_LIGHTS) shown.add(l);
        }
        placed.long2ObjectEntrySet().removeIf(e -> !e.getValue().seen && !e.getValue().leaving);
        others.int2ObjectEntrySet().removeIf(e -> !e.getValue().seen && !e.getValue().leaving);
        // tiles for the mapped lights that have none yet
        for (Light l : shown) {
            if (!l.wantsMap || l.tile >= 0 || l.leaving) continue;
            int free = freeTileIndex();
            if (free >= 0) l.tile = free;
            // no tile free yet (others still fading out): shown with the screen-space shadows alone meanwhile
            else if (l.fadeStart < 0) l.fadeStart = now;
        }
        reach = 0;
        for (Light l : shown) {
            double dx = l.x - cam.x, dy = l.y - cam.y, dz = l.z - cam.z;
            reach = Math.max(reach, (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + l.level + 1);
        }
    }

    private static void leave(Light l, long now) {
        if (l.leaving || l.fadeStart < 0) {
            if (!l.leaving) freeTile(l);
            return;
        }
        l.leaving = true;
        l.leaveStart = now;
    }

    private static void freeTile(Light l) {
        if (l.tile < 0) return;
        l.tile = -1;
        l.drawn = false;
        if (l.own) ownCopied = false;
    }

    private static int freeTileIndex() {
        boolean[] used = new boolean[tiles];
        for (Light l : shown) if (l.tile >= 0) used[l.tile] = true;
        for (Light l : placed.values()) if (l.tile >= 0) used[l.tile] = true;
        for (Light l : others.values()) if (l.tile >= 0) used[l.tile] = true;
        if (OWN.tile >= 0) used[OWN.tile] = true;
        for (int i = 0; i < tiles; i++) if (!used[i]) return i;
        return -1;
    }

    // ---- faces ----

    private static void drawFaces(MinecraftClient client, ClientWorld world, long now) {
        BuiltChunkStorage storage = MeShadowMaps.storage(client);
        if (storage == null || storage.chunks == null) return;
        ensureTextures();
        // your own light first, then the most wanted of the rest: never drawn, then changed blocks, then a holder who walked
        if (OWN.tile >= 0 && !OWN.leaving && (!OWN.drawn || OWN.dirty && now - OWN.dirtySince >= PLACED_WAIT_NS || moved(OWN) > heldStep)) {
            drawLight(client, storage, OWN, now);
        }
        Light best = null;
        int bestRank = 0;
        for (Light l : shown) {
            if (l.own || l.tile < 0 || l.leaving) continue;
            int rank = !l.drawn ? 3 : l.dirty && now - l.dirtySince >= PLACED_WAIT_NS ? 2 : l.carried && moved(l) > 1.0 ? 1 : 0;
            if (rank > bestRank || rank == bestRank && rank > 0 && l.score > best.score) {
                best = l;
                bestRank = rank;
            }
        }
        if (best != null) drawLight(client, storage, best, now);
        if (proxies && OWN.drawn && OWN.tile >= 0) ownProxies(world);
    }

    private static double moved(Light l) {
        double dx = l.x - l.mx, dy = l.y - l.my, dz = l.z - l.mz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static int atlasWidth() {
        return faceSize * 6;
    }

    private static int atlasHeight() {
        return faceSize * 2 * ((tiles + 1) / 2);
    }

    private static int tileX(int tile) {
        return (tile % 2) * 3 * faceSize;
    }

    private static int tileY(int tile) {
        return (tile / 2) * 2 * faceSize;
    }

    private static void drawLight(MinecraftClient client, BuiltChunkStorage storage, Light l, long now) {
        // your own light goes to its own image first when creatures are added to it each frame
        boolean viaOwn = l.own && proxies;
        GpuTexture depth = viaOwn ? ownFaces : atlas, colour = viaOwn ? ownColour : atlasColour;
        GpuTextureView depthView = viaOwn ? ownFacesView : atlasView, colourView = viaOwn ? ownColourView : atlasColourView;
        int ox = viaOwn ? 0 : tileX(l.tile), oy = viaOwn ? 0 : tileY(l.tile);
        int w = viaOwn ? faceSize * 3 : atlasWidth(), h = viaOwn ? faceSize * 2 : atlasHeight();
        l.mx = l.x;
        l.my = l.y;
        l.mz = l.z;
        l.far = l.level + 1;
        int ax = MathHelper.floor(l.mx), ay = MathHelper.floor(l.my), az = MathHelper.floor(l.mz);
        float lx = (float) (l.mx - ax), ly = (float) (l.my - ay), lz = (float) (l.mz - az);

        // the built sections inside the light's reach
        List<ChunkBuilder.BuiltChunk> found = sectionsAround(storage, l.mx, l.my, l.mz, l.far);
        List<DynamicUniforms.ChunkSectionsValue> sections = new ArrayList<>();
        List<int[]> draws = new ArrayList<>();   // section slot, pipeline list
        List<Buffers> buffers = new ArrayList<>();
        List<float[]> boxes = new ArrayList<>();
        GpuTextureView atlasTex = client.getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).getGlTextureView();
        Matrix4f identity = new Matrix4f();
        int quadIndexCount = 0;
        for (ChunkBuilder.BuiltChunk chunk : found) {
            AbstractChunkRenderData data = chunk.getCurrentRenderData();
            if (data == null || !data.hasData()) continue;
            BlockPos origin = chunk.getOrigin();
            float[] box = {(float) (origin.getX() - l.mx), (float) (origin.getY() - l.my), (float) (origin.getZ() - l.mz)};
            for (BlockRenderLayer layer : new BlockRenderLayer[]{BlockRenderLayer.SOLID, BlockRenderLayer.CUTOUT}) {
                Buffers b = data.getBuffersForLayer(layer);
                if (b == null || b.getIndexCount() == 0) continue;
                BlockPos o = SectionDraws.drawOrigin(chunk, layer);
                sections.add(new DynamicUniforms.ChunkSectionsValue(identity, o.getX(), o.getY(), o.getZ(), 1f, atlasTex.getWidth(0), atlasTex.getHeight(0)));
                if (b.getIndexBuffer() == null) quadIndexCount = Math.max(quadIndexCount, b.getIndexCount());
                draws.add(new int[]{sections.size() - 1, (layer == BlockRenderLayer.SOLID ? 0 : 1) + (SectionDraws.isCompact(b) ? 2 : 0)});
                buffers.add(b);
                boxes.add(box);
            }
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.clearColorAndDepthTextures(colour, 0, depth, 1.0, ox, oy, faceSize * 3, faceSize * 2);
        if (viaOwn) ownCopied = false;
        boolean first = !l.drawn;
        l.drawn = true;
        l.dirty = false;
        if (first && l.fadeStart < 0) l.fadeStart = now;
        if (sections.isEmpty()) return;
        GpuBufferSlice[] slices = RenderSystem.getDynamicUniforms().writeChunkSections(sections.toArray(new DynamicUniforms.ChunkSectionsValue[0]));
        ByteBuffer ubo = CASTER_BYTES.clear();
        for (int f = 0; f < 6; f++) {
            Std140Builder.intoBuffer(ubo.slice(f * CASTER_STRIDE, 80).order(ByteOrder.nativeOrder()))
                    .putMat4f(faceMatrix(f, ox, oy, w, h, lx, ly, lz, l.far)).putIVec4(ax, ay, az, 0);
        }
        ubo.position(0);
        encoder.writeToBuffer(casterUbo.slice(), ubo);

        RenderSystem.ShapeIndexBuffer quads = RenderSystem.getSequentialBuffer(VertexFormat.DrawMode.QUADS);
        GpuBuffer quadIndices = quads.getIndexBuffer(Math.max(quadIndexCount, 6));
        RenderPipeline[] pipelines = {CASTER_SOLID, CASTER_CUTOUT, CASTER_SOLID_COMPACT, CASTER_CUTOUT_COMPACT};
        for (int f = 0; f < 6; f++) {
            List<List<RenderPass.RenderObject<GpuBufferSlice[]>>> lists = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            for (int i = 0; i < draws.size(); i++) {
                if (!inFace(f, boxes.get(i), l.far)) continue;
                int[] d = draws.get(i);
                Buffers b = buffers.get(i);
                int slot = d[0];
                lists.get(d[1]).add(new RenderPass.RenderObject<>(0, b.getVertexBuffer(), b.getIndexBuffer(),
                        b.getIndexBuffer() == null ? null : b.getIndexType(), 0, b.getIndexCount(),
                        (s, uploader) -> uploader.upload("ChunkSection", s[slot])));
            }
            if (lists.stream().allMatch(Collection::isEmpty)) continue;
            try (RenderPass pass = encoder.createRenderPass(() -> "ME light shadow face", colourView, OptionalInt.empty(), depthView, OptionalDouble.empty())) {
                pass.enableScissor(ox + (f % 3) * faceSize, oy + (f / 3) * faceSize, faceSize, faceSize);
                for (int k = 0; k < 4; k++) {
                    if (lists.get(k).isEmpty()) continue;
                    pass.setPipeline(pipelines[k]);
                    pass.setUniform("MeShadowCaster", casterUbo.slice(f * CASTER_STRIDE, 80));
                    if ((k & 1) == 1) pass.bindTexture("Sampler0", atlasTex, RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
                    pass.drawMultipleIndexed(lists.get(k), quadIndices, quads.getIndexType(), List.of("ChunkSection"), slices);
                }
            }
        }
    }

    private static List<ChunkBuilder.BuiltChunk> sectionsAround(BuiltChunkStorage storage, double x, double y, double z, float far) {
        List<ChunkBuilder.BuiltChunk> out = new ArrayList<>();
        var heights = storage.getWorld();
        int vd = storage.getViewDistance(), sx = vd * 2 + 1, sy = heights.countVerticalSections(), bottom = heights.getBottomSectionCoord();
        var centre = storage.getSectionPos();
        ChunkBuilder.BuiltChunk[] all = storage.chunks;
        if (centre == null || all.length != sx * sy * sx) return out;
        int x0 = Math.max(centre.getSectionX() - vd, MathHelper.floor(x - far) >> 4), x1 = Math.min(centre.getSectionX() + vd, MathHelper.floor(x + far) >> 4);
        int y0 = Math.max(bottom, MathHelper.floor(y - far) >> 4), y1 = Math.min(bottom + sy - 1, MathHelper.floor(y + far) >> 4);
        int z0 = Math.max(centre.getSectionZ() - vd, MathHelper.floor(z - far) >> 4), z1 = Math.min(centre.getSectionZ() + vd, MathHelper.floor(z + far) >> 4);
        for (int cz = z0; cz <= z1; cz++) {
            for (int cy = y0; cy <= y1; cy++) {
                for (int cx = x0; cx <= x1; cx++) {
                    ChunkBuilder.BuiltChunk chunk = all[(Math.floorMod(cz, sx) * sy + (cy - bottom)) * sx + Math.floorMod(cx, sx)];
                    if (chunk == null) continue;
                    BlockPos o = chunk.getOrigin();
                    if (o.getX() >> 4 == cx && o.getY() >> 4 == cy && o.getZ() >> 4 == cz) out.add(chunk);
                }
            }
        }
        return out;
    }

    // whether a section (its low corner relative to the light) can reach into a face's 90-degree view
    private static boolean inFace(int f, float[] lo, float far) {
        float[] b = FACES[f];
        int axis = b[0] != 0 ? 0 : b[1] != 0 ? 1 : 2;
        float sign = b[axis];
        float a0 = lo[axis] * sign, a1 = (lo[axis] + 16) * sign;
        float ahead = Math.max(a0, a1);
        if (ahead <= NEAR || Math.min(a0, a1) >= far) return false;
        for (int k = 0; k < 3; k++) {
            if (k == axis) continue;
            if (lo[k] > ahead || lo[k] + 16 < -ahead) return false;
        }
        return true;
    }

    /** Clip matrix for one face, squeezed into its square of the target image; positions come relative to the anchor block. */
    private static Matrix4f faceMatrix(int f, int ox, int oy, int w, int h, float lx, float ly, float lz, float far) {
        float[] b = FACES[f];
        int px = ox + (f % 3) * faceSize, py = oy + (f / 3) * faceSize;
        float sx = faceSize / (float) w, sy = faceSize / (float) h;
        Matrix4f tile = new Matrix4f().m00(sx).m11(sy).m30((px + faceSize * 0.5f) / w * 2 - 1).m31((py + faceSize * 0.5f) / h * 2 - 1);
        Matrix4f proj = new Matrix4f().setPerspective((float) (Math.PI / 2), 1, NEAR, far);
        // rows: right, up, back
        Matrix4f view = new Matrix4f(b[3], b[6], -b[0], 0, b[4], b[7], -b[1], 0, b[5], b[8], -b[2], 0, 0, 0, 0, 1);
        return tile.mul(proj).mul(view).translate(-lx, -ly, -lz);
    }

    // your own light's faces into the atlas, with the creatures near it as rounded proxies
    private static void ownProxies(ClientWorld world) {
        double[] ents = new double[MAX_PROXIES * 5];
        int n = 0;
        PlayerEntity me = MinecraftClient.getInstance().player;
        float tick = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
        double far = OWN.far;
        for (Entity e : world.getOtherEntities(me, new Box(OWN.mx - far, OWN.my - far, OWN.mz - far, OWN.mx + far, OWN.my + far, OWN.mz + far))) {
            if (n >= MAX_PROXIES) break;
            if (e == me || e.isInvisible() || e.isSpectator()) continue;
            float ew = e.getWidth(), eh = e.getHeight();
            if (ew * eh < 0.12f) continue;
            Vec3d p = e.getLerpedPos(tick);
            double dx = p.x - OWN.mx, dy = p.y + eh * 0.5 - OWN.my, dz = p.z - OWN.mz;
            if (dx * dx + dy * dy + dz * dz > far * far) continue;
            int o = n * 5;
            ents[o] = p.x;
            ents[o + 1] = p.y + eh * 0.5;
            ents[o + 2] = p.z;
            ents[o + 3] = ew;
            ents[o + 4] = eh;
            n++;
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        int ox = tileX(OWN.tile), oy = tileY(OWN.tile);
        if (n == 0) {
            if (!ownCopied) encoder.copyTextureToTexture(ownFaces, atlas, 0, ox, oy, 0, 0, faceSize * 3, faceSize * 2);
            ownCopied = true;
            return;
        }
        encoder.copyTextureToTexture(ownFaces, atlas, 0, ox, oy, 0, 0, faceSize * 3, faceSize * 2);
        // the next frame copies again whether or not anything moves
        ownCopied = false;
        int ax = MathHelper.floor(OWN.mx), ay = MathHelper.floor(OWN.my), az = MathHelper.floor(OWN.mz);
        float lx = (float) (OWN.mx - ax), ly = (float) (OWN.my - ay), lz = (float) (OWN.mz - az);
        ByteBuffer ubo = ENTITY_BYTES.clear();
        for (int f = 0; f < 6; f++) {
            int base = f * ENTITY_STRIDE;
            Std140Builder.intoBuffer(ubo.slice(base, 64).order(ByteOrder.nativeOrder())).putMat4f(faceMatrix(f, ox, oy, atlasWidth(), atlasHeight(), lx, ly, lz, OWN.far));
            for (int i = 0; i < n; i++) {
                int o = base + 64 + i * 32, s = i * 5;
                float ew = (float) ents[s + 3], eh = (float) ents[s + 4];
                ubo.putFloat(o, (float) (ents[s] - ax));
                ubo.putFloat(o + 4, (float) (ents[s + 1] - ay));
                ubo.putFloat(o + 8, (float) (ents[s + 2] - az));
                ubo.putFloat(o + 12, 0);
                ubo.putFloat(o + 16, ew * 0.45f);
                ubo.putFloat(o + 20, eh * 0.5f);
                ubo.putFloat(o + 24, ew * 0.45f);
                ubo.putFloat(o + 28, 0);
            }
        }
        ubo.position(0);
        encoder.writeToBuffer(entityUbo.slice(), ubo);
        MeShadowMaps.ensureSphere();
        try (RenderPass pass = encoder.createRenderPass(() -> "ME light shadow creatures", atlasColourView, OptionalInt.empty(), atlasView, OptionalDouble.empty())) {
            pass.setPipeline(ENTITY);
            pass.setVertexBuffer(0, MeShadowMaps.sphereVertices);
            pass.setIndexBuffer(MeShadowMaps.sphereIndices, VertexFormat.IndexType.SHORT);
            for (int f = 0; f < 6; f++) {
                pass.enableScissor(ox + (f % 3) * faceSize, oy + (f / 3) * faceSize, faceSize, faceSize);
                pass.setUniform("MeShadowEntities", entityUbo.slice(f * ENTITY_STRIDE, 64 + 128 * 16));
                pass.drawIndexed(0, 0, MeShadowMaps.sphereIndexCount, n);
            }
        }
    }

    private static void ensureTextures() {
        if (atlas != null) return;
        var device = RenderSystem.getDevice();
        int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
        int w = atlasWidth(), h = atlasHeight();
        atlas = device.createTexture(() -> "ME light shadow atlas", usage, TextureFormat.DEPTH32, w, h, 1, 1);
        atlasView = device.createTextureView(atlas);
        // render passes need a colour attachment; these passes never write it
        atlasColour = device.createTexture(() -> "ME light shadow atlas colour", GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.RED8, w, h, 1, 1);
        atlasColourView = device.createTextureView(atlasColour);
        if (proxies) {
            ownFaces = device.createTexture(() -> "ME light shadow own", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_SRC, TextureFormat.DEPTH32, faceSize * 3, faceSize * 2, 1, 1);
            ownFacesView = device.createTextureView(ownFaces);
            ownColour = device.createTexture(() -> "ME light shadow own colour", GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.RED8, faceSize * 3, faceSize * 2, 1, 1);
            ownColourView = device.createTextureView(ownColour);
        }
        casterUbo = device.createBuffer(() -> "ME light shadow caster UBO", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, CASTER_STRIDE * 6);
        entityUbo = device.createBuffer(() -> "ME light shadow creatures UBO", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, ENTITY_STRIDE * 6);
    }

    // ---- receiver ----

    /** Writes the MeLightShadows block for me_shadow_contact.fsh. */
    static void writeUniforms(ByteBuffer target, Matrix4f view, Vec3d cam) {
        long now = System.nanoTime();
        Std140Builder b = Std140Builder.intoBuffer(target);
        b.putMat4f(new Matrix4f(view).invert());
        int n = Math.min(shown.size(), MAX_LIGHTS);
        b.putVec4(n, faceSize, Math.max(atlasWidth(), 1), Math.max(atlasHeight(), 1));
        b.putVec4(steps, taps, reach, n > 0 ? 1 : 0);
        for (int i = 0; i < MAX_LIGHTS; i++) {
            Light l = i < n ? shown.get(i) : null;
            if (l == null) b.putVec4(0, 0, 0, 0);
            else b.putVec4((float) (l.x - cam.x), (float) (l.y - cam.y), (float) (l.z - cam.z), l.level);
        }
        for (int i = 0; i < MAX_LIGHTS; i++) {
            Light l = i < n ? shown.get(i) : null;
            if (l == null || !l.drawn || l.tile < 0) b.putVec4(0, 0, 0, l != null && l.plain ? -2 : -1);
            else b.putVec4((float) (l.mx - cam.x), (float) (l.my - cam.y), (float) (l.mz - cam.z), l.tile);
        }
        for (int i = 0; i < MAX_LIGHTS; i++) {
            Light l = i < n ? shown.get(i) : null;
            b.putVec4(l == null ? 0 : l.strength(now), l == null ? 1 : l.far, NEAR, 0);
        }
    }

    static void bind(RenderPass pass, GpuTextureView fallback) {
        pass.bindTexture("LightAtlas", atlasView != null ? atlasView : fallback, RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
    }

    static void forgetWorld() {
        lastWorld = null;
    }

    // the textures go; the lights found stay, and fall back to the screen-space test until their faces are redrawn
    private static void dropMaps() {
        for (GpuTextureView v : new GpuTextureView[]{atlasView, atlasColourView, ownFacesView, ownColourView}) if (v != null) v.close();
        for (GpuTexture t : new GpuTexture[]{atlas, atlasColour, ownFaces, ownColour}) if (t != null) t.close();
        if (casterUbo != null) casterUbo.close();
        if (entityUbo != null) entityUbo.close();
        atlas = atlasColour = ownFaces = ownColour = null;
        atlasView = atlasColourView = ownFacesView = ownColourView = null;
        casterUbo = entityUbo = null;
        for (Light l : placed.values()) unmap(l);
        for (Light l : others.values()) unmap(l);
        unmap(OWN);
        ownCopied = false;
    }

    private static void unmap(Light l) {
        l.tile = -1;
        l.drawn = l.dirty = l.wantsMap = false;
    }

    static void close() {
        dropMaps();
        configured = -1;
        others.clear();
        placed.clear();
        shown.clear();
        emitters.clear();
        stale.clear();
        shapes.clear();
        changed.clear();
        queued.set(0);
        overflow = false;
        OWN.tile = -1;
        OWN.drawn = OWN.leaving = OWN.dirty = false;
        OWN.fadeStart = -1;
        ownCopied = false;
        reach = 0;
    }
}
