package net.sevenstars.middleearth.gui.lapidarytable;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.recipe.lapidary.RefractionReading;
import net.sevenstars.middleearth.recipe.lapidary.StudyGrade;
import net.sevenstars.middleearth.registries.content.gems.GemTypeRegistry;
import org.lwjgl.glfw.GLFW;

/**
 * The Refraction Reading half of the Lapidary Table screen: a candle on a ring shines through the
 * rotating gem, and the player locks the rim runes the refracted beam lights. Lamp and gem moves are
 * shown locally at once and re-synced from the handler once the server has caught up.
 */
@Environment(EnvType.CLIENT)
final class RefractionBoard {
    private static final float SCALE = 26.0F;
    private static final double RUNE_DRAW_RADIUS = 68.0;
    private static final int COLOR_BEAM = 0xFFD27A;
    private static final int COLOR_BEAM_GLOW = 0xFF9A2E;
    private static final int COLOR_RUNE_GLOW = 0x8FD4FF;

    private static final String[][] RUNES = {
        {"#....", "##...", "#.#..", "#..#.", "#....", "#....", "#...."},
        {"..#..", "..#..", ".###.", "#.#.#", "..#..", "..#..", "..#.."},
        {"#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"},
        {"..#..", ".###.", "#.#.#", "..#..", "..#..", "..#..", "..#.."},
        {"#...#", ".#.#.", "..#..", "..#..", "..#..", ".#.#.", "#...#"},
        {"..#..", ".#.#.", "#...#", ".#.#.", "..#..", "..#..", "..#.."},
        {"#...#", "##.##", "#.#.#", "#...#", "#...#", "#...#", "#...#"},
        {"...#.", "..#..", ".#...", "..#..", "...#.", "..#..", ".#..."},
    };

    private final LapidaryScreen screen;
    private final LapidaryScreenHandler handler;
    private final LapidaryParticles particles;
    private final MinecraftClient client = MinecraftClient.getInstance();

    private ButtonWidget studyButton;
    private ButtonWidget turnLeft;
    private ButtonWidget turnRight;

    private int localLamp;
    private int localGem;
    private int pendingTicks;
    private boolean draggingLamp;
    private boolean draggingGem;
    private double gemDragAngle;
    private double gemDragAccumulated;
    private int lastState = -1;
    private int lastLocked;
    private final long[] lockFlash = new long[LapidaryScreenHandler.MAX_RUNES];
    private long finishFlash;
    private StudyGrade aimGrade;
    private StudyGrade previousAim;
    private long aimChanged;
    private float flameSpawn;
    private float smokeSpawn;
    private boolean beamHit;
    private int beamHitX;
    private int beamHitY;
    private float beamMoteSpawn;

    RefractionBoard(LapidaryScreen screen, LapidaryParticles particles) {
        this.screen = screen;
        this.handler = screen.getScreenHandler();
        this.particles = particles;
    }

    void init(int x, int y) {
        studyButton = screen.add(ButtonWidget.builder(Text.translatable("gui.middle-earth.lapidary.study"),
                button -> screen.click(LapidaryScreenHandler.START))
            .dimensions(x + LapidaryScreen.PANEL_X + 4, y + 44, 72, 18).build());
        turnLeft = screen.add(new ArrowButton(x + LapidaryScreen.PANEL_X + 4, y + 66, 35, 18, true, () -> turnGem(1)));
        turnRight = screen.add(new ArrowButton(x + LapidaryScreen.PANEL_X + 41, y + 66, 35, 18, false, () -> turnGem(-1)));
        localLamp = handler.getLamp();
        localGem = handler.getGemStep();
        lastState = handler.getState();
        lastLocked = lockedMask();
    }

