package net.sevenstars.middleearth.mixin.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeInterpolator;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.sevenstars.middleearth.client.clouds.ReekField;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Daylight under the Reek: the sky light is dimmed by how little sun gets through the canopy, and warmed towards a
 * smoky red, so Gorgoroth lies in a dull brown dusk at noon.
 */
@Environment(EnvType.CLIENT)
@Mixin(EnvironmentAttributeInterpolator.class)
public abstract class ReekLightMixin {
    @Shadow
    World world;
    @Shadow
    Vec3d pos;

    @SuppressWarnings("unchecked")
    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private <V> void middleearth$underTheReek(EnvironmentAttribute<V> attribute, float tickDelta, CallbackInfoReturnable<V> cir) {
        if (attribute != EnvironmentAttributes.SKY_LIGHT_FACTOR_VISUAL && attribute != EnvironmentAttributes.SKY_LIGHT_COLOR_VISUAL) return;
        if (world == null || pos == null || !world.isClient() || !DimensionRegistryME.isInMiddleEarth(world)) return;
        ReekField field = ReekField.current();
        if (field == null) return;
        float sun = field.sunAt(pos.x, pos.z);
        if (sun >= 0.999f) return;
        Object value = cir.getReturnValue();
        if (value instanceof Float factor) {
            cir.setReturnValue((V) (Float) (factor * (0.35f + 0.65f * sun)));
        } else if (value instanceof Integer color) {
            float k = 1 - sun;
            int r = ColorHelper.getRed(color), g = ColorHelper.getGreen(color), b = ColorHelper.getBlue(color);
            cir.setReturnValue((V) (Integer) ColorHelper.getArgb(ColorHelper.getAlpha(color), r,
                    Math.round(g * MathHelper.lerp(k, 1f, 0.72f)), Math.round(b * MathHelper.lerp(k, 1f, 0.58f))));
        }
    }
}
