package net.sevenstars.middleearth.gui.lapidarytable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;

/** Screen-space particles shared by both Lapidary Table boards; positions are relative to the board centre. */
@Environment(EnvType.CLIENT)
final class LapidaryParticles {
    static final Identifier FLAME = Identifier.ofVanilla("textures/particle/flame.png");
    static final Identifier SMOKE = Identifier.ofVanilla("textures/particle/generic_0.png");
    static final Identifier GLINT = Identifier.ofVanilla("textures/particle/glint.png");

    static final class Particle {
        float px;
        float py;
        float vx;
        float vy;
        float age;
        float life;
        float size0;
        float size1;
        int color;
        Identifier sprite;
        float gravity;
        boolean inSlot;
    }

    final Random random = new Random();
    private final List<Particle> particles = new ArrayList<>();

    Particle spawn(float px, float py, float vx, float vy, float life, float size0, float size1, int color) {
        Particle p = new Particle();
        p.px = px;
        p.py = py;
        p.vx = vx;
        p.vy = vy;
        p.life = life;
        p.size0 = size0;
        p.size1 = size1;
        p.color = color;
        particles.add(p);
        return p;
    }

    /** Spawns a particle moving in a random direction at {@code minSpeed} plus up to {@code speedRange}. */
    Particle radial(float px, float py, float minSpeed, float speedRange, float life, float size0, float size1,
                    int color) {
        float angle = random.nextFloat() * MathHelper.TAU;
        float speed = minSpeed + random.nextFloat() * speedRange;
        return spawn(px, py, MathHelper.cos(angle) * speed, MathHelper.sin(angle) * speed, life, size0, size1, color);
    }

    void burst(int[] at, int count, int color) {
        for (int i = 0; i < count; i++) {
            radial(at[0], at[1], 15, 25, 0.35F + random.nextFloat() * 0.3F, 5, 1, color).sprite = GLINT;
        }
    }

    void update(float seconds) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.age += seconds;
            if (p.age >= p.life || p.inSlot && p.py + LapidaryScreen.BOARD_Y < FacetingBench.SLOT_Y0 + 3) {
                it.remove();
                continue;
            }
            p.px += p.vx * seconds;
            p.py += p.vy * seconds;
            p.vx *= 0.9F;
            p.vy *= 0.9F;
            p.vy += p.gravity * seconds;
        }
    }

    /** Draws around the board centre (cx, cy); {@code faceting} hides particles behind the lens. */
    void draw(DrawContext context, int cx, int cy, int left, int top, boolean faceting) {
        for (Particle p : particles) {
            float t = p.age / p.life;
            int size = Math.max(1, Math.round(MathHelper.lerp(t, p.size0, p.size1)));
            int alpha = (int) (((p.color >>> 24) & 0xFF) * (1 - t));
            int rgb = p.sprite == FLAME ? ColorHelper.lerp(t, 0xFFFFFF, 0xFF6020) : p.color & 0xFFFFFF;
            if (faceting && Math.hypot(cx + p.px - (left + FacetingBench.LENS_X),
                cy + p.py - (top + FacetingBench.LENS_Y)) <= FacetingBench.LENS_R) {
                continue;
            }
            if (p.inSlot) {
                int sx = Math.round(cx + p.px) - left;
                int sy = Math.round(cy + p.py) - top;
                if (sx < FacetingBench.SLOT_X0 || sx + size > FacetingBench.SLOT_X1
                    || sy < FacetingBench.SLOT_Y0 || sy + size > FacetingBench.SLOT_Y1) {
                    continue;
                }
            }
            int sx = Math.round(cx + p.px) - size / 2;
            int sy = Math.round(cy + p.py) - size / 2;
            if (p.sprite == null) {
                context.fill(sx, sy, sx + size, sy + size, (alpha << 24) | rgb);
            } else {
                LapidaryDrawing.drawSprite(context, p.sprite, sx, sy, size, 8, (alpha << 24) | rgb);
            }
        }
    }
}