    void tick() {
        int state = handler.getState();
        if (state != lastState) {
            pendingTicks = 0;
            if (state == LapidaryScreenHandler.STATE_DONE) {
                finishFlash = Util.getMeasuringTimeMs();
            }
            if (state == LapidaryScreenHandler.STATE_STUDYING) {
                aimGrade = null;
                previousAim = null;
            }
            lastState = state;
        }
        int locked = lockedMask();
        for (int rune = 0; rune < LapidaryScreenHandler.MAX_RUNES; rune++) {
            if ((locked & ~lastLocked & (1 << rune)) != 0) {
                lockFlash[rune] = Util.getMeasuringTimeMs();
                particles.burst(runeOffset(rune), 10, 0xFFBFE6FF);
            }
        }
        lastLocked = locked;
        if (pendingTicks > 0) {
            pendingTicks--;
        } else if (!draggingLamp && !draggingGem) {
            localLamp = handler.getLamp();
            localGem = handler.getGemStep();
        }
        LapidaryScreenHandler.Setup setup = setup();
        boolean studying = state == LapidaryScreenHandler.STATE_STUDYING;
        studyButton.active = !studying && setup != null && !handler.hasNotesWaiting()
            && handler.hasPaper()
            && (client.player.isCreative() || client.player.experienceLevel >= setup.band().xpLevels());
        studyButton.setMessage(Text.translatable(state == LapidaryScreenHandler.STATE_DONE
            ? "gui.middle-earth.lapidary.study_again" : "gui.middle-earth.lapidary.study"));
        turnLeft.active = studying;
        turnRight.active = studying;
    }

    boolean isBusy() {
        return studying();
    }

    void setVisible(boolean visible) {
        studyButton.visible = visible;
        turnLeft.visible = visible;
        turnRight.visible = visible;
    }

    void release() {
        draggingLamp = false;
        draggingGem = false;
    }

    void frame(float seconds) {
        flameSpawn += seconds * 28;
        smokeSpawn += seconds * 3;
        if (beamHit) {
            spawnBeamMotes(seconds);
            beamHit = false;
        }
    }

    private boolean studying() {
        return handler.getState() == LapidaryScreenHandler.STATE_STUDYING;
    }

    private LapidaryScreenHandler.Setup setup() {
        return LapidaryScreenHandler.setup(handler.getGem(),
            client.world == null ? null : client.world.getRegistryManager());
    }

    private int lockedMask() {
        int mask = 0;
        for (int rune = 0; rune < handler.getRuneCount(); rune++) {
            mask |= handler.isLocked(rune) ? 1 << rune : 0;
        }
        return mask;
    }

    private void turnGem(int steps) {
        if (!studying()) {
            return;
        }
        localGem = Math.floorMod(localGem + steps, RefractionReading.STEPS);
        pendingTicks = 10;
        screen.click(steps > 0 ? LapidaryScreenHandler.GEM_LEFT : LapidaryScreenHandler.GEM_RIGHT);
        screen.playClick(1.4F);
    }

    private void nudgeLamp(int steps) {
        if (!studying()) {
            return;
        }
        localLamp = Math.floorMod(localLamp + steps, RefractionReading.STEPS);
        pendingTicks = 10;
        screen.click(LapidaryScreenHandler.GRAB_LAMP);
        screen.click(LapidaryScreenHandler.SET_LAMP + localLamp);
        screen.playClick(1.8F);
    }

    private void dragLamp(double mouseX, double mouseY) {
        if (!studying()) {
            draggingLamp = false;
            return;
        }
        int step = Math.floorMod((int) Math.round(boardAngle(mouseX, mouseY) / RefractionReading.STEP_DEGREES),
            RefractionReading.STEPS);
        if (step != localLamp) {
            localLamp = step;
            pendingTicks = 10;
            screen.click(LapidaryScreenHandler.SET_LAMP + step);
            screen.playClick(1.8F);
        }
    }

