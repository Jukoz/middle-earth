package net.sevenstars.middleearth.client.renderer.armor;

import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.model.equipment.CustomHelmetModel;
import net.sevenstars.middleearth.client.model.equipment.head.helmets.HelmetAddonModel;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.SeasonDataComponent;

public class WoodlandCrownRenderer implements ArmorRenderer {
    private final CustomHelmetModel customHelmetModel = new CustomHelmetModel(CustomHelmetModel.getTexturedModelData().createModel());
    private HelmetAddonModel helmetAddonModel;

    public WoodlandCrownRenderer(HelmetAddonModel helmetModel) {
        this.helmetAddonModel = helmetModel;
    }


    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack, BipedEntityRenderState state, EquipmentSlot slot, int light, BipedEntityModel<BipedEntityRenderState> contextModel) {
        boolean dyeable = false;

        if (slot == EquipmentSlot.HEAD) {
            customHelmetModel.setVisible(false);
            customHelmetModel.head.visible = true;
            customHelmetModel.hat.visible = true;
            customHelmetModel.body.visible = true;
            customHelmetModel.leftArm.visible = true;
            customHelmetModel.rightArm.visible = true;

            if(stack.isIn(ItemTags.DYEABLE)) {
                dyeable = true;
            }

            SeasonDataComponent biomeDataComponent = stack.getComponents().get(DataComponentTypesME.SEASON_DATA);
            SeasonDataComponent.Season season = null;
            if(biomeDataComponent != null) season = biomeDataComponent.season();

            String texture = "textures/models/armor/woodland_realm_crown";

            if(season != null) {
                if(season.equals(SeasonDataComponent.Season.SPRING)) {
                    texture += "_spring";
                } else if(season.equals(SeasonDataComponent.Season.SUMMER)) {
                    texture += "_summer";
                } else if(season.equals(SeasonDataComponent.Season.AUTUMN)) {
                    texture += "_autumn";
                } else if(season.equals(SeasonDataComponent.Season.WINTER)) {
                    texture += "_winter";
                }
            }

            texture += ".png";

            CustomArmorRenderer.renderArmor(matrices, queue, light, stack, customHelmetModel, state, contextModel, Identifier.of(MiddleEarth.MOD_ID, texture), dyeable);
            if (this.helmetAddonModel != null) {
                this.helmetAddonModel.setVisible(false);
                this.helmetAddonModel.head.visible = true;
                CustomArmorRenderer.renderArmor(matrices, queue, light, stack, this.helmetAddonModel, state, contextModel, Identifier.of(MiddleEarth.MOD_ID, texture.replaceAll(".png", "_addition.png")), dyeable);
            }

            HelmetAttachmentRenderer.renderOnHelmet(matrices, queue, stack, state, light, contextModel);
        }
    }
}
