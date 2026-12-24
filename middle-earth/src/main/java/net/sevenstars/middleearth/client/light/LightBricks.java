package net.sevenstars.middleearth.client.light;

import org.jspecify.annotations.Nullable;

import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Light handed from the client light thread to the render engine's brick atlas. The
 * render thread drains it once a frame within its upload budget; nothing here is ever changed after it is queued.
 * <p>
 * A brick is one section plus a one-block rim, 18x18x18 texels indexed (z * 18 + y) * 18 + x (GL's own order for a 3D texture), starting one block below
 * and west and north of the section's corner. Each texel is RGBA4 as GL_UNSIGNED_SHORT_4_4_4_4: red, green and blue
 * block light in the top three nibbles, sky light in the low one. The brightest of red, green and blue always equals
 * vanilla's block light there. Solid texels hold the brightest of their open neighbours, so filtering doesn't darken
 * edges.
 */
public final class LightBricks {
    public static final int SIDE = 18;
    public static final int TEXELS = SIDE * SIDE * SIDE;

    public sealed interface Update permits Brick, Constant, DropColumn {
    }

    /** A section whose light varies. */
    public record Brick(long sectionPos, short[] texels) implements Update {
    }

    /** A section, rim included, holding one value throughout (open sky, or dark): no brick needed. */
    public record Constant(long sectionPos, short value) implements Update {
    }

    /** A chunk column left the world; free every brick in it. */
    public record DropColumn(int chunkX, int chunkZ) implements Update {
    }

    private static final ConcurrentLinkedQueue<Update> QUEUE = new ConcurrentLinkedQueue<>();
    private static volatile boolean rebuildAll;

    private LightBricks() {
    }

    public static @Nullable Update poll() {
        return QUEUE.poll();
    }

    /** Asks for every loaded section again, e.g. after the atlas was created or the light path turned on. */
    public static void requestAll() {
        QUEUE.clear();
        rebuildAll = true;
    }

    static boolean takeRebuildAll() {
        if (!rebuildAll) return false;
        rebuildAll = false;
        return true;
    }

    static void publish(Update update) {
        QUEUE.add(update);
    }

    public static short pack(int red, int green, int blue, int sky) {
        return (short) (red << 12 | green << 8 | blue << 4 | sky);
    }
}
