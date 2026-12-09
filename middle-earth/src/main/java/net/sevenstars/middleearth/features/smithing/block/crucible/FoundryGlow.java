package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.Arrays;

/**
 * One Foundry's glow, drawn live into a small texture of 16 px tiles by the concept's own formulas (scratchpad
 * crucible/hearth.py), so it matches the test renders at any heat and any moment of the pour: the coal embers, pit
 * walls, rim, outer walls' top row, the lid's underside and sides, the pot's six sides, the fuel door's slots, and
 * the warm halo the molten metal leaves on the flue plate and the mould. Each texel is the colour and opacity the
 * concept lays full-bright over the block; it is only redrawn when what it shows changes.
 */
@Environment(EnvType.CLIENT)
public final class FoundryGlow implements AutoCloseable {
    public static final int COAL = 0, WALL = 1, RIM = 2, OUTER = 3, LID_BOT = 4, LID_N = 5, LID_S = 6, LID_E = 7, LID_W = 8,
        POT_DOWN = 9, POT_UP = 10, POT_N = 11, POT_S = 12, POT_W = 13, POT_E = 14, DOOR = 15, FLUE = 16, BENCH = 17;
    static final int COLUMNS = 5, W = COLUMNS * 16, H = 4 * 16;
    private static int next;

    /** What the glow shows: heat, pot depth (up 1 raised), lid height, tip, metal (0..1 of a full pot), concept frame. */
    public record Params(float heat, float potUp, float lidUp, float tip, float metal, float frame, float streamHeat,
                  long flueHot, boolean[] benchHot) {
        boolean same(Params o) {
            return o != null && heat == o.heat && potUp == o.potUp && lidUp == o.lidUp && tip == o.tip && metal == o.metal
                && frame == o.frame && streamHeat == o.streamHeat && flueHot == o.flueHot && Arrays.equals(benchHot, o.benchHot);
        }
    }

    /** Each {@link SmithingStyle}'s fuel door, rows 4 to 15 of the fuel box side: '#' an opening the fire shows through. */
    private static final String[][] DOOR_SLOTS = {
        { // bricks
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            ".....#.##.#.....",
            ".....#.##.#.....",
            ".....#.##.#.....",
            "................",
            "................",
            "................" },
        { // dwarven
            "................",
            "................",
            "................",
            "................",
            "................",
            "....#.#..#.#....",
            "....#.#..#.#....",
            "....#.#..#.#....",
            "................",
            "................",
            "................",
            "................" },
        { // elven
            "................",
            "................",
            ".......##.......",
            "......#..#......",
            "....#.#..#.#....",
            "....#.#..#.#....",
            "....#.#..#.#....",
            "....#.#..#.#....",
            "....#.#..#.#....",
            "................",
            "................",
            "................" },
        { // orcish
            ".......##.......",
            ".....#.##.#.....",
            "................",
            "................",
            ".......##.......",
            ".......##.......",
            ".......##.......",
            ".......##.......",
            ".......##.......",
            "................",
            "................",
            "................" }
    };

    public final Identifier id = MiddleEarth.id("dynamic/foundry_glow_" + next++);
    private final SmithingStyle style;
    private final NativeImage image = new NativeImage(W, H, true);
    private final NativeImageBackedTexture texture;
    private Params shown;

    public FoundryGlow(SmithingStyle style) {
        this.style = style;
        texture = new NativeImageBackedTexture(id::toString, image);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
    }

    public static float u(int tile, float texel) {
        return (tile % COLUMNS * 16 + texel) / W;
    }

    public static float v(int tile, float texel) {
        return (tile / COLUMNS * 16 + texel) / H;
    }

