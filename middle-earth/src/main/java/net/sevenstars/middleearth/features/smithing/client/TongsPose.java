package net.sevenstars.middleearth.features.smithing.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeHold;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeStation;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AnvilGrip;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilEntityRenderer;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a smith holds tongs: GRIP presses a piece onto an anvil (AnvilGrip) or holds one in a forge's fire (ForgeHold),
 * HEAT holds one out into a lesser fire (tongs in use). Used by the render mixins in mixin.smithing. Who grips comes from the synced AnvilGrip.GRIPPING attachment, or
 * straight from AnvilGripClient for the local player so the pose does not wait on the server.
 */
@Environment(EnvType.CLIENT)
public final class TongsPose {
    public enum Kind { GRIP, HEAT }

    /**
     * The pose, the arm holding the tongs, how far the arm has come up (0..1), where the smith looks (degrees down) and,
     * gripping, which way the third person arm reaches (model space, toward the hand's hold on the tongs).
     */
    public record State(Kind kind, Arm arm, float raise, float pitch, @Nullable Vector3f reach) {}

    public static final RenderStateDataKey<State> POSE = RenderStateDataKey.create(() -> "middle-earth:tongs_pose");

    private static final float RAISE_TICKS = 5F;
    private static final float HEAT_PITCH = -1.25F, HEAT_INWARD = 0.15F;
    // first person, in the hand's space after vanilla's equip offset (ITEM_*); "in" is toward the middle of the screen
    public static final float ITEM_X = 0.56F, ITEM_Y = -0.52F, ITEM_Z = -0.72F;
    private static final float HEAT_IN = 0.3F, HEAT_UP = 0.24F, HEAT_FORWARD = -0.22F, HEAT_TILT = -55F, HEAT_TURN = 25F,
        HEAT_LEAN = 35F;
    // where both holds show the palm, in camera space for the right hand (x mirrored for the left): out toward the
    // side of the screen, the tongs swung from it so the held piece sits in the middle of the view (heating: the jaws
    // JAWS_AIM toward the hand's side, as the piece runs on past them) or the jaws on the anvil
    private static final float PALM_X = 0.48F, PALM_Y = -0.16F, PALM_Z = -0.8F, JAWS_AIM = 0.15F;
    // the palm of vanilla's bare arm (1.5 px up from the end of the arm), which the drawn arm is moved from
    private static final float VANILLA_PALM_X = 0.704F, VANILLA_PALM_Y = -0.523F, VANILLA_PALM_Z = -1.062F;
    // tongs model points: between the handles 3.5 px in from their ends, so the ends show past the hand, and the jaw tips
    private static final float HANDLES_X = 4.5F / 16, HANDLES_Y = 4.5F / 16, JAWS_X = 12.5F / 16, JAWS_Y = 12.5F / 16;
    // a player model's shoulder pivot (5, 2 px), its palm 8.5 px down the arm, and the model's scale
    private static final float MODEL_SCALE = 0.9375F, SHOULDER_X = 5F / 16, SHOULDER_Y = 1.501F - 2F / 16;
    public static final float ARM_REACH = 8.5F / 16 * MODEL_SCALE;
    // third person gripping, the arm's turn about its own length, and its cube's middle off the pivot (model px)
    // the heat hold's sway: hand drift (camera units) and roll about the tongs' length (degrees)
    private static final float SWAY_X = 0.012F, SWAY_Y = 0.008F, SWAY_ROLL = 5F;
    private static final float GRIP_SPIN = (float) Math.PI / 2, MIDDLE = 1F;

    private TongsPose() {}

    /** Gripping on an anvil: the tongs are drawn there, not in the hand. Every forge's hold keeps them in hand. */
    public static boolean gripping(PlayerEntity player) {
        return grippedAnvil(player) != null;
    }

