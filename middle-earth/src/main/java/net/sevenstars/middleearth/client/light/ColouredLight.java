package net.sevenstars.middleearth.client.light;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkProvider;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettedContainer;
import net.minecraft.world.chunk.light.LightSourceView;
import net.minecraft.world.chunk.light.LightingProvider;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.function.Predicate;

/**
 * The client light thread's colour work, run after each vanilla light update while the light path is on.
 * <p>
 * Colour follows vanilla's light rather than spreading on its own: a lit block takes the average colour of its
 * neighbours one level brighter (the blocks its light came from) and of its own glow if it is a source. Brightness is
 * never touched, so the brightest colour channel always equals vanilla's block light. Where two colours meet they
 * blend. Colours are kept per section only where a coloured source is near; everywhere else light is vanilla white.
 */
final class ColouredLight {
    private static final int R = 48;
    private static final int VOLUME = R * R * R;
    private static final Predicate<BlockState> COLOURED_SOURCE = state -> state.getLuminance() > 0 && LightColours.of(state) != 0;

    private final LightingProvider lighting;
    private final ChunkProvider chunks;
    // per section: 4096 colours, (y * 16 + z) * 16 + x
    private final Long2ObjectOpenHashMap<int[]> hues = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet columns = new LongOpenHashSet();

    final LongOpenHashSet blockChanged = new LongOpenHashSet();
    final LongOpenHashSet skyChanged = new LongOpenHashSet();
    final LongOpenHashSet hueDirty = new LongOpenHashSet();

    // region work arrays, 48 blocks on a side around one section
    private final byte[] level = new byte[VOLUME];
    private final int[] hue = new int[VOLUME];
    private final int[] glow = new int[VOLUME];
    private final byte[] glowLevel = new byte[VOLUME];
    private final int[] order = new int[VOLUME];
    private final int[] bucketStart = new int[17];
    private final short[] texels = new short[LightBricks.TEXELS];

    private final Long2ObjectOpenHashMap<SectionLight> sections = new Long2ObjectOpenHashMap<>();
    // the camera column at the last update
    private int camX = Integer.MIN_VALUE, camZ;
    // work left over from earlier runs, and its order by distance
    private static final long BUDGET_NANOS = LightBrickAtlas.COLOUR_BUDGET_NANOS;
    private final LongOpenHashSet pendingRecolour = new LongOpenHashSet();
    private final LongOpenHashSet pendingPublish = new LongOpenHashSet();
    private final LongArrayList[] rings = new LongArrayList[LightBrickAtlas.RADIUS + 2];

    {
        for (int i = 0; i < rings.length; i++) rings[i] = new LongArrayList();
    }

    ColouredLight(LightingProvider lighting, ChunkProvider chunks) {
        this.lighting = lighting;
        this.chunks = chunks;
    }

    void columnEnabled(ChunkPos pos, boolean enabled) {
        if (enabled) {
            columns.add(pos.toLong());
            return;
        }
        columns.remove(pos.toLong());
        for (int sy = lighting.getBottomY() >> 4, top = (lighting.getTopY() - 1) >> 4; sy <= top; sy++) hues.remove(ChunkSectionPos.asLong(pos.x, sy, pos.z));
        // far columns hold nothing in the atlas; one chunk of slack for a camera that moved since
        if (MeLightPath.active() && AsyncClientLighting.isCurrent(lighting) && LightBrickAtlas.near(ChunkSectionPos.asLong(pos.x, 0, pos.z), camX, camZ, 1))
            LightBricks.publish(new LightBricks.DropColumn(pos.x, pos.z));
    }

    void blockChanged(int x, int y, int z) {
        hueDirty.add(ChunkSectionPos.asLong(x >> 4, y >> 4, z >> 4));
    }

    void update(long camera) {
        try {
            if (!MeLightPath.active() || !AsyncClientLighting.isCurrent(lighting)) {
                pendingRecolour.clear();
                pendingPublish.clear();
                return;
            }
            int cx = ChunkPos.getPackedX(camera), cz = ChunkPos.getPackedZ(camera);
            if (LightBricks.takeRebuildAll()) markEverything();
            else if (camX != Integer.MIN_VALUE && (cx != camX || cz != camZ)) markEntering(cx, cz);
            boolean moved = cx != camX || cz != camZ;
            camX = cx;
            camZ = cz;
            if (moved) dropFarHues();
            pendingRecolour.addAll(blockChanged);
            pendingRecolour.addAll(hueDirty);
            pendingPublish.addAll(blockChanged);
            pendingPublish.addAll(skyChanged);
            // colour shares this thread with vanilla light, so each run gets a slice; nearest sections go first and
            // the rest wait for the next run
            long deadline = System.nanoTime() + BUDGET_NANOS;
            sortByDistance(pendingRecolour, 1);
            for (LongArrayList ring : rings) {
                for (int i = 0; i < ring.size(); i++) {
                    if (System.nanoTime() > deadline) return;
                    long section = ring.getLong(i);
                    pendingRecolour.remove(section);
                    if (recolour(section)) addAround(pendingPublish, section);
                }
            }
            sortByDistance(pendingPublish, 0);
            for (LongArrayList ring : rings) {
                for (int i = 0; i < ring.size(); i++) {
                    if (System.nanoTime() > deadline) return;
                    long section = ring.getLong(i);
                    pendingPublish.remove(section);
                    publishBrick(section);
                }
            }
        } finally {
            blockChanged.clear();
            skyChanged.clear();
            hueDirty.clear();
            sections.clear();
        }
    }

