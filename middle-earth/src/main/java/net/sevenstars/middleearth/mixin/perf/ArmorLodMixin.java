package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.client.render.EntityLod;
import net.sevenstars.middleearth.client.renderer.armor.CustomArmorRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Entity LOD on ME armour: only passes too small to see are dropped. Enchantment glint goes from mid size,
// the dye trim overlay when far. Base pieces, add-ons, capes and hoods always draw, so armour keeps its look; the far
// tier's real saving comes from baked outfits.
@Mixin(value = CustomArmorRenderer.class, remap = false)
public abstract class ArmorLodMixin {
    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;hasGlint()Z", remap = true))
    private static boolean middleearth$skipGlint(ItemStack stack, Operation<Boolean> original, @Local(argsOnly = true) BipedEntityRenderState state) {
        return !EntityLod.atLeast(state, EntityLod.MID) && original.call(stack);
    }

    @WrapOperation(method = "renderArmor", at = @At(value = "INVOKE", ordinal = 0, remap = true,
            target = "Lnet/sevenstars/middleearth/client/renderer/armor/CustomArmorRenderer;submit(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/item/ItemStack;Lnet/minecraft/client/model/Model;Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;Lnet/minecraft/client/render/entity/model/BipedEntityModel;Lnet/minecraft/client/render/RenderLayer;II)V"))
    private static void middleearth$skipFarTrim(net.minecraft.client.util.math.MatrixStack matrices, net.minecraft.client.render.command.OrderedRenderCommandQueue queue, int light,
                                                ItemStack stack, net.minecraft.client.model.Model<?> model, BipedEntityRenderState state,
                                                net.minecraft.client.render.entity.model.BipedEntityModel<?> contextModel, net.minecraft.client.render.RenderLayer layer,
                                                int tint, int batch, Operation<Void> original) {
        if (!EntityLod.atLeast(state, EntityLod.FAR)) original.call(matrices, queue, light, stack, model, state, contextModel, layer, tint, batch);
    }
}