    /** The forge this player holds a piece in (ForgeHold); their tongs are drawn there (ForgeRenderer). */
    public static @Nullable BlockPos heldForge(PlayerEntity player) {
        if (player == MinecraftClient.getInstance().player) {
            return AnvilGripClient.heldForge() != null && !StepIn.walking() ? AnvilGripClient.heldForge() : null;
        }
        return player.getAttached(ForgeHold.HOLDING);
    }

    /** The arm whose tongs grip: the off hand's at an anvil, the tongs' hand at a forge. */
    public static Arm gripArm(PlayerEntity player) {
        if (heldForge(player) != null) {
            Hand hand = ForgeHold.tongsHand(player);
            return arm(player, hand == null ? Hand.OFF_HAND : hand);
        }
        return player.getMainArm().getOpposite();
    }

    /** The anvil this player holds a piece on; while gripping their tongs are drawn there (ShapingAnvilEntityRenderer). */
    public static @Nullable BlockPos grippedAnvil(PlayerEntity player) {
        if (player == MinecraftClient.getInstance().player) {
            return AnvilGripClient.gripping() && !StepIn.walking() ? AnvilGripClient.grippedAnvil() : null;
        }
        return player.getAttached(AnvilGrip.GRIPPING);
    }

    public static @Nullable State of(PlayerEntity player, float tickProgress) {
        BlockPos forge = heldForge(player);
        if (forge != null && ForgeStation.at(player.getEntityWorld(), forge) != null) {
            return new State(Kind.HEAT, gripArm(player), 1F, player.getPitch(tickProgress), null);
        }
        BlockPos anvil = grippedAnvil(player);
        if (anvil != null) {
            Arm arm = player.getMainArm().getOpposite();
            Vec3d hold = ShapingAnvilEntityRenderer.gripHold(player, anvil, tickProgress);
            return new State(Kind.GRIP, arm, 1F, player.getPitch(tickProgress), reach(player, arm, hold, tickProgress));
        }
        if (player.isUsingItem() && RefineryTongsItem.isTongs(player.getActiveItem())) {
            return new State(Kind.HEAT, arm(player, player.getActiveHand()),
                Math.min(1F, player.getItemUseTime(tickProgress) / RAISE_TICKS), player.getPitch(tickProgress), null);
        }
        return null;
    }

    public static Arm arm(PlayerEntity player, Hand hand) {
        return hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
    }

    /** Where this arm's shoulder is in the world, from the player model's pivot turned by the body. */
    public static Vec3d shoulder(PlayerEntity player, Arm arm, float tickProgress) {
        double turn = Math.toRadians(180F - MathHelper.lerpAngleDegrees(tickProgress, player.lastBodyYaw, player.bodyYaw));
        float scale = MODEL_SCALE * player.getScale();
        double x = (arm == Arm.RIGHT ? SHOULDER_X : -SHOULDER_X) * scale;
        return player.getLerpedPos(tickProgress).add(x * Math.cos(turn), SHOULDER_Y * scale, -x * Math.sin(turn));
    }

    /** The way from the shoulder to {@code hold}, in the player model's space (y down, -z ahead). */
    private static Vector3f reach(PlayerEntity player, Arm arm, Vec3d hold, float tickProgress) {
        double turn = Math.toRadians(180F - MathHelper.lerpAngleDegrees(tickProgress, player.lastBodyYaw, player.bodyYaw));
        Vec3d d = hold.subtract(shoulder(player, arm, tickProgress));
        double cos = Math.cos(turn), sin = Math.sin(turn);
        return new Vector3f((float) -(d.x * cos - d.z * sin), (float) -d.y, (float) (d.x * sin + d.z * cos)).normalize();
    }

