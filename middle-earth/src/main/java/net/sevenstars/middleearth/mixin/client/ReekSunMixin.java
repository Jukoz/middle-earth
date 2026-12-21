package net.sevenstars.middleearth.mixin.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.client.clouds.ReekField;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The sun's disc is lost behind the Reek where little of its light gets through, and fades back in at the canopy's edge. */
@Environment(EnvType.CLIENT)
@Mixin(SkyRendering.class)
public abstract class ReekSunMixin {
    @ModifyVariable(method = "renderSun", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float middleearth$sunBehindTheReek(float alpha) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || !DimensionRegistryME.isInMiddleEarth(client.world)) return alpha;
        ReekField field = ReekField.current();
        if (field == null) return alpha;
        Vec3d pos = client.gameRenderer.getCamera().getCameraPos();
        float sun = field.sunAt(pos.x, pos.z);
        return alpha * MathHelper.clamp((sun - 0.15f) / 0.25f, 0, 1);
    }
}
