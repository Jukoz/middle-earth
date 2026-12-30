package net.sevenstars.middleearth.mixin.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.sevenstars.middleearth.MiddleEarth;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.sevenstars.middleearth.client.TrollRiderCamera;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.JumpingMount;
import net.minecraft.util.Colors;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Unique
    private static final Identifier HALLUCINATION_OUTLINE = Identifier.of(MiddleEarth.MOD_ID, "textures/misc/hallucination_outline.png");

    @Shadow @Final private MinecraftClient client;


    @Shadow protected abstract void renderOverlay(DrawContext context, Identifier texture, float opacity);

    // Black behind every screen, the pause menu too
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void blankInLimbo(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if(client.world == null || !DimensionRegistryME.isInLimbo(client.world)) return;
        context.fill(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(), Colors.BLACK);
        ci.cancel();
    }

    //TODO broky
    /*
    @Inject(method = "renderMiscOverlays", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/RenderTickCounter;getLastFrameDuration()F", shift = At.Shift.AFTER))
    public void injected(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        PlayerEntity player = MinecraftClient.getInstance().player;
        assert player != null;

        if(player.hasStatusEffect(ModStatusEffects.HALLUCINATION)) {
            float intensity = (float) HallucinationData.readHallucination((IEntityDataSaver) player) / 100f;
            this.renderOverlay(context, HALLUCINATION_OUTLINE, intensity);

        }
    }*/

    // Shown in third person on a troll; TrollRiderCamera makes what it covers the real target
    @WrapOperation(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/Perspective;isFirstPerson()Z"))
    private boolean showCrosshairOnTroll(Perspective perspective, Operation<Boolean> original) {
        return original.call(perspective) || TrollRiderCamera.isActive(MinecraftClient.getInstance());
    }

    // Vanilla already does this; Better Mount HUD only shows the bar while jump is held
    @ModifyExpressionValue(method = "getCurrentBarType", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;getJumpingMount()Lnet/minecraft/entity/JumpingMount;"))
    private JumpingMount showBeastCooldown(JumpingMount original) {
        return this.client.player.getJumpingMount() instanceof AbstractBeastEntity beast && beast.getJumpCooldown() > 0 ? beast : original;
    }
}
