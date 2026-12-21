package net.sevenstars.middleearth.features.smithing.client;

import org.joml.Vector3f;
import org.joml.Quaternionf;
import net.minecraft.client.render.Camera;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.smithing.item.CruciblePour;
import net.sevenstars.middleearth.features.smithing.item.PourStance;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;

/**
 * The smith's side of a crucible pour: when one starts, StepIn walks them to its stance; from then until it ends they
 * are held on the spot, facing straight in with the stance's pitch, and the look is locked (PourLookLockMixin).
 */
@Environment(EnvType.CLIENT)
public final class PourClient {
    private static @Nullable CruciblePour walked;
    private static boolean locked;

    private PourClient() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(PourClient::tick);
    }

    // where this client's held crucible's lip was last drawn in first person, in the world, and when (ns)
    private static @Nullable Vec3d handLip;
    private static long handLipAt;

    /**
     * The lip as the first-person hand draws it, given camera-relative in world axes (the hand's matrices carry the
     * inverse view). The hand draws at a fixed 70° FOV and the world at the player's, so the point is spread across
     * the view by their ratio to land on the same pixel in the world's projection.
     */
    public static void handLip(Vector3f cameraRelative) {
        MinecraftClient client = MinecraftClient.getInstance();
        Camera camera = client.gameRenderer.getCamera();
        Quaternionf rotation = camera.getRotation();
        Vector3f view = new Vector3f(cameraRelative).rotate(new Quaternionf(rotation).conjugate());
        float k = (float) (Math.tan(Math.toRadians(client.options.getFov().getValue() / 2.0)) / Math.tan(Math.toRadians(35)));
        view.x *= k;
        view.y *= k;
        view.rotate(rotation);
        handLip = camera.getCameraPos().add(view.x, view.y, view.z);
        handLipAt = System.nanoTime();
    }

    /** The lip this client's stream should leave from in first person, if the hand drew it just now; else null. */
    public static @Nullable Vec3d handLip() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (handLip == null || !client.options.getPerspective().isFirstPerson() || System.nanoTime() - handLipAt > 200_000_000L) return null;
        return handLip;
    }

    /** A pour of this client's runs: the look stays put and the view steady. */
    public static boolean locked() {
        return locked;
    }

    private static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        CruciblePour pour = player == null ? null : player.getMainHandStack().get(DataComponentTypesME.CRUCIBLE_POUR);
        if (pour == null || CrucibleCarryPose.age(player, 0) < 0) {
            if (locked && walked != null) StepIn.stop();
            walked = null;
            locked = false;
            return;
        }
        locked = true;
        double eye = player.getDimensions(EntityPose.STANDING).eyeHeight();
        PourStance stance = PourStance.of(player, pour.bench(), net.sevenstars.middleearth.features.smithing.item.PourTarget.land(player.getEntityWorld(), pour.bench()), pour.side());
        if (!pour.equals(walked)) {
            walked = pour;
            StepIn.straight(player, stance.spot(), stance.lookAt(eye), CruciblePour.STEP - 2);
        }
        if (StepIn.walking()) return;
        // the walk could not quite make it (a ledge, a mob): the stance is the stance
        Vec3d at = player.getEntityPos();
        if (Math.hypot(at.x - stance.spot().x, at.z - stance.spot().z) > 0.03) player.setPosition(stance.spot().x, at.y, stance.spot().z);
        player.setVelocity(0, Math.min(0, player.getVelocity().y), 0);
        // turned the short way from the yaw the walk left, which may be wound past ±180, so the view doesn't spin
        player.setYaw(player.getYaw() + MathHelper.wrapDegrees(stance.yaw() - player.getYaw()));
        player.setPitch(stance.pitch());
    }
}