    /** Third person: gripping, the arm points from the shoulder at its hold on the tongs; heating holds it out level. */
    public static void poseArm(BipedEntityModel<?> model, State state) {
        boolean left = state.arm() == Arm.LEFT;
        ModelPart arm = left ? model.leftArm : model.rightArm;
        Vector3f d = state.reach();
        if (state.kind() == Kind.GRIP && d != null) {
            // the arm hangs along +y; turned by pitch then yaw it runs along d, then it spins GRIP_SPIN about its own
            // length, about the middle of its cube (MIDDLE off the pivot) so it stays where it was
            Quaternionf aim = new Quaternionf().rotationZYX(0F, (float) Math.atan2(-d.x, -d.z), (float) Math.atan2(-Math.hypot(d.x, d.z), d.y));
            Quaternionf spun = new Quaternionf(aim).rotateY((left ? -1F : 1F) * GRIP_SPIN);
            Vector3f angles = spun.getEulerAnglesZYX(new Vector3f());
            arm.pitch = angles.x;
            arm.yaw = angles.y;
            arm.roll = angles.z;
            Vector3f middle = new Vector3f(left ? MIDDLE : -MIDDLE, 0F, 0F);
            Vector3f shift = aim.transform(new Vector3f(middle)).sub(spun.transform(new Vector3f(middle)));
            arm.originX += shift.x;
            arm.originY += shift.y;
            arm.originZ += shift.z;
            return;
        }
        float in = left ? 1F : -1F;
        float pitch = HEAT_PITCH + model.head.pitch * 0.6F;
        float yaw = model.head.yaw * 0.6F + in * HEAT_INWARD;
        arm.pitch = MathHelper.lerp(state.raise(), arm.pitch, pitch);
        arm.yaw = MathHelper.lerp(state.raise(), arm.yaw, yaw);
        arm.roll = MathHelper.lerp(state.raise(), arm.roll, 0F);
    }

    /**
     * First person, before vanilla draws the bare arm: the arm is moved, unturned, so its palm sits on the tongs' hold,
     * at the tongs' own pixel size (the anvil's scale when gripping, the hand display's when heating). Gripping the hold
     * is where the anvil's tongs reach ({@code gripEnd}, in the world).
     */
    public static boolean firstPersonArm(MatrixStack matrices, State state, Camera camera, @Nullable Vec3d gripEnd, Matrix4f display) {
        float side = state.arm() == Arm.RIGHT ? 1F : -1F;
        Vector3f palm = new Vector3f();
        float scale;
        if (state.kind() == Kind.GRIP) {
            if (gripEnd == null) return false;
            palm = inCamera(camera, gripEnd);
            scale = ShapingAnvilEntityRenderer.TONGS_SCALE;
        } else {
            heatHold(state, display, palm);
            scale = Math.abs(display.getScale(new Vector3f()).x);
        }
        matrices.translate(palm.x, palm.y, palm.z);
        matrices.scale(scale, scale, scale);
        matrices.translate(-side * VANILLA_PALM_X, -VANILLA_PALM_Y, -VANILLA_PALM_Z);
        return true;
    }

    /** The tongs' first person display transform in this arm's hand. */
    public static Matrix4f display(PlayerEntity player, ItemStack tongs, Arm arm) {
        ItemRenderState state = new ItemRenderState();
        MinecraftClient.getInstance().getItemModelManager().clearAndUpdate(state, tongs,
            arm == Arm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, player.getEntityWorld(), player, 0);
        return TongsGrip.transform(state, arm == Arm.LEFT);
    }

    /** First person heating tongs, from vanilla's item origin in the hand (before {@code display}); a gripping hand draws none. */
    public static void firstPerson(MatrixStack matrices, State state, Matrix4f display) {
        if (state.kind() != Kind.HEAT) return;
        matrices.multiplyPositionMatrix(heatHold(state, display, new Vector3f()));
    }

