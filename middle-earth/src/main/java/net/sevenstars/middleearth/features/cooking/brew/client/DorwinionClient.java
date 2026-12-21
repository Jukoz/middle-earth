package net.sevenstars.middleearth.features.cooking.brew.client;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.brew.Dorwinion;

/** The "Grown in <region>" line on marked grapes and must, and the darkened edges of the screen while Drowsy. */
public final class DorwinionClient {
    private static final Identifier VIGNETTE = Identifier.ofVanilla("textures/misc/vignette.png");

    private DorwinionClient() {}

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            String region = stack.get(Dorwinion.GRAPES);
            if (region != null) lines.add(Math.min(1, lines.size()), Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".grown_in",
                Text.translatable("region." + MiddleEarth.MOD_ID + "." + region + ".land")).formatted(Formatting.DARK_PURPLE));
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, MiddleEarth.id("drowsy"), DorwinionClient::drowsy);
    }

    private static void drowsy(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        StatusEffectInstance effect = client.player == null ? null : client.player.getStatusEffect(Dorwinion.DROWSY);
        if (effect == null) return;
        // fades out over the last second, breathing slowly until then
        float fade = effect.isInfinite() ? 1F : Math.min(1F, effect.getDuration() / 20F);
        float breath = 0.85F + 0.15F * MathHelper.sin(client.player.age * 0.06F);
        float dark = MathHelper.clamp(fade * breath, 0F, 1F);
        int w = context.getScaledWindowWidth(), h = context.getScaledWindowHeight();
        context.drawTexture(RenderPipelines.VIGNETTE, VIGNETTE, 0, 0, 0F, 0F, w, h, w, h, ColorHelper.fromFloats(1F, dark, dark, dark));
    }
}
