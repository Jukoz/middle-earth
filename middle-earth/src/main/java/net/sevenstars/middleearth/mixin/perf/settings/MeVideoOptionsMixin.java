package net.sevenstars.middleearth.mixin.perf.settings;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.GameOptions;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.client.settings.MeAdvancedOptionsScreen;
import net.sevenstars.middleearth.client.settings.MeOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// the main levers in vanilla's Video Settings list, and the button to the Advanced page
@Mixin(VideoOptionsScreen.class)
public abstract class MeVideoOptionsMixin extends GameOptionsScreen {
    private MeVideoOptionsMixin(Screen parent, GameOptions options, Text title) {
        super(parent, options, title);
    }

    @Inject(method = "addOptions", at = @At("TAIL"))
    private void middleearth$addSettings(CallbackInfo ci) {
        if (body == null) return;
        body.addHeader(Text.translatable("me_settings.group.main"));
        body.addAll(MeOptions.PRESET, MeOptions.VANILLA_VISUALS);
        body.addAll(MeOptions.TARGET_FPS, MeOptions.FAR_DISTANCE.option, MeOptions.CLOUDS.option, MeOptions.SHADOWS.option, MeOptions.VRAM_BUDGET);
        body.addWidgetEntry(ButtonWidget.builder(Text.translatable("me_settings.advanced"),
                b -> client.setScreen(new MeAdvancedOptionsScreen(this, gameOptions))).build(), null);
    }
}
