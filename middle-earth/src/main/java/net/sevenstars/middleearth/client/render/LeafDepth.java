package net.sevenstars.middleearth.client.render;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;

import java.util.concurrent.atomic.LongAdder;

/**
 * Buried leaf faces. Up close leaves draw every face between touching leaves, so a canopy several blocks deep is shaded
 * many times over per pixel, mostly by faces no one can see. A leaf is buried when every block within two steps of it
 * is a full leaf block: the two outer layers of a crown carry its see-through look, and a face between two buried
 * leaves is dropped. What lies outside the mesher's view of the world counts as open, so section edges keep their faces.
 * <p>
 * Sections are meshed on several threads at once; each keeps its own view and answers. A leaf placed or broken changes
 * buried-ness two blocks away, so it rebuilds the sections within two blocks of it (vanilla adds a block of margin, which
 * covers the full reach of the test). -Dmiddleearth.leafDepth=false turns the rule off.
 */
@Environment(EnvType.CLIENT)
public final class LeafDepth {
    public static final boolean ENABLED = !"false".equals(System.getProperty("middleearth.leafDepth"));

    private static final class Section {
        BlockView view;
        final Long2ByteOpenHashMap buried = new Long2ByteOpenHashMap(); // 1 open, 2 buried
        final BlockPos.Mutable at = new BlockPos.Mutable();
        int dropped;
    }

    private static final ThreadLocal<Section> SECTION = ThreadLocal.withInitial(Section::new);
    private static final LongAdder DROPPED = new LongAdder(), FOREST_SECTIONS = new LongAdder();
    private static long shownDropped, shownSections;
    private static String lastLine;

    private LeafDepth() {
    }

    public static void beginSection(BlockView view) {
        Section s = SECTION.get();
        s.view = view;
        s.buried.clear();
        s.dropped = 0;
    }

    public static void endSection() {
        Section s = SECTION.get();
        if (s.dropped > 0) {
            DROPPED.add(s.dropped);
            FOREST_SECTIONS.increment();
        }
        s.view = null;
        // a dense canopy fills a few thousand entries a section; only an unusually large one is shrunk back
        if (s.buried.size() > 16384) s.buried.trim(8192);
    }

    /** Whether the face of the leaf at pos towards side, which touches another leaf, can be left out. */
    public static boolean buriedFace(BlockPos pos, Direction side) {
        Section s = SECTION.get();
        if (s.view == null) return false;
        if (!buried(s, pos.getX(), pos.getY(), pos.getZ())) return false;
        if (!buried(s, pos.getX() + side.getOffsetX(), pos.getY() + side.getOffsetY(), pos.getZ() + side.getOffsetZ())) return false;
        s.dropped++;
        return true;
    }

    private static boolean buried(Section s, int x, int y, int z) {
        long key = BlockPos.asLong(x, y, z);
        byte known = s.buried.get(key);
        if (known != 0) return known == 2;
        boolean buried = true;
        for (int dx = -2; dx <= 2 && buried; dx++)
            for (int dy = -2; dy <= 2 && buried; dy++) {
                int left = 2 - Math.abs(dx) - Math.abs(dy);
                for (int dz = -left; dz <= left; dz++) {
                    if ((dx | dy | dz) == 0) continue;
                    if (!fullLeaf(s, x + dx, y + dy, z + dz)) {
                        buried = false;
                        break;
                    }
                }
            }
        s.buried.put(key, (byte) (buried ? 2 : 1));
        return buried;
    }

    // only whole leaf cubes hide what is behind them; anything else, or a block the view can't see, counts as open
    private static boolean fullLeaf(Section s, int x, int y, int z) {
        s.at.set(x, y, z);
        BlockState state = s.view.getBlockState(s.at);
        return state.getBlock() instanceof LeavesBlock && state.isFullCube(s.view, s.at);
    }

    /** Debug-screen line: buried faces left out since the last frame's count, or null when off. */
    public static String line() {
        if (!ENABLED) return null;
        long d = DROPPED.sum(), n = FOREST_SECTIONS.sum();
        if (n != shownSections) {
            lastLine = "ME leaf depth: " + (d - shownDropped) / Math.max(1, n - shownSections) + " buried faces left out per forest section ("
                    + (n - shownSections) + " built)";
            shownDropped = d;
            shownSections = n;
        }
        return lastLine;
    }
}
