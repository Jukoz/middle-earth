package net.sevenstars.middleearth.client.settings;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.MultilineTextWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

/**
 * Shown once on the title screen after auto-detect has read the hardware (and again when the detect logic changes):
 * what it found and the preset it recommends. Yes uses it; No keeps the settings as they are, or on Auto (where the
 * recommended ones are already in use) opens Video Settings to choose others.
 */
@Environment(EnvType.CLIENT)
public final class HardwarePopupScreen extends Screen {
    private final Screen parent;
    private boolean silence, auto, closing;

    private HardwarePopupScreen(Screen parent) {
        super(Text.translatable("me_settings.popup.title"));
        this.parent = parent;
    }

    /** Opens the popup over the title screen when it is due (called every frame). */
    static void maybeShow(MinecraftClient client) {
        if (!(client.currentScreen instanceof TitleScreen title)) return;
        if (!MeOptions.HARDWARE_POPUP.getValue() || MeOptions.detectedTier < 0 || MeOptions.popupVersion >= HardwareProfile.VERSION) return;
        // the readings are only kept for the session that took them
        if (HardwareProfile.threads <= 0) HardwareProfile.detect();
        client.setScreen(new HardwarePopupScreen(title));
    }

    @Override
    protected void init() {
        int w = Math.min(320, width - 40), x = (width - w) / 2;
        long ramGb = Math.round(HardwareProfile.ramMb / 1024.0);
        Text found = Text.translatable("me_settings.popup.found", HardwareProfile.gpu,
                HardwareProfile.vramMb > 0 ? Text.translatable("me_settings.popup.vram", Math.round(HardwareProfile.vramMb / 1024.0)) : Text.empty(),
                HardwareProfile.threads, ramGb > 0 ? String.valueOf(ramGb) : "?");
        // on Auto the recommended settings are already in use: No then opens Video Settings to choose others
        auto = MeOptions.PRESET.getValue() == MeOptions.Preset.AUTO;
        Text ask = Text.translatable(auto ? "me_settings.popup.keep" : "me_settings.popup.ask",
                Text.translatable("me_settings.preset." + MeOptions.autoPreset().name().toLowerCase(java.util.Locale.ROOT)));
        net.minecraft.text.MutableText text = found.copy().append("\n\n").append(ask);
        // a heap pinned at the ceiling by -Xms can never be handed back: say so once, with what to change
        if (net.sevenstars.middleearth.perf.memory.MemoryGovernor.launcherPinsHeap()) {
            text.append("\n\n").append(Text.translatable("me_settings.popup.pinned", Math.round(Runtime.getRuntime().maxMemory() / (double) (1L << 30))));
        }
        MultilineTextWidget body = new MultilineTextWidget(text, textRenderer).setMaxWidth(w).setCentered(true);
        int y = Math.max(40, height / 2 - 60);
        body.setPosition((width - body.getWidth()) / 2, y);
        addDrawableChild(body);
        y += body.getHeight() + 14;
        CheckboxWidget box = CheckboxWidget.builder(Text.translatable("me_settings.popup.silence"), textRenderer)
                .checked(silence).callback((c, checked) -> silence = checked).build();
        box.setPosition((width - box.getWidth()) / 2, y);
        addDrawableChild(box);
        y += 28;
        addDrawableChild(ButtonWidget.builder(ScreenTexts.YES, b -> finish(true)).dimensions(x + w / 2 - 154, y, 150, 20).build());
        addDrawableChild(ButtonWidget.builder(ScreenTexts.NO, b -> finish(false)).dimensions(x + w / 2 + 4, y, 150, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, Math.max(16, height / 2 - 84), 0xFFFFFFFF);
    }

    private void finish(boolean use) {
        if (use) MeOptions.PRESET.setValue(MeOptions.Preset.AUTO);
        if (silence) MeOptions.HARDWARE_POPUP.setValue(false);
        MeOptions.popupVersion = HardwareProfile.VERSION;
        client.options.write();
        client.setScreen(!use && auto && !closing ? new VideoOptionsScreen(parent, client, client.options) : parent);
    }

    @Override
    public void close() {
        closing = true;
        finish(false);
    }
}