    void drawBackground(DrawContext context, int x, int y, int mouseX, int mouseY) {
        if (handler.getSlot(1).getStack().isEmpty()) {
            context.drawItem(new ItemStack(Items.PAPER), x + LapidaryScreenHandler.PAPER_SLOT_X,
                y + LapidaryScreenHandler.GEM_SLOT_Y);
            context.fill(x + LapidaryScreenHandler.PAPER_SLOT_X, y + LapidaryScreenHandler.GEM_SLOT_Y,
                x + LapidaryScreenHandler.PAPER_SLOT_X + 16, y + LapidaryScreenHandler.GEM_SLOT_Y + 16, 0xAA8B8B8B);
        }
        int cx = x + LapidaryScreen.BOARD_X;
        int cy = y + LapidaryScreen.BOARD_Y;
        long now = Util.getMeasuringTimeMs();
        float time = now / 50.0F;

        drawRimRunes(context, cx, cy);
        if (studying() && !draggingGem && overLampRing(mouseX, mouseY)) {
            LapidaryDrawing.drawCircle(context, cx, cy, RefractionReading.LAMP_RING * SCALE, 0x90FFD27A);
        }

        LapidaryScreenHandler.Setup setup = setup();
        RefractionReading.Beam beam = null;
        if (setup != null) {
            int gemColor = GemTypeRegistry.get(client.world.getRegistryManager(), setup.gem())
                .map(type -> type.color().getRgb()).orElse(0xFFFFFF);
            double[][] poly = RefractionReading.rotate(setup.outline(), localGem);
            drawGem(context, cx, cy, poly, gemColor);
            float flash = 1.0F - (now - finishFlash) / 700.0F;
            if (finishFlash > 0 && flash > 0) {
                LapidaryDrawing.fillPolygon(context, cx, cy, poly, SCALE, ((int) (flash * 220) << 24) | 0xFFFFFF);
            }
            beam = RefractionReading.trace(setup.outline(), setup.band().index(), localLamp, localGem);
            drawBeam(context, cx, cy, beam, time);
        }

        if (handler.getState() != LapidaryScreenHandler.STATE_IDLE) {
            float pulse = 0.5F + 0.5F * MathHelper.sin(time * 0.4F);
            for (int rune = 0; rune < handler.getRuneCount(); rune++) {
                drawRune(context, cx, cy, rune, beam, pulse, now);
            }
        }

        double lampAngle = Math.toRadians(localLamp * RefractionReading.STEP_DEGREES);
        int lx = (int) Math.round(cx + Math.cos(lampAngle) * RefractionReading.LAMP_RING * SCALE);
        int ly = (int) Math.round(cy - Math.sin(lampAngle) * RefractionReading.LAMP_RING * SCALE);
        drawCandle(context, lx, ly, time);
        if (studying() && (draggingLamp || Math.hypot(mouseX - lx, mouseY - ly) <= 9)) {
            drawCandleHover(context, lx, ly, time);
        }
        spawnFlame(lx - cx, ly - cy);
        particles.draw(context, cx, cy, x, y, false);

        StudyGrade grade = handler.getLastGrade();
        if (handler.getState() == LapidaryScreenHandler.STATE_DONE && grade != null) {
            drawStamp(context, cx, cy, grade, now);
        }
    }

    private static void drawGem(DrawContext context, int cx, int cy, double[][] poly, int color) {
        LapidaryDrawing.fillPolygon(context, cx, cy, poly, SCALE, 0xA0000000 | color);
        LapidaryDrawing.fillPolygon(context, cx, cy, poly, SCALE * 0.45,
            0x70000000 | ColorHelper.lerp(0.45F, color, 0xFFFFFF));
        int line = 0xC0000000 | ColorHelper.lerp(0.35F, color, 0x000000);
        int light = 0xC0000000 | ColorHelper.lerp(0.55F, color, 0xFFFFFF);
        for (int i = 0; i < poly.length; i++) {
            double[] a = poly[i];
            double[] b = poly[(i + 1) % poly.length];
            LapidaryDrawing.drawLine(context, cx + a[0] * SCALE, cy - a[1] * SCALE,
                cx + a[0] * SCALE * 0.45, cy - a[1] * SCALE * 0.45, line, 1);
            LapidaryDrawing.drawLine(context, cx + a[0] * SCALE * 0.45, cy - a[1] * SCALE * 0.45,
                cx + b[0] * SCALE * 0.45, cy - b[1] * SCALE * 0.45, light, 1);
            LapidaryDrawing.drawLine(context, cx + a[0] * SCALE, cy - a[1] * SCALE, cx + b[0] * SCALE,
                cy - b[1] * SCALE, 0xFF000000 | color, 1);
        }
    }

