package net.sevenstars.middleearth.features.smithing.block.shapingAnvil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.client.AnvilGripClient;
import net.sevenstars.middleearth.features.smithing.client.TongsGrip;
import net.sevenstars.middleearth.features.smithing.client.TongsPose;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws the piece on the anvil, and while a smith grips it (AnvilGrip) their tongs clamped on it, angled up toward
 * them; their hand draws no tongs meanwhile (TongsPose mixins), so the jaws stay put on the piece.
 */
public class ShapingAnvilEntityRenderer implements BlockEntityRenderer<ShapingAnvilBlockEntity, ShapingAnvilEntityRenderer.State> {

    // tongs drawn with no display transform, so the model is centred on the origin: the jaws' loop is centred on sprite
    // pixel (12.5, 3.5), and the handles run off from it at TONGS_SPRITE_ANGLE. They stand on edge, turned ROLL about
    // their length. While gripped the piece lies across the smith's view, its near end (TongsGrip) GRIP_ACROSS toward
    // their off hand, and the tongs run from it to where the hand holds them (gripHold), HOLD_REACH up the handles, at
    // the piece's own scale so their pixels match it.
    private static final float TIP_X = 12.5F / 16 - 0.5F, TIP_Y = 0.5F - 3.5F / 16, TONGS_SPRITE_ANGLE = 226F;
    private static final float HANDLES_UP = 15F, ROLL = 20F, GRIP_ACROSS = 0.3F, PIECE_Y = 1.025F, PIECE_SCALE = 0.75F;
    public static final float TONGS_SCALE = 0.75F;
    // from the jaw tips to the hold between the handles (sprite pixel 4.5, 11.5)
    private static final double HOLD_REACH = Math.hypot(8, 8) / 16 * TONGS_SCALE;
    // third person, about where the off hand would rest, by the smith's side at the waist
    private static final double HAND_UP = 1.0, HAND_FORWARD = 0.45, HAND_SIDE = 0.55;

    /** Where your own hand holds your gripping tongs, in the world, for the bare arm in first person (TongsFirstPersonMixin). */
    public static @Nullable Vec3d ownGripEnd;
    // where a gripped piece is drawn, per anvil, for its heat particles (HeatParticles)
    private static final Map<BlockPos, Matrix4f> GRIPPED = new HashMap<>();

    private final ItemModelManager itemModelManager;

    public ShapingAnvilEntityRenderer(BlockEntityRendererFactory.Context context) {
        this.itemModelManager = context.itemModelManager();
    }

    private int getLightLevel(World world, BlockPos pos) {
        int bLight = world.getLightLevel(LightType.BLOCK, pos);
        int sLight = world.getLightLevel(LightType.SKY, pos);
        return LightmapTextureManager.pack(bLight, sLight);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(ShapingAnvilBlockEntity entity, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        ItemStack stack = entity.getRenderStack(entity);
        state.facing = entity.getCachedState().get(AbstractShapingAnvilBlock.FACING);
        state.blockItem = stack.getItem() instanceof BlockItem;
        state.count = Math.min(stack.getCount(), ShapingAnvilBlockEntity.MAX_COLD_STACK);
        this.itemModelManager.clearAndUpdate(state.item, stack, ItemDisplayContext.FIXED, entity.getWorld(), null, 1);
        state.itemLight = entity.getWorld() == null ? LightmapTextureManager.MAX_LIGHT_COORDINATE
                : getLightLevel(entity.getWorld(), entity.getPos());
        updateTongs(entity, state, tickProgress);
    }

    private void updateTongs(ShapingAnvilBlockEntity entity, State state, float tickProgress) {
        state.tongs.clear();
        state.gripped = false;
        GRIPPED.remove(entity.getPos());
        if (!AnvilGripClient.gripping()) ownGripEnd = null;
        World world = entity.getWorld();
        if (world == null || !world.isClient() || state.item.isEmpty()) return;
        BlockPos pos = entity.getPos();
        for (PlayerEntity player : world.getPlayers()) {
            if (!pos.equals(TongsPose.grippedAnvil(player))) continue;
            Layout layout = layout(player, pos, tickProgress);
            state.tongsTip.set(layout.tip());
            Vec3d hold = gripHold(player, pos, tickProgress);
            state.tongsHold.set((float) (hold.x - pos.getX()), (float) (hold.y - pos.getY()), (float) (hold.z - pos.getZ()));
            // the piece lies across the anvil, its near end in the jaws, the rest toward the smith's main hand
            state.gripped = true;
            state.gripMatrix.set(grippedPiece(state.item, state.tongsTip, -layout.ox(), -layout.oz(), layout.tx(), layout.tz()));
            GRIPPED.put(pos.toImmutable(), new Matrix4f(state.gripMatrix));
            if (player == MinecraftClient.getInstance().player) ownGripEnd = hold;
            this.itemModelManager.clearAndUpdate(state.tongs, closed(player.getOffHandStack()), ItemDisplayContext.NONE, world, player, 0);
            return;
        }
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (state.item.isEmpty()) return;
        if (!state.tongs.isEmpty()) renderTongs(matrices, queue, state.tongs, state.tongsTip, state.tongsHold, state.itemLight);

        matrices.push();
        if (state.gripped) {
            matrices.multiplyPositionMatrix(state.gripMatrix);
        } else {
            placePiece(matrices, state);
        }

        // a cold stack shows each piece, laid a little higher and turned a little more than the one below
        for (int i = 0; i < state.count; i++) {
            matrices.push();
            matrices.translate(0f, 0f, -0.07f * i);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(12 * i)));
            state.item.render(matrices, queue, state.itemLight, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }

        matrices.pop();
    }

