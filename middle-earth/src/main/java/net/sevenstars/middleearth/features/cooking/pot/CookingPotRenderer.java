package net.sevenstars.middleearth.features.cooking.pot;

import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.SpriteHolder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** A placed crockpot's liquid and floating ingredients; the pot itself is its block model. */
public class CookingPotRenderer implements BlockEntityRenderer<CookingPotBlockEntity, CookingPotRenderer.State> {
    private final ItemModelManager itemModelManager;
    private final SpriteHolder sprites;

    public CookingPotRenderer(BlockEntityRendererFactory.Context context) {
        itemModelManager = context.itemModelManager();
        sprites = context.spriteHolder();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(CookingPotBlockEntity pot, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(pot, state, tickProgress, cameraPos, crumblingOverlay);
        state.light = pot.getWorld() == null ? 0xF000F0 : WorldRenderer.getLightmapCoordinates(pot.getWorld(), pot.getPos());
        PotContents.update(state.look, pot.pot(), pot.potKind(), 0, itemModelManager, pot.getWorld(), tickProgress, (int) pot.getPos().asLong());
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        PotContents.render(state.look, matrices, queue, sprites, state.light);
    }

    public static class State extends BlockEntityRenderState {
        final PotContents.Look look = new PotContents.Look();
        int light;
    }
}