    private void drawBeam(DrawContext context, int cx, int cy, RefractionReading.Beam beam, float time) {
        double[] points = beam.points();
        int segment = 0;
        for (int i = 0; i + 3 < points.length; i += 2, segment++) {
            float strength = Math.max(0.35F, 1.0F - 0.15F * Math.max(0, segment - 1));
            double x1 = cx + points[i] * SCALE;
            double y1 = cy - points[i + 1] * SCALE;
            double x2 = cx + points[i + 2] * SCALE;
            double y2 = cy - points[i + 3] * SCALE;
            LapidaryDrawing.drawLine(context, x1, y1, x2, y2, ((int) (strength * 90) << 24) | COLOR_BEAM_GLOW, 3);
            LapidaryDrawing.drawLine(context, x1, y1, x2, y2, ((int) (strength * 255) << 24) | COLOR_BEAM, 1);
        }
        if (beam.escaped()) {
            int ex = (int) Math.round(cx + points[points.length - 2] * SCALE);
            int ey = (int) Math.round(cy - points[points.length - 1] * SCALE);
            drawBeamSpark(context, ex, ey, time);
            beamHit = true;
            beamHitX = ex - cx;
            beamHitY = ey - cy;
        }
    }

    private static void drawBeamSpark(DrawContext context, int ex, int ey, float time) {
        float breathe = MathHelper.sin(time * 0.7F) * 0.5F + 0.5F;
        LapidaryDrawing.fillCircle(context, ex, ey, 4 + Math.round(breathe), 0x1CFFC94A);
        LapidaryDrawing.fillCircle(context, ex, ey, 2, 0x38FFD870);
        int arm = 2 + Math.round(breathe);
        int gold = 0xD0FFC94A;
        context.fill(ex - arm, ey, ex + arm + 1, ey + 1, gold);
        context.fill(ex, ey - arm, ex + 1, ey + arm + 1, gold);
        int diagonal = 0x80FFD27A;
        context.fill(ex - 1, ey - 1, ex, ey, diagonal);
        context.fill(ex + 1, ey - 1, ex + 2, ey, diagonal);
        context.fill(ex - 1, ey + 1, ex, ey + 2, diagonal);
        context.fill(ex + 1, ey + 1, ex + 2, ey + 2, diagonal);
        context.fill(ex, ey, ex + 1, ey + 1, 0xFFFFF6D0);
    }

    private static void drawRimRunes(DrawContext context, int cx, int cy) {
        for (int slot = 0; slot < RefractionReading.RUNE_SLOTS; slot++) {
            double angle = Math.toRadians(slot * RefractionReading.RUNE_SLOT_DEGREES);
            drawGlyph(context, glyphFor(slot * RefractionReading.RUNE_SLOT_DEGREES),
                cx + glyphOffset(Math.cos(angle)), cy + glyphOffset(-Math.sin(angle)), 0xFF4A3418, 0x50FFE6A8);
        }
    }

    private void drawRune(DrawContext context, int cx, int cy, int rune, RefractionReading.Beam beam, float pulse,
                          long now) {
        int[] offset = runeOffset(rune);
        int rx = cx + offset[0];
        int ry = cy + offset[1];
        boolean locked = handler.isLocked(rune);
        boolean lit = beam != null && RefractionReading.lights(beam.exitDegrees(), handler.getRune(rune));
        String[] glyph = glyphFor(handler.getRune(rune));
        if (locked) {
            LapidaryDrawing.fillCircle(context, rx, ry, 6, 0x502A6FB0);
            LapidaryDrawing.drawCircle(context, rx, ry, 6.5, 0xD0FFC94A);
            drawGlyphGlow(context, glyph, rx, ry, (0x48 << 24) | COLOR_RUNE_GLOW);
        } else if (lit) {
            LapidaryDrawing.fillCircle(context, rx, ry, 6, ((int) (50 + pulse * 60) << 24) | 0x6FB8F0);
            drawGlyphGlow(context, glyph, rx, ry, ((int) (40 + pulse * 40) << 24) | COLOR_RUNE_GLOW);
        } else {
            LapidaryDrawing.fillCircle(context, rx, ry, 5, ((int) (25 + pulse * 30) << 24) | 0x3E7FC0);
            drawGlyphGlow(context, glyph, rx, ry, ((int) (12 + pulse * 14) << 24) | COLOR_RUNE_GLOW);
        }
        float flash = (now - lockFlash[rune]) / 500.0F;
        if (lockFlash[rune] > 0 && flash < 1) {
            LapidaryDrawing.drawCircle(context, rx, ry, 5 + flash * 9, ((int) ((1 - flash) * 255) << 24) | 0xBFE6FF);
        }
        int color = locked ? ColorHelper.lerp(0.45F, COLOR_RUNE_GLOW, 0xFFFFFF)
            : lit ? ColorHelper.lerp(0.3F + 0.6F * pulse, COLOR_RUNE_GLOW, 0xFFFFFF)
            : ColorHelper.lerp(0.35F + 0.4F * pulse, 0x4A86C0, COLOR_RUNE_GLOW);
        drawGlyph(context, glyph, rx, ry, 0xFF000000 | color, 0x80000000);
    }