    // drops sections out of range, then files the rest into rings by distance from the camera column
    private void sortByDistance(LongOpenHashSet set, int margin) {
        for (LongArrayList ring : rings) ring.clear();
        for (LongIterator it = set.iterator(); it.hasNext(); ) {
            long section = it.nextLong();
            if (!LightBrickAtlas.near(section, camX, camZ, margin)) {
                it.remove();
                continue;
            }
            int d = Math.max(Math.abs(ChunkSectionPos.unpackX(section) - camX), Math.abs(ChunkSectionPos.unpackZ(section) - camZ));
            rings[d].add(section);
        }
    }

    // colours past the recolour reach go stale and are only read by bricks within it: markEntering rebuilds them when
    // the camera comes back, so keeping them would only let the map fill the whole render distance
    private void dropFarHues() {
        if (hues.isEmpty()) return;
        for (var it = hues.long2ObjectEntrySet().fastIterator(); it.hasNext(); ) {
            if (!LightBrickAtlas.near(it.next().getLongKey(), camX, camZ, 1)) it.remove();
        }
    }

    private void markEverything() {
        int bottom = lighting.getBottomY() >> 4, top = (lighting.getTopY() - 1) >> 4;
        for (LongIterator it = columns.iterator(); it.hasNext(); ) {
            long column = it.nextLong();
            int cx = ChunkPos.getPackedX(column), cz = ChunkPos.getPackedZ(column);
            for (int sy = bottom; sy <= top; sy++) {
                long section = ChunkSectionPos.asLong(cx, sy, cz);
                blockChanged.add(section);
                skyChanged.add(section);
            }
        }
    }

    // columns that came within the brick radius since the last update need their colours and bricks built
    private void markEntering(int cx, int cz) {
        int r = LightBrickAtlas.RADIUS + 1;
        int bottom = lighting.getBottomY() >> 4, top = (lighting.getTopY() - 1) >> 4;
        for (int x = cx - r; x <= cx + r; x++)
            for (int z = cz - r; z <= cz + r; z++) {
                if (Math.abs(x - camX) <= r && Math.abs(z - camZ) <= r) continue;
                if (!columns.contains(ChunkPos.toLong(x, z))) continue;
                for (int sy = bottom; sy <= top; sy++) {
                    long section = ChunkSectionPos.asLong(x, sy, z);
                    blockChanged.add(section);
                    skyChanged.add(section);
                }
            }
    }

    private boolean near(long section) {
        return LightBrickAtlas.near(section, camX, camZ, 0);
    }

    private static void addAround(LongOpenHashSet set, long section) {
        int x = ChunkSectionPos.unpackX(section), y = ChunkSectionPos.unpackY(section), z = ChunkSectionPos.unpackZ(section);
        for (int dy = -1; dy <= 1; dy++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++) set.add(ChunkSectionPos.asLong(x + dx, y + dy, z + dz));
    }

    // colour

