package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.MinecraftClient;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import net.sevenstars.middleearth.client.lod.LodRenderer;
import net.sevenstars.middleearth.compat.ModCompat;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

// With long views on, the render-distance fog wall moves out to their reach, and they borrow the frame's fog colour
@Mixin(FogRenderer.class)
public abstract class LodFogMixin {
    @ModifyArgs(method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/fog/FogRenderer;applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"))
    private void middleearth$pushFogWall(Args args, Camera camera, int viewDistance, RenderTickCounter tickCounter, float skyDarkness, ClientWorld world) {
        float push = LodRenderer.fogPush();
        if (push <= 0) return;
        args.set(5, push * 0.9f);
        args.set(6, push);
        // Sodium's terrain shaders and Iris packs don't read our fog.glsl, so the flag below would be plain fog to them
        if (ModCompat.SODIUM || ModCompat.IRIS) return;
        // in open air the environmental fog becomes the aerial haze of the fog.glsl override: start flagged far below
        // zero, end the visibility. Vanilla's own air fog end stands for how thick the weather and biome are: at or
        // past the real view it is clear air reaching well past the far view; closer, it eases down to that end itself
        MinecraftClient client = MinecraftClient.getInstance();
        if (camera.getSubmersionType() != CameraSubmersionType.NONE || client.player == null
                || client.player.hasStatusEffect(StatusEffects.BLINDNESS) || client.player.hasStatusEffect(StatusEffects.DARKNESS)) return;
        float view = Math.max(32f, client.options.getClampedViewDistance() * 16f);
        float end = args.get(4);
        float clear = push * 1.5f;
        float r = MathHelper.clamp(end / view, 0f, 1f);
        float visibility = Math.max(24f, end * (float) Math.pow(clear / view, r * r));
        args.set(3, -1.0e6f);
        args.set(4, r >= 1f ? clear : visibility);
    }

    @Inject(method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;", at = @At("RETURN"))
    private void middleearth$fogColour(Camera camera, int viewDistance, RenderTickCounter tickCounter, float skyDarkness, ClientWorld world, CallbackInfoReturnable<Vector4f> cir) {
        if (cir.getReturnValue() != null) LodRenderer.captureFogColor(cir.getReturnValue());
    }
}