    private static void drawGlyphGlow(DrawContext context, String[] glyph, int cx, int cy, int color) {
        for (int row = 0; row < glyph.length; row++) {
            for (int col = 0; col < glyph[row].length(); col++) {
                if (glyph[row].charAt(col) == '#') {
                    int gx = cx - 2 + col;
                    int gy = cy - 3 + row;
                    context.fill(gx - 1, gy - 1, gx + 2, gy + 2, color);
                }
            }
        }
    }

    private static void drawGlyph(DrawContext context, String[] glyph, int cx, int cy, int color, int shadow) {
        for (int pass = 0; pass < 2; pass++) {
            int shift = pass == 0 ? 1 : 0;
            for (int row = 0; row < glyph.length; row++) {
                for (int col = 0; col < glyph[row].length(); col++) {
                    if (glyph[row].charAt(col) == '#') {
                        int gx = cx - 2 + col + shift;
                        int gy = cy - 3 + row + shift;
                        context.fill(gx, gy, gx + 1, gy + 1, pass == 0 ? shadow : color);
                    }
                }
            }
        }
    }

    private static String[] glyphFor(int degrees) {
        int slot = Math.floorMod(degrees / RefractionReading.RUNE_SLOT_DEGREES, RefractionReading.RUNE_SLOTS);
        return RUNES[(slot * 5 + slot / 4) % RUNES.length];
    }

    private static void drawCandleHover(DrawContext context, int fx, int fy, float time) {
        float breathe = 0.5F + 0.5F * MathHelper.sin(time * 0.35F);
        LapidaryDrawing.drawCircle(context, fx, fy, 9.5, ((int) (150 + breathe * 90) << 24) | COLOR_RUNE_GLOW);
        LapidaryDrawing.drawCircle(context, fx, fy, 10.5, ((int) (50 + breathe * 50) << 24) | COLOR_RUNE_GLOW);
        for (int k = 0; k < 5; k++) {
            double angle = time * 0.05 + k * MathHelper.TAU / 5;
            float twinkle = MathHelper.sin(time * 0.5F + k * 2.1F);
            if (twinkle < 0.2F) {
                continue;
            }
            int sx = (int) Math.round(fx + Math.cos(angle) * 10);
            int sy = (int) Math.round(fy - Math.sin(angle) * 10);
            int alpha = (int) (twinkle * 255) << 24;
            context.fill(sx, sy, sx + 1, sy + 1, alpha | 0xFFFFFF);
            if (twinkle > 0.7F) {
                int halo = (alpha >>> 1 & 0xFF000000) | COLOR_RUNE_GLOW;
                context.fill(sx - 1, sy, sx, sy + 1, halo);
                context.fill(sx + 1, sy, sx + 2, sy + 1, halo);
                context.fill(sx, sy - 1, sx + 1, sy, halo);
                context.fill(sx, sy + 1, sx + 1, sy + 2, halo);
            }
        }
    }