    /**
     * The heating hold from vanilla's item origin: the tongs leaned over toward the fire, then moved and swung about
     * their hold so the palm sits at PALM and the piece in the middle of the view (as near as the tongs reach).
     * Puts the palm, in camera space, in {@code palm}.
     */
    private static Matrix4f heatHold(State state, Matrix4f display, Vector3f palm) {
        float side = state.arm() == Arm.RIGHT ? 1F : -1F, in = -side, r = state.raise();
        Vector3f item = new Vector3f(side * ITEM_X, ITEM_Y, ITEM_Z);
        Matrix4f lean = new Matrix4f().translate(in * HEAT_IN * r, HEAT_UP * r, HEAT_FORWARD * r)
            .rotateZ((float) Math.toRadians(-in * HEAT_LEAN * r))
            .rotateX((float) Math.toRadians(HEAT_TILT * r))
            .rotateY((float) Math.toRadians(in * -HEAT_TURN * r));
        Matrix4f held = new Matrix4f().translation(item).mul(lean).mul(display);
        Vector3f hold = held.transformPosition(new Vector3f(HANDLES_X, HANDLES_Y, 0.5F));
        Vector3f jaws = held.transformPosition(new Vector3f(JAWS_X, JAWS_Y, 0.5F));
        float reach = jaws.distance(hold);
        Vector3f to = new Vector3f(side * PALM_X, PALM_Y, PALM_Z);
        // the jaws on their sight line, reach from the palm; out of reach, as near it as they go
        Vector3f sight = new Vector3f(side * JAWS_AIM, 0F, -1F).normalize();
        float along = sight.dot(to), room = along * along - to.lengthSquared() + reach * reach;
        Vector3f middle = sight.mul(room >= 0 ? along + (float) Math.sqrt(room) : along);
        Quaternionf swing = new Quaternionf().slerp(
            new Quaternionf().rotationTo(new Vector3f(jaws).sub(hold), new Vector3f(middle).sub(to)), r);
        palm.set(hold).lerp(to, r);
        // held over the fire the hand drifts a little and rolls the tongs SWAY_ROLL each way about their length
        MinecraftClient client = MinecraftClient.getInstance();
        float t = client.player == null ? 0F : client.player.age + client.getRenderTickCounter().getTickProgress(true);
        palm.add(SWAY_X * r * MathHelper.sin(t * MathHelper.TAU / 70F), SWAY_Y * r * MathHelper.sin(t * MathHelper.TAU / 45F + 1F), 0F);
        Vector3f length = swing.transform(new Vector3f(jaws).sub(hold)).normalize();
        Quaternionf roll = new Quaternionf().rotationAxis(
            (float) Math.toRadians(SWAY_ROLL) * r * MathHelper.sin(t * MathHelper.TAU / 50F), length.x, length.y, length.z);
        return new Matrix4f().translation(-item.x, -item.y, -item.z).translate(palm).rotate(roll).rotate(swing)
            .translate(-hold.x, -hold.y, -hold.z).translate(item).mul(lean);
    }

    /** The way the gripping hand's palm shows on screen, in camera space (x to the right, -z ahead). */
    public static Vector3f palm(Arm arm) {
        return new Vector3f(arm == Arm.RIGHT ? PALM_X : -PALM_X, PALM_Y, PALM_Z);
    }

    /** A world point in camera space (x right, y up, -z ahead). */
    public static Vector3f inCamera(Camera camera, Vec3d point) {
        Vec3d ahead = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());
        Vec3d right = ahead.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d up = right.crossProduct(ahead);
        Vec3d d = point.subtract(camera.getCameraPos());
        return new Vector3f((float) d.dotProduct(right), (float) d.dotProduct(up), (float) -d.dotProduct(ahead));
    }

    /** A camera space point (x right, y up, -z ahead) in the world. */
    public static Vec3d inWorld(Camera camera, Vector3f point) {
        Vec3d ahead = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());
        Vec3d right = ahead.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d up = right.crossProduct(ahead);
        return camera.getCameraPos().add(right.multiply(point.x)).add(up.multiply(point.y)).add(ahead.multiply(-point.z));
    }
}
