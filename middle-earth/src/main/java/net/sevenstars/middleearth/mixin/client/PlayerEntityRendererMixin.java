package net.sevenstars.middleearth.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.renderer.ArmedEntityRenderStateAccess;
import net.sevenstars.middleearth.entity.spider.EnwebbedFeatureRenderer;
import net.sevenstars.middleearth.client.renderer.player.AppearanceFeatureRenderer;
import net.sevenstars.middleearth.client.TexturedRenderLayersME;
import net.sevenstars.middleearth.client.appearance.AppearanceClient;
import net.sevenstars.middleearth.entity.appearance.PlayerAppearance;
import net.sevenstars.middleearth.registries.AtlasesME;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin extends LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityRenderState, PlayerEntityModel> {

    public PlayerEntityRendererMixin(EntityRendererFactory.Context ctx, PlayerEntityModel model, float shadowRadius) {
        super(ctx, model, shadowRadius);
    }

    @Inject(at = @At("TAIL"), method = "<init>")
    public <S extends BipedEntityRenderState, M extends BipedEntityModel<S>>
    void PlayerEntityRenderer(EntityRendererFactory.Context ctx, boolean slim, CallbackInfo ci) {
        this.addFeature(new EnwebbedFeatureRenderer<>(this, ctx.getEntityModels(), ctx.getEquipmentRenderer()));
        this.addFeature(new AppearanceFeatureRenderer(this, ctx.getEntityModels()));
    }

    // Vanilla only gives the loaded crossbow pose to minecraft:crossbow, not to its subclasses
    @WrapOperation(method = "getArmPose(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/Hand;)Lnet/minecraft/client/render/entity/model/BipedEntityModel$ArmPose;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z", ordinal = 0))
    private static boolean isAnyCrossbow(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || (item == Items.CROSSBOW && stack.getItem() instanceof CrossbowItem);
    }

    // An NPC-skin look draws the first-person arm from its body and clothing layers instead of the skin
    @WrapOperation(method = "renderArm", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;submitModelPart(Lnet/minecraft/client/model/ModelPart;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IILnet/minecraft/client/texture/Sprite;)V"))
    private void middleearth$npcSkinArm(OrderedRenderCommandQueue queue, ModelPart arm, MatrixStack matrices, RenderLayer layer,
                                       int light, int overlay, Sprite sprite, Operation<Void> original) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !AppearanceClient.usesNpcSkin(client.player.getId())) {
            original.call(queue, arm, matrices, layer, light, overlay, sprite);
            return;
        }
        PlayerAppearance look = AppearanceClient.of(client.player.getId());
        AppearanceClient.Sprites sprites = AppearanceClient.sprites(look);
        SpriteAtlasTexture atlas = AtlasesME.getAtlasFromPath(TexturedRenderLayersME.CHARACTER_ATLAS_TEXTURES);
        RenderLayer character = TexturedRenderLayersME.getCharacterTexturesRenderLayer();
        for (Identifier id : new Identifier[]{sprites.body(), sprites.clothesBase(), sprites.clothesOver(), sprites.clothesExtra()}) {
            if (id != null) {
                original.call(queue, arm, matrices, character, light, overlay, atlas.getSprite(id));
            }
        }
    }
}