    private void drawCandle(DrawContext context, int fx, int fy, float time) {
        LapidaryDrawing.fillCircle(context, fx + 1, fy + 1, 8, 0x60000000);
        LapidaryDrawing.fillCircle(context, fx, fy, 8, 0xFF6B4A22);
        LapidaryDrawing.fillCircle(context, fx, fy, 7, 0xFFB08A4A);
        LapidaryDrawing.fillCircle(context, fx - 1, fy - 1, 5, 0xFFC9A35E);
        LapidaryDrawing.fillCircle(context, fx, fy, 5, 0xFFD8CCA8);
        LapidaryDrawing.fillCircle(context, fx, fy, 4, 0xFFEFE6C8);
        LapidaryDrawing.fillCircle(context, fx, fy, 2, 0xFFFFF6DC);
        float breathe = MathHelper.sin(time * 0.6F) * 0.5F + MathHelper.sin(time * 1.7F) * 0.3F;
        LapidaryDrawing.fillCircle(context, fx, fy, 11 + (int) (breathe * 2), 0x14FFB347);
        LapidaryDrawing.fillCircle(context, fx, fy, 7 + (int) breathe, 0x28FFC870);
        int size = 8 + Math.round(breathe * 2);
        int jx = particles.random.nextFloat() < 0.15F ? particles.random.nextInt(3) - 1 : 0;
        int jy = particles.random.nextFloat() < 0.15F ? particles.random.nextInt(3) - 1 : 0;
        LapidaryDrawing.drawSprite(context, LapidaryParticles.FLAME, fx - size / 2 + jx, fy - size / 2 + jy, size, 8,
            0xFFFFFFFF);
        context.fill(fx, fy, fx + 1, fy + 1, 0xFF2A1E14);
    }

    private void drawStamp(DrawContext context, int cx, int cy, StudyGrade grade, long now) {
        float appear = Math.min(1.0F, (now - finishFlash - 250) / 300.0F);
        if (appear <= 0) {
            return;
        }
        float scale = 2.6F - appear * 0.6F;
        int alpha = (int) (appear * 235);
        Integer rgb = grade.formatting().getColorValue();
        int color = (alpha << 24) | (rgb == null ? 0xFFFFFF : rgb);
        Text text = Text.translatable(grade.translationKey()).formatted(Formatting.BOLD);
        int width = screen.getTextRenderer().getWidth(text);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(cx, cy + 30);
        context.getMatrices().rotate(-0.18F);
        context.getMatrices().scale(scale);
        context.fill(-width / 2 - 4, -6, width / 2 + 4, 10, (alpha / 2 << 24) | 0x1A1210);
        context.drawText(screen.getTextRenderer(), text, -width / 2, -2, color, true);
        context.getMatrices().popMatrix();
    }

    private void spawnFlame(int ox, int oy) {
        while (flameSpawn >= 1) {
            flameSpawn -= 1;
            float px = ox + particles.random.nextFloat() * 2 - 1;
            float py = oy + particles.random.nextFloat() * 2 - 1;
            particles.radial(px, py, 3, 7, 0.25F + particles.random.nextFloat() * 0.3F,
                4 + particles.random.nextInt(3), 1, 0xFFFFFFFF).sprite = LapidaryParticles.FLAME;
        }
        while (smokeSpawn >= 1) {
            smokeSpawn -= 1;
            particles.radial(ox, oy, 5, 6, 0.9F + particles.random.nextFloat() * 0.6F, 2, 6, 0x70404040)
                .sprite = LapidaryParticles.SMOKE;
        }
    }

    private void spawnBeamMotes(float seconds) {
        beamMoteSpawn += seconds * 7;
        while (beamMoteSpawn >= 1) {
            beamMoteSpawn -= 1;
            float px = beamHitX + particles.random.nextFloat() * 2 - 1;
            float py = beamHitY + particles.random.nextFloat() * 2 - 1;
            int color = particles.random.nextBoolean() ? 0xE0FFD25A : 0xC0FFF0B0;
            particles.radial(px, py, 3, 5, 0.5F + particles.random.nextFloat() * 0.4F, 1, 1, color).gravity = -4;
        }
    }

    private int[] runeOffset(int rune) {
        double angle = Math.toRadians(handler.getRune(rune));
        return new int[] {glyphOffset(Math.cos(angle)), glyphOffset(-Math.sin(angle))};
    }

    private static int glyphOffset(double direction) {
        return (int) Math.floor(direction * RUNE_DRAW_RADIUS - 0.5);
    }

