package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.state.OutlineRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

import java.util.List;

/** Swaps a Foundry block's outline for the outline of the section looked at, which may run over several blocks. Boxes
 *  turned off the grid (the gears) are drawn as their true turned edges, in the vanilla outline's colour and width. */
@Environment(EnvType.CLIENT)
public final class CrucibleOutline {
    private CrucibleOutline() {}

    // this frame's turned boxes and their colour, from the extraction to the draw
    private static List<Vec3d[]> turned = List.of();
    private static int color;

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(CrucibleOutline::draw);
        WorldRenderEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> {
            turned = List.of();
            OutlineRenderState outline = context.worldState().outlineRenderState;
            if (outline == null || !(hit instanceof BlockHitResult block)) return;
            BlockState state = context.world().getBlockState(block.getBlockPos());
            CrucibleBlockEntity foundry = CrucibleBlock.hearthOf(context.world(), block.getBlockPos(), state);
            if (foundry == null) return;
            Entity viewer = MinecraftClient.getInstance().getCameraEntity();
            if (viewer == null) return;
            float delta = context.tickCounter().getTickProgress(false), t = foundry.phaseTick() + (foundry.busy() ? delta : 0);
            CrucibleSection section = CrucibleSection.at(foundry, viewer, t, delta);
            if (section == null) {
                context.worldState().outlineRenderState = null; // between the parts: nothing there
                return;
            }
            turned = section.turned(foundry, t);
            color = outline.highContrast() ? ColorHelper.withAlpha(102, -11010079) : ColorHelper.withAlpha(102, 0);
            context.worldState().outlineRenderState = new OutlineRenderState(outline.pos(), outline.isTranslucent(), outline.highContrast(),
                section.outline(foundry, outline.pos(), t));
        });
    }

    private static void draw(WorldRenderContext context) {
        List<Vec3d[]> boxes = turned;
        turned = List.of();
        if (boxes.isEmpty() || context.matrices() == null || context.consumers() == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.lines());
        MatrixStack.Entry entry = context.matrices().peek();
        float width = client.getWindow().getMinimumLineWidth();
        for (Vec3d[] c : boxes) {
            for (int k = 0; k < 8; k++) {
                for (int bit = 1; bit < 8; bit <<= 1) {
                    if ((k & bit) != 0) continue;
                    Vec3d a = c[k].subtract(cam), b = c[k | bit].subtract(cam);
                    Vector3f n = new Vector3f((float) (b.x - a.x), (float) (b.y - a.y), (float) (b.z - a.z)).normalize();
                    buffer.vertex(entry, (float) a.x, (float) a.y, (float) a.z).color(color).normal(entry, n).lineWidth(width);
                    buffer.vertex(entry, (float) b.x, (float) b.y, (float) b.z).color(color).normal(entry, n).lineWidth(width);
                }
            }
        }
    }
}