    public void update(Params p) {
        if (p.same(shown)) return;
        shown = p;
        float h = p.heat, up = p.potUp, cf = p.metal;
        float dk = late(1 - up), ch = late(1 - p.lidUp), lk0 = ch + (1 - ch) * 0.6F * cf, kp = 1 - 0.12F * (1 - cf);
        float fade = 1 - cube(1 - Math.min(1, h * 100 / 85));
        for (int v = 0; v < 16; v++) {
            for (int u = 0; u < 16; u++) {
                int i = v * 16 + u;
                // coal embers: crevices first and brightest, lump edges catch, faces only dimly
                float flick = FoundryGlowTables.COAL_FLICK[i];
                put(COAL, u, v, switch (FoundryGlowTables.COAL_KIND[i]) {
                    case 0 -> argb(mix(200, 255, h), mix(56, 214, h), mix(8, 110, h), 255 * fade * flick);
                    case 1 -> argb(mix(170, 255, h), mix(40, 150, h), mix(6, 40, h), 255 * 0.7F * fade * flick);
                    default -> argb(mix(140, 230, h), mix(30, 110, h), mix(4, 26, h), 255 * 0.3F * fade * h * flick);
                });
                put(WALL, u, v, glow(h, Math.min(1, 0.95F * pow(v / 15F, 1.5F) + 0.35F * (1 - up) * (1 - Math.abs(v - 9) / 9F)
                    + 0.3F * (1 - up) * Math.max(0, 1 - v / 4F) + 0.12F)));
                put(RIM, u, v, glow(h, rim(u, v, 1 - up)));
                put(OUTER, u, v, glow(h, v == 0 ? 0.35F * rim(0, 0, 0) : 0));
                // the lid warms from the metal under it; pouring, the side away from the bench (w 0) cools first
                float bot = 1 - 0.65F * Math.max(Math.abs(u + 0.5F - 8) / 7, Math.abs(v + 0.5F - 8) / 6), side = Math.max(0, (v - 12) / 3F) * 0.45F;
                put(LID_BOT, u, v, glow(h, bot * lid(lk0, p, (u - 1) / 14F)));
                put(LID_S, u, v, glow(h, side * lid(lk0, p, (u - 1) / 14F)));
                put(LID_N, u, v, glow(h, side * lid(lk0, p, (15 - u) / 14F)));
                put(LID_E, u, v, glow(h, side * lid(lk0, p, 1)));
                put(LID_W, u, v, glow(h, side * lid(lk0, p, 0)));
                // the pot's own heat: hottest at the foot that sat in the coals, white hot on its base
                float sideG = sideG(v, dk);
                float n4 = FoundryGlowTables.NOISE_4[i], n5 = FoundryGlowTables.NOISE_5[i];
                put(POT_DOWN, u, v, potGlow(h, kp * Math.max(0, (1 + 0.9F * (1 - Math.max(Math.abs(u + 0.5F - 8), Math.abs(v + 0.5F - 8)) / 8)) * n4)));
                put(POT_UP, u, v, potGlow(h, kp * Math.max(0, potRim(u, v, dk, cf, p.tip, p.streamHeat) * FoundryGlowTables.NOISE_2[i])));
                put(POT_N, u, v, potGlow(h, kp * Math.max(0, sideG * n5)));
                put(POT_S, u, v, potGlow(h, kp * Math.max(0, sideG * n5)));
                put(POT_W, u, v, potGlow(h, kp * Math.max(0, sideG * n4)));
                put(POT_E, u, v, potGlow(h, kp * Math.max(0, sideG * n4)));
                put(DOOR, u, v, door(style, u, v, fade));
                put(FLUE, u, v, halo(u, v, (x, z) -> funnelHot(p.flueHot, x, z)));
                put(BENCH, u, v, halo(u, v, (x, z) -> p.benchHot[z * 16 + x]));
            }
        }
        texture.upload();
    }

    // --- the concept's formulas ---

    /** Heat h reaching a pixel by share g: the colour and opacity a heated item shows there, at most 45 % opaque. */
    private static int glow(float h, float g) {
        float f = 1 - cube(1 - MathHelper.clamp(h * g * 100 / 85, 0, 1));
        return argb(glowCol(f, 0), glowCol(f, 1), glowCol(f, 2), (int) (255 * 0.45F * f));
    }

    /** As glow, but past full it keeps going: orange to white hot, 45 % to 80 % opaque. */
    private static int potGlow(float h, float g) {
        g = Math.max(0, h * g * 100 / 85);
        if (g <= 1) return glow(1, g * 85 / 100);
        float w = Math.min(1, (g - 1) / 0.9F);
        return argb(255, mix(128, 240, w), mix(18, 196, w), (int) (255 * (0.45F + 0.35F * w)));
    }

    private static int glowCol(float f, int c) {
        int[] a = {170, 22, 2}, b = {232, 72, 6}, d = {255, 128, 18};
        return f < 0.5F ? mix(a[c], b[c], f * 2) : mix(b[c], d[c], f * 2 - 1);
    }

    private static float rim(int u, int v, float k) {
        float d = Math.max(Math.max(Math.max(2 - (u + 0.5F), (u + 0.5F) - 14), 0), Math.max(Math.max(2 - (v + 0.5F), (v + 0.5F) - 14), 0));
        float t = d < 0.1F ? 1 : d < 1 ? 0.6F : 0.35F;
        return t * 0.45F * k + 0.12F * (float) Math.sqrt(t);
    }

    /** The lid's share of the heat at w (0 away from the bench, 1 beside it) for this moment of the pour. */
    private static float lid(float lk0, Params p, float w) {
        float i = p.frame;
        float back = i >= 52 && p.metal * 36 > 0.2F ? ease((i - 52) / 8) : 0;
        if (i >= 16 && i < 60) {
            float k = Math.min(1, (i - 16) / 6) * (1 - back);
            return lk0 * (1 - k * (1 - 0.25F * w));
        }
        return lk0;
    }

    private static float sideG(int v, float dk) {
        return (0.05F + 0.6F * (v / 15F) * (v / 15F)) * (1 - dk) + dk + Math.max(0, (v - 10) / 5F) * 0.85F;
    }

