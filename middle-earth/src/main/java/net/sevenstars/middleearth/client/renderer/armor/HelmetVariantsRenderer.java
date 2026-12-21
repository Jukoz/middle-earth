package net.sevenstars.middleearth.client.renderer.armor;

import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.model.equipment.CustomHelmetModel;
import net.sevenstars.middleearth.client.model.equipment.head.helmets.HelmetAddonModel;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.ArmorVariantDataComponent;
import net.sevenstars.middleearth.item.dataComponents.HelmetAttachmentDataComponent;
import net.sevenstars.middleearth.item.utils.armor.ArmorModelsME;
import net.sevenstars.middleearth.item.utils.armor.DyeablePiecesME;

public class HelmetVariantsRenderer implements ArmorRenderer {
    private final CustomHelmetModel customHelmetModel = new CustomHelmetModel(CustomHelmetModel.getTexturedModelData().createModel());
    private HelmetAddonModel helmetAddonModel;

    public HelmetVariantsRenderer(HelmetAddonModel helmetModel) {
        this.helmetAddonModel = helmetModel;
    }


    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack, BipedEntityRenderState state,
                       EquipmentSlot slot, int light, BipedEntityModel<BipedEntityRenderState> contextModel) {
        if (slot != EquipmentSlot.HEAD) return;

        boolean dyeable = stack.isIn(ItemTags.DYEABLE);
        customHelmetModel.setVisible(false);
        customHelmetModel.head.visible = true;
        customHelmetModel.hat.visible = true;
        customHelmetModel.body.visible = true;
        customHelmetModel.leftArm.visible = true;
        customHelmetModel.rightArm.visible = true;

        ArmorVariantDataComponent armorVariantDataComponent = stack.getComponents().get(DataComponentTypesME.ARMOR_VARIANT_DATA);
        int variant = 0;
        if(armorVariantDataComponent != null) variant = armorVariantDataComponent.id();
        String texture = ArmorTextureIds.armorPath(stack.getItem());

        CustomArmorRenderer.renderArmor(matrices, queue, light, stack, customHelmetModel, state, contextModel, ArmorTextureIds.id(texture), dyeable);
        if (this.helmetAddonModel != null) {
            this.helmetAddonModel.setVisible(false);
            this.helmetAddonModel.head.visible = true;

            if(texture.contains("_helmet.png")){
                if(variant > 0) {
                    String newTex = ArmorTextureIds.replaceAll(texture, "_helmet.png", "_addition_" + variant + ".png");
                    CustomArmorRenderer.renderArmor(matrices, queue, light, stack, this.helmetAddonModel, state, contextModel,
                            ArmorTextureIds.id(newTex), dyeable);
                } else {
                    CustomArmorRenderer.renderArmor(matrices, queue, light, stack, this.helmetAddonModel, state, contextModel,
                            ArmorTextureIds.id(ArmorTextureIds.replaceAll(texture, "_helmet.png", "_addition.png")), dyeable);
                }
            } else {
                CustomArmorRenderer.renderArmor(matrices, queue, light, stack, this.helmetAddonModel, state, contextModel,
                        ArmorTextureIds.id(ArmorTextureIds.replaceAll(texture, ".png", "_addition.png")), dyeable);
            }
        }

        HelmetAttachmentDataComponent hoodDataComponent = stack.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);

        if(hoodDataComponent != null) {
            Identifier textureHelmetAttachment;
            HelmetAddonModel helmetAttachmentModel;
            if (hoodDataComponent.down()){
                textureHelmetAttachment = ArmorTextureIds.id("textures/models/helmet_attachment/" + hoodDataComponent.helmetAttachment().getName().toLowerCase(java.util.Locale.ROOT) + "_down.png");
                helmetAttachmentModel = ArmorModelsME.CustomHelmetAttachmentPairedModels.valueOf(hoodDataComponent.helmetAttachment().getName().toUpperCase(java.util.Locale.ROOT)).getModel().getArmoredDownModel();
            } else {
                textureHelmetAttachment = ArmorTextureIds.id("textures/models/helmet_attachment/" + hoodDataComponent.helmetAttachment().getName().toLowerCase(java.util.Locale.ROOT) + ".png");
                helmetAttachmentModel = ArmorModelsME.CustomHelmetAttachmentPairedModels.valueOf(hoodDataComponent.helmetAttachment().getName().toUpperCase(java.util.Locale.ROOT)).getModel().getArmoredModel();
            }
            helmetAttachmentModel.setVisible(false);
            helmetAttachmentModel.head.visible = true;
            helmetAttachmentModel.hat.visible = true;
            if (DyeablePiecesME.dyeableHelmetAttachments.containsKey(hoodDataComponent.getHelmetAttachment())) {
                HelmetAttachmentRenderer.renderDyeableHelmetAttachment(matrices, queue, light, stack, helmetAttachmentModel, state, contextModel, textureHelmetAttachment, true);
                if (DyeablePiecesME.dyeableHelmetAttachments.get(hoodDataComponent.helmetAttachment())){
                    CustomArmorRenderer.renderTranslucentPiece(matrices, queue, light, stack, helmetAttachmentModel, state, contextModel,
                            ArmorTextureIds.id(ArmorTextureIds.replaceAll(textureHelmetAttachment.getPath(), ".png", "_overlay.png")));
                }
            } else {
                CustomArmorRenderer.renderTranslucentPiece(matrices, queue, light, stack, helmetAttachmentModel, state, contextModel, textureHelmetAttachment);
            }
        }

    }
}