    /** Where the jaws close on a gripped piece (anvil block space), the way to the smith and across to their off hand. */
    private record Layout(Vector3f tip, float tx, float tz, float ox, float oz) {}

    private static Layout layout(PlayerEntity player, BlockPos pos, float tickProgress) {
        Vec3d feet = player.getLerpedPos(tickProgress);
        float tx = (float) (feet.x - pos.getX() - 0.5), tz = (float) (feet.z - pos.getZ() - 0.5), toward = MathHelper.hypot(tx, tz);
        if (toward < 1.0E-3F) {
            float yaw = player.getYaw(tickProgress) * MathHelper.RADIANS_PER_DEGREE;
            tx = MathHelper.sin(yaw);
            tz = -MathHelper.cos(yaw);
            toward = 1F;
        }
        tx /= toward;
        tz /= toward;
        float side = player.getMainArm() == Arm.RIGHT ? -1F : 1F, ox = tz * side, oz = -tx * side;
        return new Layout(new Vector3f(0.5F + ox * GRIP_ACROSS, PIECE_Y, 0.5F + oz * GRIP_ACROSS), tx, tz, ox, oz);
    }

    /**
     * Where the smith's hand holds their gripping tongs, in the world, HOLD_REACH from the jaws. In your own first person
     * it lies on or near the line of sight through TongsPose.palm, about as deep, so the bare arm shows as it does
     * while heating; otherwise it is also an arm's length from the shoulder, as near their side as allows.
     * Either way the tongs are then tipped HANDLES_UP higher about the jaws, and the hand with them.
     */
    public static Vec3d gripHold(PlayerEntity player, BlockPos pos, float tickProgress) {
        Vector3f jaws = layout(player, pos, tickProgress).tip();
        return gripHold(player, Vec3d.of(pos).add(jaws.x, jaws.y, jaws.z), player.getMainArm().getOpposite(), tickProgress);
    }

    /** As above for tongs whose jaws are at {@code tip} (in the world), held in {@code arm}'s hand. */
    public static Vec3d gripHold(PlayerEntity player, Vec3d tip, Arm arm, float tickProgress) {
        Vec3d along = hold(player, tip, arm, tickProgress).subtract(tip);
        double run = Math.hypot(along.x, along.z), rise = Math.atan2(along.y, run) + Math.toRadians(HANDLES_UP);
        double turn = run < 1.0E-6 ? 0 : HOLD_REACH * Math.cos(rise) / run;
        return tip.add(along.x * turn, HOLD_REACH * Math.sin(rise), along.z * turn);
    }