    /** Works out one section's colours again; true if they changed. */
    private boolean recolour(long target) {
        int tx = ChunkSectionPos.unpackX(target), ty = ChunkSectionPos.unpackY(target), tz = ChunkSectionPos.unpackZ(target);
        SectionLight centre = section(tx, ty, tz);
        boolean anySource = false;
        if (centre.block != null) {
            for (int dy = -1; dy <= 1 && !anySource; dy++)
                for (int dz = -1; dz <= 1 && !anySource; dz++)
                    for (int dx = -1; dx <= 1 && !anySource; dx++) anySource = section(tx + dx, ty + dy, tz + dz).hasColouredSource;
        }
        if (!anySource) return hues.remove(target) != null;

        int ox = (tx - 1) << 4, oy = (ty - 1) << 4, oz = (tz - 1) << 4;
        Arrays.fill(level, (byte) 0);
        Arrays.fill(glowLevel, (byte) 0);
        for (int dy = -1; dy <= 1; dy++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++) fillRegion(section(tx + dx, ty + dy, tz + dz), dx + 1, dy + 1, dz + 1);

        Arrays.fill(bucketStart, 0);
        for (int i = 0; i < VOLUME; i++) bucketStart[level[i] + 1]++;
        for (int l = 1; l <= 16; l++) bucketStart[l] += bucketStart[l - 1];
        int[] next = bucketStart.clone();
        for (int i = 0; i < VOLUME; i++) order[next[level[i]]++] = i;

        for (int l = 15; l >= 1; l--) {
            for (int k = bucketStart[l]; k < bucketStart[l + 1]; k++) {
                int i = order[k];
                hue[i] = blend(i, l);
            }
        }

        int[] result = null;
        for (int y = 0; y < 16; y++)
            for (int z = 0; z < 16; z++)
                for (int x = 0; x < 16; x++) {
                    int i = ((y + 16) * R + z + 16) * R + x + 16;
                    int h = level[i] > 0 ? hue[i] : LightColours.WHITE;
                    if (h != LightColours.WHITE && result == null) {
                        result = new int[4096];
                        Arrays.fill(result, LightColours.WHITE);
                    }
                    if (result != null) result[(y << 8) | (z << 4) | x] = h;
                }
        int[] old = result == null ? hues.remove(target) : hues.put(target, result);
        return !Arrays.equals(old, result);
    }

    private void fillRegion(SectionLight light, int sx, int sy, int sz) {
        if (light.block == null) return;
        int base = ((sy * 16) * R + sz * 16) * R + sx * 16;
        for (int y = 0; y < 16; y++)
            for (int z = 0; z < 16; z++) {
                int row = base + (y * R + z) * R;
                for (int x = 0; x < 16; x++) {
                    int l = light.block.get(x, y, z);
                    level[row + x] = (byte) l;
                    if (l > 0 && light.hasSource) {
                        BlockState state = light.states.get(x, y, z);
                        int luminance = state.getLuminance();
                        if (luminance > 0) {
                            int colour = LightColours.of(state);
                            glow[row + x] = colour != 0 ? colour : LightColours.WHITE;
                            glowLevel[row + x] = (byte) luminance;
                        }
                    }
                }
            }
    }

    private int blend(int i, int l) {
        int x = i % R, z = i / R % R, y = i / (R * R);
        long r = 0, g = 0, b = 0;
        int weight = 0;
        if (glowLevel[i] >= l) {
            int c = glow[i];
            r += 2L * (c >> 16 & 255);
            g += 2L * (c >> 8 & 255);
            b += 2L * (c & 255);
            weight += 2;
        }
        int best = l;
        for (int pass = 0; pass < 2 && weight == 0; pass++) {
            for (int d = 0; d < 6; d++) {
                int nx = x, ny = y, nz = z;
                switch (d) {
                    case 0 -> nx--;
                    case 1 -> nx++;
                    case 2 -> ny--;
                    case 3 -> ny++;
                    case 4 -> nz--;
                    default -> nz++;
                }
                if (nx < 0 || ny < 0 || nz < 0 || nx >= R || ny >= R || nz >= R) continue;
                int n = (ny * R + nz) * R + nx;
                int nl = level[n];
                // first pass: the blocks one level brighter; failing that (light through water, leaves), the brightest
                if (pass == 0 ? nl == l + 1 : nl > l && nl >= best) {
                    if (pass == 1 && nl > best) {
                        best = nl;
                        r = g = b = 0;
                        weight = 0;
                    }
                    int c = hue[n];
                    r += c >> 16 & 255;
                    g += c >> 8 & 255;
                    b += c & 255;
                    weight++;
                }
            }
        }
        if (weight == 0) return LightColours.WHITE;
        return LightColours.normalise((int) (r / weight) << 16 | (int) (g / weight) << 8 | (int) (b / weight));
    }

    // bricks

    private void publishBrick(long sectionPos) {
        // an old world's last run can overlap the next world's first; its bricks would land at the same coordinates
        if (!AsyncClientLighting.isCurrent(lighting)) return;
        int sx = ChunkSectionPos.unpackX(sectionPos), sy = ChunkSectionPos.unpackY(sectionPos), sz = ChunkSectionPos.unpackZ(sectionPos);
        if (!columns.contains(ChunkPos.toLong(sx, sz))) return;
        int constant = -1;
        for (int dy = -1; dy <= 1 && constant != -2; dy++)
            for (int dz = -1; dz <= 1 && constant != -2; dz++)
                for (int dx = -1; dx <= 1 && constant != -2; dx++) {
                    int value = section(sx + dx, sy + dy, sz + dz).constant;
                    if (value < 0 || (constant >= 0 && value != constant)) constant = -2;
                    else constant = value;
                }
        if (constant >= 0) {
            LightBricks.publish(new LightBricks.Constant(sectionPos, (short) constant));
            LightStats.published(false);
            return;
        }

        int t = 0;
        for (int z = -1; z <= 16; z++)
            for (int y = -1; y <= 16; y++)
                for (int x = -1; x <= 16; x++) {
                    SectionLight light = section(sx + (x >> 4), sy + (y >> 4), sz + (z >> 4));
                    texels[t++] = light.texel(x & 15, y & 15, z & 15);
                }
        LightBricks.publish(new LightBricks.Brick(sectionPos, dilate(texels)));
        LightStats.published(true);
    }