    void drawPanel(DrawContext context, int mouseX, int mouseY) {
        boolean overHelp = screen.isOverHelp(mouseX, mouseY);
        context.drawText(screen.getTextRenderer(), "?", LapidaryScreen.PANEL_X + 68, 4,
            overHelp ? 0xFFFFFFFF : LapidaryScreen.COLOR_LABEL, overHelp);

        int px = LapidaryScreen.PANEL_X + 5;
        int line = 90;
        LapidaryScreenHandler.Setup setup = setup();
        if (setup == null) {
            screen.wrapped(context, Text.translatable("gui.middle-earth.lapidary.place_gem"), px, line,
                LapidaryScreen.INK_DIM);
            return;
        }
        int cost = setup.band().xpLevels();
        screen.drawCost(context, cost, client.player.isCreative() || client.player.experienceLevel >= cost, px, line);
        line += 13;

        int state = handler.getState();
        int runes = state == LapidaryScreenHandler.STATE_IDLE ? setup.band().runes() : handler.getRuneCount();
        RefractionReading.Beam beam = state == LapidaryScreenHandler.STATE_STUDYING
            ? RefractionReading.trace(setup.outline(), setup.band().index(), localLamp, localGem) : null;
        for (int rune = 0; rune < runes; rune++) {
            boolean locked = state != LapidaryScreenHandler.STATE_IDLE && handler.isLocked(rune);
            boolean lit = beam != null && RefractionReading.lights(beam.exitDegrees(), handler.getRune(rune));
            LapidaryDrawing.drawPip(context, px + 3 + rune * 11, line + 3, locked ? 0xFFC98A10 : lit ? 0xFFFFF2B0 : 0,
                LapidaryScreen.INK);
        }
        line += 12;

        if (state != LapidaryScreenHandler.STATE_IDLE) {
            context.drawText(screen.getTextRenderer(), Text.translatable("gui.middle-earth.lapidary.moves",
                handler.getMoves()), px, line, LapidaryScreen.INK, false);
            line += 10;
            if (state == LapidaryScreenHandler.STATE_STUDYING) {
                StudyGrade goal = StudyGrade.fromMovesOverPar(handler.getMoves() - handler.getPar(),
                    handler.getRuneCount());
                long now = Util.getMeasuringTimeMs();
                if (goal != aimGrade) {
                    previousAim = aimGrade;
                    aimGrade = goal;
                    aimChanged = now;
                }
                float fade = Math.min(1.0F, (now - aimChanged) / 450.0F);
                if (previousAim != null && fade < 1) {
                    drawGoal(context, previousAim, px, line, 1 - fade);
                }
                drawGoal(context, aimGrade, px, line, previousAim == null ? 1 : fade);
                line += 22;
            } else {
                line += 2;
                StudyGrade grade = handler.getLastGrade();
                if (grade != null) {
                    context.drawText(screen.getTextRenderer(),
                        Text.translatable(grade.translationKey()).formatted(Formatting.BOLD),
                        px, line, gradeInk(grade), false);
                    line += 12;
                }
            }
        }
        StudyGrade held = handler.getGem().get(DataComponentTypesME.STUDY_GRADE);
        if (handler.hasNotesWaiting() && state != LapidaryScreenHandler.STATE_STUDYING) {
            screen.wrapped(context, Text.translatable("gui.middle-earth.lapidary.take_notes"), px, line,
                LapidaryScreen.INK_BAD);
        } else if (held != null && state == LapidaryScreenHandler.STATE_IDLE) {
            context.drawText(screen.getTextRenderer(), Text.translatable("gui.middle-earth.lapidary.studied"), px, line,
                LapidaryScreen.INK_DIM, false);
            context.drawText(screen.getTextRenderer(), Text.translatable(held.translationKey()), px, line + 10,
                gradeInk(held), false);
        }
    }

    private void drawGoal(DrawContext context, StudyGrade grade, int gx, int gy, float alpha) {
        int a = (int) (alpha * 255);
        if (a < 8) {
            return;
        }
        context.drawText(screen.getTextRenderer(), Text.translatable(grade.translationKey()), gx, gy,
            (a << 24) | (gradeInk(grade) & 0xFFFFFF), false);
        if (grade != StudyGrade.ROUGH_NOTES) {
            int limit = handler.getPar() + grade.maxOverPar(handler.getRuneCount());
            context.drawText(screen.getTextRenderer(), Text.translatable("gui.middle-earth.lapidary.aim", limit), gx,
                gy + 10, (a << 24) | (LapidaryScreen.INK_DIM & 0xFFFFFF), false);
        }
    }

