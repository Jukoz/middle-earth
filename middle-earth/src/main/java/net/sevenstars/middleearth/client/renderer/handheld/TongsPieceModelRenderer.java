package net.sevenstars.middleearth.client.renderer.handheld;

import java.util.function.Consumer;

import com.mojang.serialization.MapCodec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.features.smithing.client.TongsGrip;
import net.sevenstars.middleearth.features.smithing.client.TongsHolds;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import net.sevenstars.middleearth.item.DataComponentTypesME;

/**
 * The piece held in the tongs, its TongsGrip spot (the edge the anvil's tongs also take) in the middle of the closed
 * jaws, so the jaws close on its edge and the rest of it stands out past them. It is drawn through
 * its own item model in the fixed context, so hot metal still glows; it is drawn at the tongs' own pixel size, so the two
 * never mix pixel sizes. Out of the inventory a piece with a TongsHolds entry sits as that says instead.
 */
@Environment(EnvType.CLIENT)
public class TongsPieceModelRenderer implements SpecialModelRenderer<TongsPieceModelRenderer.Piece> {
    // the middle of the jaws' loop on the 16px sprite (x 12.5, y 3.5 from the top), in model units
    private static final float TIP_X = 12.5F / 16, TIP_Y = 1 - 3.5F / 16, RING_SCALE = 1F, PIECE_SCALE = 1F;

    // in the world the piece sits a little off the tongs' line; in the inventory it sits square on the pixel grid, just
    // in front of the tongs and behind their front jaw (the tongs' "_jaw" model)
    private static final float SKEW = 10F, GUI_FRONT = 1.1F / 16;
    // out of the inventory the piece is also turned ROLL about the tongs' length (the sprite's diagonal through the jaw
    // tips), so its faces stand off the jaws' instead of fighting them
    private static final float ROLL = 10F, LENGTH_X = 0.70710677F, LENGTH_Y = 0.70710677F;

    public record Piece(ItemRenderState state, float scale, Vector3f grip, Vector3f guiGrip, float turn, float roll, float along,
                        float spin, Vector3f line, float guiTurn, float guiMoveX, float guiMoveY) {
        /** A point drawn by the piece's own render state, in the tongs' model space (in the world). */
        public Vector3f inTongs(Vector3f point) {
            return point.sub(grip).rotateAxis((float) Math.toRadians(spin), line.x, line.y, line.z).mul(scale)
                .rotateY((float) Math.PI).rotateZ((float) Math.toRadians(turn))
                .rotateAxis((float) Math.toRadians(roll), LENGTH_X, LENGTH_Y, 0F)
                .add(TIP_X + along / 16 * LENGTH_X, TIP_Y + along / 16 * LENGTH_Y, 0.5F);
        }
    }

    @Override
    public void render(@Nullable Piece piece, ItemDisplayContext displayContext, MatrixStack matrices, OrderedRenderCommandQueue queue,
                       int light, int overlay, boolean glint, int outlineColor) {
        if (piece == null || piece.state.isEmpty()) {
            return;
        }
        matrices.push();
        boolean gui = displayContext == ItemDisplayContext.GUI;
        matrices.translate(TIP_X, TIP_Y, gui ? 0.5F + GUI_FRONT : 0.5F);
        if (gui) {
            // the slot icon's own nudge: slid in sprite pixels (y down), then turned clockwise about the jaw tips
            matrices.translate(piece.guiMoveX / 16, -piece.guiMoveY / 16, 0F);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-piece.guiTurn));
        }
        if (!gui) {
            matrices.translate(piece.along / 16 * LENGTH_X, piece.along / 16 * LENGTH_Y, 0F);
            matrices.multiply(new Quaternionf().rotationAxis((float) Math.toRadians(piece.roll), LENGTH_X, LENGTH_Y, 0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(piece.turn));
        }
        // the fixed context turns items to face the frame; turn it back to face like the tongs
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
        matrices.scale(piece.scale, piece.scale, piece.scale);
        Vector3f grip = gui ? piece.guiGrip : piece.grip;
        if (!gui && piece.spin != 0F) {
            matrices.multiply(new Quaternionf().rotationAxis((float) Math.toRadians(piece.spin), piece.line.x, piece.line.y, piece.line.z));
        }
        matrices.translate(-grip.x, -grip.y, -grip.z);
        piece.state.render(matrices, queue, light, overlay, outlineColor);
        matrices.pop();
    }

    @Override
    public void collectVertices(Consumer<Vector3fc> consumer) {
        float r = PIECE_SCALE;
        consumer.accept(new Vector3f(TIP_X - r, TIP_Y - r, 0.5F - r));
        consumer.accept(new Vector3f(TIP_X + r, TIP_Y + r, 0.5F + r));
    }

    @Override
    public @Nullable Piece getData(ItemStack tongs) {
        return of(tongs);
    }

    public static @Nullable Piece of(ItemStack tongs) {
        ItemStack piece = RefineryTongsItem.held(tongs);
        if (piece.isEmpty() || piece.getItem() instanceof RefineryTongsItem) {
            return null;
        }
        ItemRenderState state = new ItemRenderState();
        MinecraftClient.getInstance().getItemModelManager().clearAndUpdate(state, piece, ItemDisplayContext.FIXED, null, null, 0);
        Vector3f usual = TongsGrip.point(state);
        // an unfinished piece is drawn as the part it is becoming (ShapingTargetItemModel), so it is held as that part
        var progress = piece.get(DataComponentTypesME.SHAPING_PROGRESS);
        TongsHolds.Hold hold = TongsHolds.get(progress != null && !progress.target().isEmpty() ? progress.target().getItem() : piece.getItem());
        float scale = piece.isOf(ToolItemsME.RING) ? RING_SCALE : PIECE_SCALE;
        if (hold == null) return new Piece(state, scale, usual, usual, SKEW, ROLL, 0F, 0F, new Vector3f(1F, 0F, 0F), 0F, 0F, 0F);
        return new Piece(state, scale, TongsGrip.at(state, hold.gripX() / 16, 1 - hold.gripY() / 16), usual, hold.turn(), hold.roll(), hold.along(),
            hold.spin(), hold.line(), hold.guiTurn(), hold.guiMoveX(), hold.guiMoveY());
    }

    @Environment(EnvType.CLIENT)
    public record Unbaked() implements SpecialModelRenderer.Unbaked {
        public static final Unbaked INSTANCE = new Unbaked();
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(INSTANCE);

        @Override
        public MapCodec<Unbaked> getCodec() {
            return CODEC;
        }

        @Override
        public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakeContext context) {
            return new TongsPieceModelRenderer();
        }
    }
}