    // solid blocks read 0; give them the brightest of their open neighbours so filtering doesn't darken edges
    private static short[] dilate(short[] in) {
        short[] out = in.clone();
        int s = LightBricks.SIDE;
        for (int z = 0; z < s; z++)
            for (int y = 0; y < s; y++)
                for (int x = 0; x < s; x++) {
                    int i = (z * s + y) * s + x;
                    if (in[i] != 0) continue;
                    int max = 0;
                    if (x > 0) max = nibbleMax(max, in[i - 1]);
                    if (x < s - 1) max = nibbleMax(max, in[i + 1]);
                    if (y > 0) max = nibbleMax(max, in[i - s]);
                    if (y < s - 1) max = nibbleMax(max, in[i + s]);
                    if (z > 0) max = nibbleMax(max, in[i - s * s]);
                    if (z < s - 1) max = nibbleMax(max, in[i + s * s]);
                    out[i] = (short) max;
                }
        return out;
    }

    private static int nibbleMax(int a, int b) {
        int out = 0;
        for (int shift = 0; shift < 16; shift += 4) out |= Math.max(a >> shift & 15, b >> shift & 15) << shift;
        return out;
    }

    // per-section light, cached for one update

    private SectionLight section(int x, int y, int z) {
        long pos = ChunkSectionPos.asLong(x, y, z);
        SectionLight light = sections.get(pos);
        if (light == null) {
            light = new SectionLight(x, y, z);
            sections.put(pos, light);
        }
        return light;
    }

    private final class SectionLight {
        final @Nullable ChunkNibbleArray block;
        final @Nullable ChunkNibbleArray sky;
        // for a section with no sky data: the section above it whose bottom layer stands in, or null for open sky
        final @Nullable ChunkNibbleArray skyAbove;
        final int @Nullable [] colours;
        final @Nullable PalettedContainer<BlockState> states;
        final boolean hasSource;
        final boolean hasColouredSource;
        // the packed texel this whole section holds, or -1 if it varies
        final int constant;

        SectionLight(int x, int y, int z) {
            ChunkSectionPos pos = ChunkSectionPos.from(x, y, z);
            ChunkNibbleArray blockArray = lighting.get(LightType.BLOCK).getLightSection(pos);
            block = blockArray == null || blockArray.isUninitialized(0) ? null : blockArray;
            sky = lighting.get(LightType.SKY).getLightSection(pos);
            ChunkNibbleArray above = null;
            if (sky == null) {
                int top = (lighting.getTopY() - 1) >> 4;
                for (int up = y + 1; up <= top + 1 && above == null; up++) above = lighting.get(LightType.SKY).getLightSection(ChunkSectionPos.from(x, up, z));
            }
            skyAbove = above;
            colours = hues.get(pos.asLong());

            ChunkSection section = null;
            LightSourceView view = chunks.getChunk(x, z);
            if (view instanceof Chunk chunk) {
                int index = chunk.sectionCoordToIndex(y);
                ChunkSection[] array = chunk.getSectionArray();
                if (index >= 0 && index < array.length) section = array[index];
            }
            states = section == null || section.isEmpty() ? null : section.getBlockStateContainer();
            hasSource = states != null && states.hasAny(s -> s.getLuminance() > 0);
            hasColouredSource = hasSource && states.hasAny(COLOURED_SOURCE);

            int skyConstant = skyConstant();
            constant = block == null && skyConstant >= 0 ? skyConstant : -1;
        }

        private int skyConstant() {
            ChunkNibbleArray source = sky != null ? sky : skyAbove;
            if (source == null) return 15;
            if (source.isUninitialized(15)) return 15;
            if (source.isUninitialized(0)) return 0;
            return -1;
        }

        short texel(int x, int y, int z) {
            int skyLevel = sky != null ? sky.get(x, y, z) : skyAbove != null ? skyAbove.get(x, 0, z) : 15;
            int l = block == null ? 0 : block.get(x, y, z);
            if (l == 0) return LightBricks.pack(0, 0, 0, skyLevel);
            int h = colours == null ? LightColours.WHITE : colours[(y << 8) | (z << 4) | x];
            return LightBricks.pack(channel(l, h >> 16), channel(l, h >> 8), channel(l, h), skyLevel);
        }

        private static int channel(int level, int hue) {
            return (level * (hue & 255) + 127) / 255;
        }
    }
}
