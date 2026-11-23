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
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The piece held in the tongs, drawn at the very tip of the closed jaws over the tongs' own sprite. It is drawn through
 * its own item model in the fixed context, so hot metal still glows; a ring keeps its small model, anything else is
 * drawn larger so an ingot reads at a glance.
 */
@Environment(EnvType.CLIENT)
public class TongsPieceModelRenderer implements SpecialModelRenderer<TongsPieceModelRenderer.Piece> {
    // the jaws' tip on the 16px sprite (x 14, y 1.5 from the top), in model units
    private static final float TIP_X = 14F / 16, TIP_Y = 1 - 1.5F / 16, RING_SCALE = 0.35F, PIECE_SCALE = 0.6F;

    public record Piece(ItemRenderState state, float scale) {
    }

    @Override
    public void render(@Nullable Piece piece, ItemDisplayContext displayContext, MatrixStack matrices, OrderedRenderCommandQueue queue,
                       int light, int overlay, boolean glint, int outlineColor) {
        if (piece == null || piece.state.isEmpty()) {
            return;
        }
        matrices.push();
        matrices.translate(TIP_X, TIP_Y, 0.5F);
        // the fixed context turns items to face the frame; turn it back to face like the tongs
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
        matrices.scale(piece.scale, piece.scale, piece.scale);
        piece.state.render(matrices, queue, light, overlay, outlineColor);
        matrices.pop();
    }

    @Override
    public void collectVertices(Consumer<Vector3fc> consumer) {
        float r = PIECE_SCALE / 2;
        consumer.accept(new Vector3f(TIP_X - r, TIP_Y - r, 0.5F - r));
        consumer.accept(new Vector3f(TIP_X + r, TIP_Y + r, 0.5F + r));
    }

    @Override
    public @Nullable Piece getData(ItemStack tongs) {
        ItemStack piece = RefineryTongsItem.held(tongs);
        if (piece.isEmpty() || piece.getItem() instanceof RefineryTongsItem) {
            return null;
        }
        ItemRenderState state = new ItemRenderState();
        MinecraftClient.getInstance().getItemModelManager().clearAndUpdate(state, piece, ItemDisplayContext.FIXED, null, null, 0);
        return new Piece(state, piece.isOf(ToolItemsME.RING) ? RING_SCALE : PIECE_SCALE);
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
