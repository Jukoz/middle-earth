package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

// The fungus dead's broken gait, shared by the biped dead and the troll. Everything is picked from the mob's seed
// (its UUID hash), so each one keeps the same bad leg, droop rhythm and loll side.
final class Lurch {
    private static final float STRIDE = 0.6662F; // the biped walk's leg frequency
    private static final float BAD_STRIDE = 0.35F; // share of a full stride the bad leg manages
    private static final float DIP = 0.06F, ROLL = 0.12F;
    private static final int TWITCH_WINDOW = 30, TWITCH_TICKS = 6;

    private Lurch() {
    }

    static int badLeg(int seed) {
        return seed & 1;
    }

    // short dragging steps: the bad leg keeps a third of its swing and trails outward
    static void drag(ModelPart leg, int seed, float amplitude) {
        leg.pitch *= BAD_STRIDE;
        leg.roll += (badLeg(seed) == 0 ? 0.12F : -0.12F) * Math.min(1, amplitude * 2);
    }

    // the body sinks and rolls toward the bad leg while weight is on it; pivots at the feet
    static void tilt(int seed, float progress, float amplitude, MatrixStack matrices) {
        float phase = MathHelper.sin(progress * STRIDE + (badLeg(seed) == 0 ? 0 : MathHelper.PI));
        float load = Math.max(0, phase) * Math.min(1, amplitude * 1.5F);
        if (load <= 0) return;
        matrices.translate(0, -DIP * load, 0);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation((badLeg(seed) == 0 ? ROLL : -ROLL) * load));
    }

    // 0 (level) to about 0.7 (drooped), every 6-9 seconds, each arm on its own rhythm
    static float droop(int seed, float age, int arm) {
        float speed = arm == 0 ? 0.045F : 0.033F;
        float offset = ((seed >>> (arm * 8 + 1)) & 0xFF) / 40F;
        return (MathHelper.sin(age * speed + offset) * 0.5F + 0.5F) * 0.7F;
    }

    // a steady tilt to one side, with a short jerk now and then
    static float loll(int seed, float age) {
        float side = (seed & 2) == 0 ? 1 : -1;
        int window = MathHelper.floor(age / TWITCH_WINDOW);
        float twitch = 0;
        if (((window * 0x9E3779B9 ^ seed) >>> 28) < 4) {
            float t = age - window * TWITCH_WINDOW;
            if (t < TWITCH_TICKS) twitch = MathHelper.sin(t / TWITCH_TICKS * MathHelper.PI) * 0.35F;
        }
        return side * (0.28F + twitch);
    }
}
