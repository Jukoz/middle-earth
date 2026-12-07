package net.sevenstars.middleearth.client.renderer.armor;

import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.registry.tag.ItemTags;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.renderer.ArmedEntityRenderStateAccess;
import net.sevenstars.middleearth.client.renderer.light.HeldFlames;
import net.sevenstars.middleearth.client.model.equipment.CustomHelmetModel;
import net.sevenstars.middleearth.client.model.equipment.head.helmets.HelmetAddonModel;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.HelmetAttachmentDataComponent;
import net.sevenstars.middleearth.item.utils.armor.ArmorModelsME;
import net.sevenstars.middleearth.item.utils.armor.DyeablePiecesME;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class HelmetArmorRenderer implements ArmorRenderer {

    private final CustomHelmetModel customHelmetModel = new CustomHelmetModel(CustomHelmetModel.getTexturedModelData().createModel());
    private HelmetAddonModel helmetAddonModel;

    public HelmetArmorRenderer() {
    }

    public HelmetArmorRenderer(HelmetAddonModel helmetModel) {
        this.helmetAddonModel = helmetModel;
    }


    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack,
                       BipedEntityRenderState state, EquipmentSlot slot, int light,
                       BipedEntityModel<BipedEntityRenderState> contextModel) {
        if (slot != EquipmentSlot.HEAD) return;

        boolean dyeable = stack.isIn(ItemTags.DYEABLE);
        customHelmetModel.setVisible(false);
        customHelmetModel.head.visible = true;
        customHelmetModel.hat.visible = true;
        customHelmetModel.body.visible = true;
        customHelmetModel.leftArm.visible = true;
        customHelmetModel.rightArm.visible = true;

        String texture = "textures/models/armor/" + Registries.ITEM.getId(stack.getItem()).getPath() + ".png";
        CustomArmorRenderer.renderArmor(matrices, queue, light, stack, customHelmetModel, state, contextModel,
                Identifier.of(MiddleEarth.MOD_ID, texture), dyeable);

        if (this.helmetAddonModel != null) {
            this.helmetAddonModel.setVisible(false);
            this.helmetAddonModel.head.visible = true;

            if (texture.contains("_helmet.png")) {
                CustomArmorRenderer.renderArmor(matrices, queue, light, stack, this.helmetAddonModel, state, contextModel,
                        Identifier.of(MiddleEarth.MOD_ID, texture.replaceAll("_helmet.png", "_addition.png")), dyeable);
            } else if (texture.contains("glass") || texture.contains("monocle")) {
                CustomArmorRenderer.renderTranslucentPiece(matrices, queue, light, stack, this.helmetAddonModel, state, contextModel,
                        Identifier.of(MiddleEarth.MOD_ID, texture.replaceAll(".png", "_addition.png")));
            } else {
                CustomArmorRenderer.renderArmor(matrices, queue, light, stack, this.helmetAddonModel, state, contextModel,
                        Identifier.of(MiddleEarth.MOD_ID, texture.replaceAll(".png", "_addition.png")), dyeable);
            }
        }

        if (contextModel != null && HeldFlames.hasWornFlames(stack)) {
            ItemStack worn = state instanceof ArmedEntityRenderStateAccess access && !access.getHeadStackItself().isEmpty()
                ? access.getHeadStackItself() : stack;
            matrices.push();
            contextModel.head.applyTransform(matrices);
            HeldFlames.noteWorn(worn, matrices.peek().getPositionMatrix(), state.x, state.y, state.z);
            matrices.pop();
        }

        HelmetAttachmentDataComponent hoodDataComponent = stack.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);
        if (hoodDataComponent == null) return;

        String name = hoodDataComponent.helmetAttachment().getName();
        var paired = ArmorModelsME.CustomHelmetAttachmentPairedModels.valueOf(name.toUpperCase()).getModel();

        Identifier textureHelmetAttachment;
        HelmetAddonModel helmetAttachmentModel;
        if (hoodDataComponent.down()) {
            textureHelmetAttachment = Identifier.of(MiddleEarth.MOD_ID, "textures/models/helmet_attachment/" + name.toLowerCase() + "_down.png");
            helmetAttachmentModel = paired.getArmoredDownModel();
        } else {
            textureHelmetAttachment = Identifier.of(MiddleEarth.MOD_ID, "textures/models/helmet_attachment/" + name.toLowerCase() + ".png");
            helmetAttachmentModel = paired.getArmoredModel();
        }

        helmetAttachmentModel.setVisible(false);
        helmetAttachmentModel.head.visible = true;
        helmetAttachmentModel.hat.visible = true;

        if (DyeablePiecesME.dyeableHelmetAttachments.containsKey(hoodDataComponent.getHelmetAttachment())) {
            HelmetAttachmentRenderer.renderDyeableHelmetAttachment(matrices, queue, light, stack, helmetAttachmentModel, state, contextModel, textureHelmetAttachment, true);
            if (DyeablePiecesME.dyeableHelmetAttachments.get(hoodDataComponent.helmetAttachment())) {
                CustomArmorRenderer.renderTranslucentPiece(matrices, queue, light, stack, helmetAttachmentModel, state, contextModel,
                        Identifier.of(MiddleEarth.MOD_ID, textureHelmetAttachment.getPath().replaceAll(".png", "_overlay.png")));
            }
        } else {
            CustomArmorRenderer.renderTranslucentPiece(matrices, queue, light, stack, helmetAttachmentModel, state, contextModel, textureHelmetAttachment);
        }
    }
}