    private static int gradeInk(StudyGrade grade) {
        return switch (grade) {
            case ROUGH_NOTES -> 0xFF5E5E5E;
            case CAREFUL -> 0xFF2F7A2F;
            case THOROUGH -> 0xFF1F6F7A;
            case MASTERFUL -> 0xFFA86E08;
        };
    }

    void drawTooltips(DrawContext context, int mouseX, int mouseY) {
        if (screen.isOverHelp(mouseX, mouseY)) {
            List<Text> help = new ArrayList<>();
            for (int i = 1; i <= 6; i++) {
                help.add(Text.translatable("gui.middle-earth.lapidary.help." + i));
            }
            context.drawTooltip(screen.getTextRenderer(), help, mouseX, mouseY);
        }
    }

    private double boardDistance(double mouseX, double mouseY) {
        return Math.hypot(mouseX - (screen.left() + LapidaryScreen.BOARD_X),
            mouseY - (screen.top() + LapidaryScreen.BOARD_Y));
    }

    private double boardAngle(double mouseX, double mouseY) {
        return Math.toDegrees(Math.atan2(-(mouseY - (screen.top() + LapidaryScreen.BOARD_Y)),
            mouseX - (screen.left() + LapidaryScreen.BOARD_X)));
    }

    private boolean overLampRing(double mouseX, double mouseY) {
        return Math.abs(boardDistance(mouseX, mouseY) - RefractionReading.LAMP_RING * SCALE) <= 9;
    }

    boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !studying()) {
            return false;
        }
        for (int rune = 0; rune < handler.getRuneCount(); rune++) {
            int[] offset = runeOffset(rune);
            int rx = screen.left() + LapidaryScreen.BOARD_X + offset[0];
            int ry = screen.top() + LapidaryScreen.BOARD_Y + offset[1];
            if (Math.abs(mouseX - rx) <= 6 && Math.abs(mouseY - ry) <= 6) {
                if (!handler.isLocked(rune)) {
                    screen.click(LapidaryScreenHandler.LOCK_RUNE + rune);
                }
                return true;
            }
        }
        if (boardDistance(mouseX, mouseY) <= SCALE * 1.05) {
            draggingGem = true;
            gemDragAngle = boardAngle(mouseX, mouseY);
            gemDragAccumulated = 0;
            return true;
        }
        if (overLampRing(mouseX, mouseY)) {
            draggingLamp = true;
            screen.click(LapidaryScreenHandler.GRAB_LAMP);
            dragLamp(mouseX, mouseY);
            return true;
        }
        return false;
    }

    boolean mouseDragged(double mouseX, double mouseY) {
        if (draggingLamp) {
            dragLamp(mouseX, mouseY);
            return true;
        }
        if (draggingGem) {
            double angle = boardAngle(mouseX, mouseY);
            double delta = angle - gemDragAngle;
            delta -= Math.floor((delta + 180) / 360) * 360;
            gemDragAngle = angle;
            gemDragAccumulated += delta;
            while (gemDragAccumulated >= RefractionReading.STEP_DEGREES) {
                gemDragAccumulated -= RefractionReading.STEP_DEGREES;
                turnGem(1);
            }
            while (gemDragAccumulated <= -RefractionReading.STEP_DEGREES) {
                gemDragAccumulated += RefractionReading.STEP_DEGREES;
                turnGem(-1);
            }
            return true;
        }
        return false;
    }

    boolean mouseReleased() {
        if (draggingLamp || draggingGem) {
            draggingLamp = false;
            draggingGem = false;
            pendingTicks = 10;
            return true;
        }
        return false;
    }

    boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
        if (verticalAmount != 0 && boardDistance(mouseX, mouseY) <= RefractionReading.RUNE_RING * SCALE + 8) {
            turnGem(verticalAmount > 0 ? 1 : -1);
            return true;
        }
        return false;
    }

    boolean keyPressed(int keyCode) {
        if (!studying()) {
            return false;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_A -> turnGem(1);
            case GLFW.GLFW_KEY_D -> turnGem(-1);
            case GLFW.GLFW_KEY_LEFT -> nudgeLamp(1);
            case GLFW.GLFW_KEY_RIGHT -> nudgeLamp(-1);
            default -> {
                return false;
            }
        }
        return true;
    }
}