    private static Vec3d hold(PlayerEntity player, Vec3d tip, Arm arm, float tickProgress) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (player == client.player && client.options.getPerspective().isFirstPerson()) {
            Camera camera = client.gameRenderer.getCamera();
            Vec3d eye = camera.getCameraPos();
            Vector3f palm = TongsPose.palm(arm);
            Vec3d sight = TongsPose.inWorld(camera, palm).subtract(eye).normalize();
            Vec3d toTip = tip.subtract(eye);
            // along the sight line as deep as the heating palm, but no nearer than reach of the jaws allows and no deeper
            // than the line's nearest point to them; then pulled onto the tongs, HOLD_REACH from the jaws
            double along = sight.dotProduct(toTip), room = along * along - toTip.lengthSquared() + HOLD_REACH * HOLD_REACH;
            double depth = Math.min(palm.length(), along);
            if (room >= 0) depth = Math.max(depth, along - Math.sqrt(room));
            Vec3d at = eye.add(sight.multiply(depth));
            return tip.add(at.subtract(tip).normalize().multiply(HOLD_REACH));
        }
        // the circle HOLD_REACH from the jaws and an arm's length from the shoulder, at its point nearest the side hand
        Vec3d shoulder = TongsPose.shoulder(player, arm, tickProgress), across = shoulder.subtract(tip);
        double d = Math.max(1.0E-4, across.length()), reach = TongsPose.ARM_REACH;
        Vec3d n = across.multiply(1 / d);
        if (d >= HOLD_REACH + reach || d <= Math.abs(HOLD_REACH - reach)) return tip.add(n.multiply(HOLD_REACH));
        double a = (HOLD_REACH * HOLD_REACH - reach * reach + d * d) / (2 * d);
        Vec3d centre = tip.add(n.multiply(a));
        Vec3d out = sideHand(player, arm, tickProgress).subtract(centre);
        out = out.subtract(n.multiply(out.dotProduct(n)));
        if (out.lengthSquared() < 1.0E-8) return centre;
        return centre.add(out.normalize().multiply(Math.sqrt(Math.max(0, HOLD_REACH * HOLD_REACH - a * a))));
    }

    /** About where the smith's hand would rest, by their side at the waist. */
    private static Vec3d sideHand(PlayerEntity player, Arm arm, float tickProgress) {
        Vec3d feet = player.getLerpedPos(tickProgress);
        double yaw = Math.toRadians(player.getYaw(tickProgress));
        double side = arm == Arm.RIGHT ? 1 : -1;
        return new Vec3d(feet.x - Math.sin(yaw) * HAND_FORWARD - Math.cos(yaw) * HAND_SIDE * side, feet.y + HAND_UP,
            feet.z + Math.cos(yaw) * HAND_FORWARD - Math.sin(yaw) * HAND_SIDE * side);
    }

    /** Tongs closed on a piece: the holding model (any container picks it), with nothing drawn in it. */
    public static ItemStack closed(ItemStack tongs) {
        ItemStack closed = tongs.copy();
        closed.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(List.of()));
        return closed;
    }

    /**
     * A gripped piece flat on the anvil, an end at {@code tip} and its long axis running on along (awayX, awayZ): the
     * matrix to draw its render state with. Of its two ends it takes the one that leaves a curved piece bulging away
     * from the smith (toward (smithX, smithZ)), its hollow side toward them; a straight piece by its down-left end.
     */
    public static Matrix4f grippedPiece(ItemRenderState item, Vector3f tip, float awayX, float awayZ, float smithX, float smithZ) {
        Vector3f[] ends = TongsGrip.endPoints(item);
        Vector3f middle = TongsGrip.centroid(item);
        Matrix4f best = null;
        float bestToward = 0F;
        for (int i = 0; i < 2; i++) {
            Vector3f near = ends[i], axis = new Vector3f(ends[1 - i]).sub(near);
            // laid flat (x stays, y runs to +z), the axis lies along (axis.x, axis.y); turn it onto (awayX, awayZ)
            float from = axis.lengthSquared() < 1.0E-6F ? 0F : (float) Math.atan2(-axis.y, axis.x);
            float to = (float) Math.atan2(-awayZ, awayX);
            Matrix4f m = new Matrix4f().translate(tip).rotateY(to - from).scale(PIECE_SCALE).rotateX((float) Math.PI / 2)
                .translate(-near.x, -near.y, -near.z);
            Vector3f at = m.transformPosition(new Vector3f(middle)).sub(tip);
            float toward = at.x * smithX + at.z * smithZ;
            if (best == null || toward < bestToward - 0.01F) {
                best = m;
                bestToward = toward;
            }
        }
        return best;
    }

    /** Where a gripped piece on this anvil is drawn, or null when nobody grips one there. */
    public static @Nullable Matrix4f grippedPiece(BlockPos pos) {
        return GRIPPED.get(pos);
    }

    /** The piece's place, size and turn on the anvil (the bottom piece of a cold stack). */
    private static void placePiece(MatrixStack matrices, State state) {
        placePiece(matrices, state.facing, state.blockItem);
    }

    /** The piece's place, size and turn on an anvil facing {@code facing}, in its block space. */
    public static void placePiece(MatrixStack matrices, Direction facing, boolean blockItem) {
        matrices.translate(0.5f, 1.025f, 0.5f);
        matrices.scale(0.75f, 0.75f, 0.75f);

        matrices.multiply(RotationAxis.POSITIVE_X.rotation((float) Math.toRadians(90)));

        if (blockItem) {
            switch (facing) {
                case NORTH -> matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(270)));
                case EAST -> matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(180)));
                case SOUTH -> matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(90)));
                case WEST -> matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(0)));
                default -> {}
            }
        } else {
            switch (facing) {
                case NORTH -> matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(225)));
                case EAST -> matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(135)));
                case SOUTH -> matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(45)));
                case WEST -> matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.toRadians(315)));
                default -> {}
            }
        }
    }

    /** Tongs with their jaws at {@code tip} running straight to the hand's hold at {@code hold} (block space). */
    public static void renderTongs(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemRenderState tongs, Vector3f tip, Vector3f hold, int light) {
        Vector3f d = new Vector3f(hold).sub(tip);
        matrices.push();
        matrices.translate(tip.x, tip.y, tip.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(-d.z, d.x)));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)))));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(ROLL));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-TONGS_SPRITE_ANGLE));
        matrices.scale(TONGS_SCALE, TONGS_SCALE, TONGS_SCALE);
        matrices.translate(-TIP_X, -TIP_Y, 0F);
        tongs.render(matrices, queue, light, OverlayTexture.DEFAULT_UV, 0);
        matrices.pop();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemRenderState item = new ItemRenderState();
        public final ItemRenderState tongs = new ItemRenderState();
        public final Vector3f tongsTip = new Vector3f(), tongsHold = new Vector3f();
        public final Matrix4f gripMatrix = new Matrix4f();
        public boolean gripped;
        public Direction facing = Direction.NORTH;
        public boolean blockItem;
        public int count = 1;
        public int itemLight;
    }
}
