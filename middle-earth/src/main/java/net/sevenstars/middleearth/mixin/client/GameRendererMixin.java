package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final
    private MinecraftClient client;

    // Changes what is drawn and leaves the player's own option alone
    @ModifyArg(method = "render", index = 2, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gl/GlobalSettings;set(IIDJLnet/minecraft/client/render/RenderTickCounter;ILnet/minecraft/client/render/Camera;Z)V"))
    private double hideGlintInMiddleEarth(double glintStrength) {
        return ClientConfigME.DISABLE_GLINT && client.world != null && DimensionRegistryME.isInMiddleEarth(client.world) ? 0 : glintStrength;
    }
}