    /** The pot's rim from above: its outer edge as the walls' top, the inner ring warming with the metal level, the lip and stream path while pouring. */
    private static float potRim(int u, int v, float dk, float cf, float tip, float stream) {
        int r = Math.min(Math.min(u - 3, 12 - u), Math.min(v - 3, 12 - v));
        if (r < 0) return 0;
        float g = sideG(4, dk) + r * 0.22F * cf * (1 - dk);
        if (u >= 11) {
            g += 0.3F * tip * cf * (1 - Math.abs(v - 7.5F) / 3);
            if (v == 7 || v == 8) g += 0.75F * stream;
            else if (v == 6 || v == 9) g += 0.3F * stream;
        }
        return g;
    }

    /** The fuel door's openings with the fire behind them: brightest at each opening's foot. */
    private static int door(SmithingStyle style, int u, int v, float f) {
        if (f <= 0) return 0;
        boolean textured = style == SmithingStyle.ELVEN || style == SmithingStyle.ORCISH;
        if (!slot(style, u, v)) {
            if (style != SmithingStyle.ORCISH || !(slot(style, u - 1, v) || slot(style, u + 1, v) || slot(style, u, v - 1) || slot(style, u, v + 1))) return 0;
            return argb(232, 72, 6, 255 * 0.24F * f);
        }
        if (textured) {
            int head = 0, foot = 0;
            while (slot(style, u, v - head - 1)) head++;
            while (slot(style, u, v + foot + 1)) foot++;
            float jitter = ((u * 73856093 ^ v * 19349663) & 1023) / 1023F - 0.5F;
            float k = MathHelper.clamp(((head + 0.5F) / (head + foot + 1)) * 0.85F + 0.15F
                + jitter * (style == SmithingStyle.ELVEN ? 0.44F : 0.8F), 0, 1) * 3;
            int i = Math.min(2, (int) k);
            float s = k - i;
            return argb(mix(10, mix(FIRE[i][0], FIRE[i + 1][0], s), f), mix(10, mix(FIRE[i][1], FIRE[i + 1][1], s), f),
                mix(10, mix(FIRE[i][2], FIRE[i + 1][2], s), f), 255);
        }
        int below = slot(style, u, v + 1) ? slot(style, u, v + 2) ? 2 : 1 : 0;
        int r = below < 2 ? 255 : 214, g = below == 0 ? 236 : below == 1 ? 150 : 74, b = below == 0 ? 150 : below == 1 ? 30 : 12;
        return argb(mix(10, r, f), mix(10, g, f), mix(10, b, f), 255);
    }

    // the fire seen through a textured door: deep red, red, orange, yellow
    private static final int[][] FIRE = {{110, 18, 6}, {214, 74, 12}, {255, 150, 30}, {255, 236, 150}};

    private static boolean slot(SmithingStyle style, int u, int v) {
        String[] rows = DOOR_SLOTS[style.ordinal()];
        return u >= 0 && u < 16 && v >= 4 && v - 4 < rows.length && rows[v - 4].charAt(u) == '#';
    }

    // the funnel's molten cells, x from the flue's west edge: its round pool (column 0), tunnel and spout (1..4), the fall (5)
    private static boolean funnelHot(long hot, int x, int z) {
        if (z >= 5 && z <= 10 && x >= (z == 5 || z == 10 ? 2 : 1) && x <= (z == 5 || z == 10 ? 5 : 6)) return (hot & 1) != 0;
        return x >= 6 && x <= 10 && (z == 7 || z == 8) && (hot >> (x - 5) & 1) != 0;
    }

    private interface Hot {
        boolean at(int u, int v);
    }

    /** Stone beside molten metal warms: 30 % a pixel out, 13 % two out. */
    private static int halo(int u, int v, Hot hot) {
        if (hot.at(u, v)) return 0;
        int d = 3;
        for (int dv = -2; dv <= 2; dv++) {
            for (int du = -2; du <= 2; du++) {
                int x = u + du, z = v + dv;
                if (x >= 0 && z >= 0 && x < 16 && z < 16 && hot.at(x, z)) d = Math.min(d, Math.max(Math.abs(du), Math.abs(dv)));
            }
        }
        return d == 1 ? argb(232, 72, 6, 255 * 0.3F) : d == 2 ? argb(232, 72, 6, 255 * 0.13F) : 0;
    }

    /** Depth into the hearth (0 raised, 1 sat in) to the hearth's share: little change until the last quarter. */
    static float late(float d) {
        return 0.05F * d + 0.95F * square(Math.max(0, (d - 0.75F) / 0.25F));
    }

    static float ease(float t) {
        return 0.5F - 0.5F * MathHelper.cos(MathHelper.PI * MathHelper.clamp(t, 0, 1));
    }

    private static int mix(int a, int b, float t) {
        return (int) (a + (b - a) * t);
    }

    private static float cube(float x) {
        return x * x * x;
    }

    private static float square(float x) {
        return x * x;
    }

    private static float pow(float x, float p) {
        return (float) Math.pow(x, p);
    }

    private static int argb(int r, int g, int b, float a) {
        return MathHelper.clamp((int) a, 0, 255) << 24 | r << 16 | g << 8 | b;
    }

    private void put(int tile, int u, int v, int argb) {
        image.setColorArgb(tile % COLUMNS * 16 + u, tile / COLUMNS * 16 + v, argb);
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().getTextureManager().destroyTexture(id);
    }
}
