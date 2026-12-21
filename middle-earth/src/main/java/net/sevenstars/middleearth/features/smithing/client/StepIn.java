package net.sevenstars.middleearth.features.smithing.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.heat.HeatSource;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import org.jetbrains.annotations.Nullable;

/**
 * Steps the smith to a working distance: to STAND_AT_ANVIL square in front of the anvil face nearest them when they
 * start gripping on it (AnvilGripClient), and straight in to STAND_AT_FIRE from a heat source they start holding a piece
 * in. A short walk at about walking pace that eases in and out, curving round the work while it closes in, eyes kept
 * on the work, made only when the way is clear: the spot must be free, floored and level with them, and so must the
 * ground along the way. The move itself goes through normal collision.
 */
@Environment(EnvType.CLIENT)
public final class StepIn {
    public static final double STAND_AT_ANVIL = 1.0, STAND_AT_FIRE = 1.3, STAND_AT_FORGE = 1.2;
    private static final double CLOSE_ENOUGH = 0.15, PER_TICK = 0.12;
    private static final int MAX_TICKS = 20, SAMPLES = 16;

    // the walk: round the work's centre from one angle and distance to another
    private static @Nullable Vec3d centre, lookAt;
    private static double fromAngle, toAngle, fromDistance, toDistance;
    private static int left, total;
    private static boolean wasHeating;

    private StepIn() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(StepIn::tick);
    }

    /**
     * Walk to {@code standAt} from {@code work} (horizontally), looking at {@code lookAt}: on this side of it, or with
     * {@code square} in front of its nearest face.
     */
    public static void start(ClientPlayerEntity player, Vec3d work, double standAt, Vec3d lookAt, boolean square) {
        left = 0;
        double distance = Math.hypot(player.getX() - work.x, player.getZ() - work.z);
        if (!player.isOnGround() || distance < 1.0E-3) return;
        double from = Math.atan2(player.getZ() - work.z, player.getX() - work.x), to = from;
        if (square) {
            double quarter = Math.PI / 2;
            to = from + MathHelper.wrapDegrees(Math.toDegrees(Math.round(from / quarter) * quarter - from)) * MathHelper.RADIANS_PER_DEGREE;
        }
        if (Math.abs(distance - standAt) < CLOSE_ENOUGH && Math.abs(to - from) * standAt < CLOSE_ENOUGH) return;
        Vec3d start = player.getEntityPos(), last = start;
        World world = player.getEntityWorld();
        double length = 0;
        for (int i = 1; i <= SAMPLES; i++) {
            Vec3d at = along(work, start.y, from, to, distance, standAt, i / (double) SAMPLES);
            BlockPos floor = BlockPos.ofFloored(at.x, at.y - 0.01, at.z);
            if (!world.isSpaceEmpty(player, player.getBoundingBox().offset(at.subtract(start)))
                || world.getBlockState(floor).getCollisionShape(world, floor).isEmpty()) {
                return;
            }
            length += at.distanceTo(last);
            last = at;
        }
        centre = work;
        StepIn.lookAt = lookAt;
        fromAngle = from;
        toAngle = to;
        fromDistance = distance;
        toDistance = standAt;
        total = left = MathHelper.clamp((int) Math.ceil(length / PER_TICK), 2, MAX_TICKS);
    }

    /** Walk straight to {@code target} (horizontally) within {@code maxTicks}, looking at {@code lookAt}, through normal collision. */
    public static void straight(ClientPlayerEntity player, Vec3d target, Vec3d lookAt, int maxTicks) {
        left = 0;
        double distance = Math.hypot(player.getX() - target.x, player.getZ() - target.z);
        if (distance < 0.02) return;
        centre = target;
        StepIn.lookAt = lookAt;
        fromAngle = toAngle = Math.atan2(player.getZ() - target.z, player.getX() - target.x);
        fromDistance = distance;
        toDistance = 0;
        total = left = MathHelper.clamp((int) Math.ceil(distance / PER_TICK), 2, maxTicks);
    }

    /** The point {@code t} of the way round and in, from (from, fromDistance) to (to, toDistance) about the work. */
    private static Vec3d along(Vec3d work, double y, double from, double to, double fromDistance, double toDistance, double t) {
        double angle = MathHelper.lerp(t, from, to), distance = MathHelper.lerp(t, fromDistance, toDistance);
        return new Vec3d(work.x + Math.cos(angle) * distance, y, work.z + Math.sin(angle) * distance);
    }

    public static void stop() {
        left = 0;
    }

    /** Still on the way in; the grip waits for this to end before it reaches for the anvil (TongsPose). */
    public static boolean walking() {
        return left > 0;
    }

    private static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            left = 0;
            wasHeating = false;
            return;
        }
        boolean heating = player.isUsingItem() && RefineryTongsItem.isTongs(player.getActiveItem());
        if (heating && !wasHeating) startHeating(player);
        if (!heating && wasHeating && !AnvilGripClient.gripping()) left = 0;
        wasHeating = heating;
        if (left <= 0 || centre == null || lookAt == null) return;
        // eased: slow off, slow to a stop
        double done = 1 - (left - 1) / (double) total, eased = done * done * (3 - 2 * done);
        Vec3d now = player.getEntityPos(), next = along(centre, now.y, fromAngle, toAngle, fromDistance, toDistance, eased);
        player.move(MovementType.SELF, new Vec3d(next.x - now.x, 0, next.z - now.z));
        Vec3d eye = player.getEyePos(), d = lookAt.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        player.setYaw(player.getYaw() + MathHelper.wrapDegrees(yaw - player.getYaw()) / left);
        player.setPitch(player.getPitch() + (pitch - player.getPitch()) / left);
        left--;
    }

    private static void startHeating(ClientPlayerEntity player) {
        HitResult hit = player.raycast(player.getBlockInteractionRange(), 0, true);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK
            || HeatSource.at(player.getEntityWorld(), block.getBlockPos()) == null) {
            return;
        }
        start(player, Vec3d.ofCenter(block.getBlockPos()), STAND_AT_FIRE, block.getPos(), false);
    }
}
