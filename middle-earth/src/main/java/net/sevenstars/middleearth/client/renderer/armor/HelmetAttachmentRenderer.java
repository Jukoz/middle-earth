package net.sevenstars.middleearth.client.renderer.armor;

import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.component.type.DyedColorComponent;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.model.equipment.head.helmets.HelmetAddonModel;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.HelmetAttachmentDataComponent;
import net.sevenstars.middleearth.item.utils.armor.ArmorModelsME;
import net.sevenstars.middleearth.item.utils.armor.DyeablePiecesME;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentModelsME;

public class HelmetAttachmentRenderer implements ArmorRenderer {

    public HelmetAttachmentRenderer() {
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack, BipedEntityRenderState state, EquipmentSlot slot,
                       int light, BipedEntityModel<BipedEntityRenderState> contextModel) {
        if (slot != EquipmentSlot.HEAD) return;

        HelmetAttachmentDataComponent data = stack.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);
        if (data == null) return;

        HelmetAttachmentModelsME models = ArmorModelsME.CustomHelmetAttachmentPairedModels.of(data.helmetAttachment()).getModel();
        renderHood(matrices, queue, stack, state, light, contextModel, data, data.down() ? models.getUnarmoredDownModel() : models.getUnarmoredModel(),
                DyedColorComponent.getColor(stack, DyedColorComponent.DEFAULT_COLOR));
    }

    static void renderOnHelmet(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack, BipedEntityRenderState state,
                               int light, BipedEntityModel<BipedEntityRenderState> contextModel) {
        HelmetAttachmentDataComponent data = stack.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);
        if (data == null) return;

        HelmetAttachmentModelsME models = ArmorModelsME.CustomHelmetAttachmentPairedModels.of(data.helmetAttachment()).getModel();
        renderHood(matrices, queue, stack, state, light, contextModel, data, data.down() ? models.getArmoredDownModel() : models.getArmoredModel(),
                HelmetAttachmentDataComponent.getColor(stack, DyedColorComponent.DEFAULT_COLOR));
    }

    private static void renderHood(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack, BipedEntityRenderState state, int light,
                                   BipedEntityModel<BipedEntityRenderState> contextModel, HelmetAttachmentDataComponent data, HelmetAddonModel model, int color) {
        String texture = "textures/models/helmet_attachment/" + data.helmetAttachment().getName() + (data.down() ? "_down" : "");
        Identifier textureId = Identifier.of(MiddleEarth.MOD_ID, texture + ".png");

        model.setVisible(false);
        model.head.visible = true;
        model.hat.visible = true;

        if (DyeablePiecesME.dyeableHelmetAttachments.containsKey(data.helmetAttachment())) {
            CustomArmorRenderer.submit(matrices, queue, light, stack, model, state, contextModel, RenderLayers.armorCutoutNoCull(textureId), color, 0);
            if (DyeablePiecesME.dyeableHelmetAttachments.get(data.helmetAttachment())) {
                CustomArmorRenderer.renderTranslucentPiece(matrices, queue, light, stack, model, state, contextModel,
                        Identifier.of(MiddleEarth.MOD_ID, texture + "_overlay.png"));
            }
        } else {
            CustomArmorRenderer.renderTranslucentPiece(matrices, queue, light, stack, model, state, contextModel, textureId);
        }
    }
}
