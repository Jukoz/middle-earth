package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.client.render.EntityLod;
import net.sevenstars.middleearth.client.render.EntityLodHolder;
import net.sevenstars.middleearth.client.render.NpcOutfitHolder;
import net.sevenstars.middleearth.client.render.NpcSprites;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.renderer.NpcEntityRenderState;
import net.sevenstars.middleearth.features.npcs.renderer.NpcEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

// Far NPCs draw as baked sprite cards. Each state carries a key for everything that changes how
// the NPC looks (textures, clothes, armour, held items), worked out only once the NPC is no longer near.
@Mixin(NpcEntityRenderer.class)
public abstract class NpcSpriteMixin {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    @Inject(method = "updateRenderState(Lnet/sevenstars/middleearth/features/npcs/NpcEntity;Lnet/sevenstars/middleearth/features/npcs/renderer/NpcEntityRenderState;F)V", at = @At("TAIL"))
    private void middleearth$outfitKey(NpcEntity npc, NpcEntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (((EntityLodHolder) npc).middleearth$lod() < EntityLod.MID || !NpcSprites.enabled()) return;
        long h = 1125899906842597L;
        Object[] ids = {state.simplifiedSkinId, state.skinId, state.headId, state.eyesId, state.eyebrowId, state.scarId, state.feetId,
                state.earId, state.noseId, state.beardId, state.beardAddonId, state.hairId, state.hairAddonId,
                state.clothingBase, state.clothingOver, state.clothingExtra, state.simplifiedHairAddonId, state.simplifiedEarId,
                state.simplifiedNoseId, state.simplifiedFeetId};
        for (Object id : ids) h = 31 * h + Objects.hashCode(id);
        h = 31 * h + (state.canShowFeet ? 1 : 0) + (state.canShowEars ? 2 : 0) + (state.canShowBeard ? 4 : 0) + (state.canShowHair ? 8 : 0);
        h = 31 * h + Float.floatToIntBits(state.widthScale);
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = npc.getEquippedStack(slot);
            h = 31 * h + (stack.isEmpty() ? 0 : ItemStack.hashCode(stack));
        }
        ((NpcOutfitHolder) state).middleearth$setOutfit(h ^ (h >>> 29), npc.getId());
    }

    @Inject(method = "render(Lnet/sevenstars/middleearth/features/npcs/renderer/NpcEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void middleearth$card(NpcEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
        if (NpcSprites.baking() || !EntityLod.atLeast(state, EntityLod.FAR)) return;
        NpcOutfitHolder outfit = (NpcOutfitHolder) state;
        if (outfit.middleearth$outfit() == 0) return;
        if (NpcSprites.draw(state, outfit.middleearth$outfit(), outfit.middleearth$entityId(), matrices, queue, camera)) ci.cancel();
    }
}
