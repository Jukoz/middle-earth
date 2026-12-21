package net.sevenstars.middleearth.features.smithing.block.forge;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleVesselRenderer;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilEntityRenderer;
import net.sevenstars.middleearth.features.smithing.client.TongsPose;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws a forge's set-down pieces lying in the fire, and while a smith holds a piece in it (ForgeHold) their tongs
 * with the jaws fixed at the forge's hold point, running up to their hand however they look about, as on an anvil.
 */
public class ForgeRenderer<T extends BlockEntity & ForgeStation> implements BlockEntityRenderer<T, ForgeRenderer.State> {
    private static final int MAX_PIECES = 5;
    private final ItemModelManager itemModelManager;
    private final net.minecraft.client.texture.SpriteHolder sprites;

    public ForgeRenderer(BlockEntityRendererFactory.Context context) {
        this.itemModelManager = context.itemModelManager();
        this.sprites = context.spriteHolder();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(T forge, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(forge, state, tickProgress, cameraPos, crumblingOverlay);
        World world = forge.getWorld();
        BlockPos pos = forge.getPos();
        state.light = world == null ? 0xF000F0 : WorldRenderer.getLightmapCoordinates(world, pos.up());
        HeatBed bed = forge.bed();
        net.sevenstars.middleearth.features.smithing.item.CrucibleLoad pot = forge.crucible();
        state.pot = pot != null;
        state.potAt.set(forge.crucibleAt().toVector3f());
        state.potScale = forge.crucibleScale();
        state.look = pot == null || world == null ? CrucibleVesselRenderer.Look.NONE : CrucibleVesselRenderer.Look.of(pot, world.getTime());
        state.count = Math.min(MAX_PIECES, bed.size());
        state.scale = forge.pieceScale();
        for (int i = 0; i < state.count; i++) {
            itemModelManager.clearAndUpdate(state.pieces[i], bed.get(i), ItemDisplayContext.FIXED, world, null, i);
            state.places[i].set(forge.piecePlace(i).toVector3f());
            state.yaws[i] = forge.pieceYaw(i);
        }
        state.tongs.clear();
        state.held.clear();
        grille(forge, state, world);
    }

    // a cooking grille over a coal forge's coals and the food on it; it meets a partner's grille as one grate
    private void grille(T forge, State state, @Nullable World world) {
        net.sevenstars.middleearth.features.cooking.hearth.HearthGrille grille =
            forge instanceof net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlockEntity coal ? coal.grille() : null;
        state.grille = null;
        state.cookPot = null;
        if (forge instanceof net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlockEntity coal && coal.pot() != null && coal.potKind() != null) {
            state.cookPot = coal.potKind().block().getDefaultState()
                .with(net.sevenstars.middleearth.features.cooking.pot.CookingPotBlock.PLACE, net.sevenstars.middleearth.features.cooking.pot.CookingPotBlock.Place.STAND);
            state.potLift = coal.potLift();
            net.sevenstars.middleearth.features.cooking.pot.PotContents.update(state.potLook, coal.pot(), coal.potKind(), coal.potLift(),
                itemModelManager, world, 0, (int) forge.getPos().asLong());
        }
        if (grille == null) return;
        net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock.Side joined =
            forge.getCachedState().getOrEmpty(net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock.JOINED)
                .orElse(net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock.Side.NONE);
        if (joined.side != null && !(world != null && world.getBlockEntity(forge.getPos().offset(joined.side))
            instanceof net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlockEntity partner && partner.grille() != null)) {
            joined = net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock.Side.NONE;
        }
        state.grille = net.sevenstars.middleearth.features.cooking.CookingBlocks.HEARTH_GRILLE.getDefaultState()
            .with(net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock.JOINED, joined);
        for (int i = 0; i < state.food.length; i++) {
            itemModelManager.clearAndUpdate(state.food[i], grille.get(i), ItemDisplayContext.FIXED, world, null, 100 + i);
        }
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (state.pot) {
            matrices.push();
            matrices.translate(state.potAt.x, state.potAt.y, state.potAt.z);
            matrices.scale(state.potScale, state.potScale, state.potScale);
            CrucibleVesselRenderer.pot(matrices, queue, state.light);
            CrucibleVesselRenderer.load(matrices, queue, sprites, state.look, state.light);
            matrices.pop();
        }
        for (int i = 0; i < state.count; i++) {
            if (state.pieces[i].isEmpty()) continue;
            matrices.push();
            matrices.translate(state.places[i].x, state.places[i].y, state.places[i].z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.yaws[i]));
            matrices.scale(state.scale, state.scale, state.scale);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            state.pieces[i].render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
        if (state.cookPot != null) {
            matrices.push();
            matrices.translate(0, state.potLift / 16, 0);
            queue.submitBlockStateModel(matrices, net.minecraft.client.render.RenderLayers.entityCutoutNoCull(net.minecraft.client.texture.SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE),
                MinecraftClient.getInstance().getBlockRenderManager().getModel(state.cookPot), 1F, 1F, 1F, state.light, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
            net.sevenstars.middleearth.features.cooking.pot.PotContents.render(state.potLook, matrices, queue, sprites, state.light);
        }
        if (state.grille != null) {
            queue.submitBlockStateModel(matrices, net.minecraft.client.render.RenderLayers.entityCutoutNoCull(net.minecraft.client.texture.SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE),
                MinecraftClient.getInstance().getBlockRenderManager().getModel(state.grille), 1F, 1F, 1F, state.light, OverlayTexture.DEFAULT_UV, 0);
            for (int i = 0; i < state.food.length; i++) {
                if (state.food[i].isEmpty()) continue;
                Vec3d at = net.sevenstars.middleearth.features.cooking.hearth.HearthGrille.place(i);
                matrices.push();
                matrices.translate(at.x, at.y, at.z);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(net.sevenstars.middleearth.features.cooking.hearth.HearthGrille.yaw(i)));
                matrices.scale(0.4F, 0.4F, 0.4F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
                state.food[i].render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, 0);
                matrices.pop();
            }
        }
        if (state.tongs.isEmpty()) return;
        ShapingAnvilEntityRenderer.renderTongs(matrices, queue, state.tongs, state.tip, state.hold, state.light);
        if (!state.held.isEmpty()) {
            matrices.push();
            matrices.multiplyPositionMatrix(state.heldMatrix);
            state.held.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    public static class State extends BlockEntityRenderState {
        final ItemRenderState[] pieces = new ItemRenderState[MAX_PIECES];
        final Vector3f[] places = new Vector3f[MAX_PIECES];
        final float[] yaws = new float[MAX_PIECES];
        final ItemRenderState tongs = new ItemRenderState(), held = new ItemRenderState();
        final Vector3f tip = new Vector3f(), hold = new Vector3f();
        final Matrix4f heldMatrix = new Matrix4f();
        int count, light;
        float scale;
        boolean pot;
        final Vector3f potAt = new Vector3f();
        float potScale = 1;
        CrucibleVesselRenderer.Look look = CrucibleVesselRenderer.Look.NONE;
        net.minecraft.block.@Nullable BlockState grille;
        net.minecraft.block.@Nullable BlockState cookPot;
        float potLift;
        final net.sevenstars.middleearth.features.cooking.pot.PotContents.Look potLook = new net.sevenstars.middleearth.features.cooking.pot.PotContents.Look();
        final ItemRenderState[] food = new ItemRenderState[net.sevenstars.middleearth.features.cooking.hearth.HearthGrille.SPOTS];

        State() {
            for (int i = 0; i < MAX_PIECES; i++) {
                pieces[i] = new ItemRenderState();
                places[i] = new Vector3f();
            }
            for (int i = 0; i < food.length; i++) food[i] = new ItemRenderState();
        }
    }
}
