package net.sevenstars.middleearth.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.features.generation.map.MapPreparation;

/**
 * Stands in for the title screen while the map is prepared on first launch (unpacked from the jar, or baked, then
 * the terrain built): the stage, a progress bar, done/total and the time left. Worlds can't be opened from here, so
 * nothing reaches the map before it is ready. When it is, the screen it replaced comes back; if the preparation
 * failed, the reason stays on screen with a Quit button.
 */
@Environment(EnvType.CLIENT)
public final class MapPreparationScreen extends Screen {
    private static final int BAR_WIDTH = 240, BAR_HEIGHT = 8;
    private final Screen previous;
    private boolean quitShown;

    private MapPreparationScreen(Screen previous) {
        super(Text.translatable("me_settings.map_prep.title"));
        this.previous = previous;
    }

    /** called every client tick: replaces whatever menu is open while a first-launch stage runs or after a failure */
    public static void tick(MinecraftClient client) {
        if (client.world != null || client.currentScreen instanceof MapPreparationScreen || !MapPreparation.needsScreen()) return;
        Screen current = client.currentScreen;
        client.setScreen(new MapPreparationScreen(current));
    }

    @Override
    public void tick() {
        if (MapPreparation.failure() != null) {
            if (!quitShown) {
                quitShown = true;
                addDrawableChild(ButtonWidget.builder(Text.translatable("menu.quit"), b -> client.scheduleStop())
                        .dimensions(width / 2 - 100, height - 40, 200, 20).build());
            }
        } else if (MapPreparation.isReady()) {
            client.setScreen(previous != null ? previous : new TitleScreen());
        }
    }

    @Override
    protected void init() {
        quitShown = false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2, y = height / 2 - 40;
        context.drawCenteredTextWithShadow(textRenderer, title, cx, y, 0xFFFFFFFF);
        Throwable failure = MapPreparation.failure();
        if (failure != null) {
            y += 20;
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("me_settings.map_prep.failed"), cx, y, 0xFFFF5555);
            Throwable cause = failure;
            while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
            String reason = failure.getMessage() == null ? failure.toString() : failure.getMessage();
            if (cause != failure && cause.getMessage() != null) reason += "\n" + cause.getMessage();
            for (String para : reason.split("\n")) {
                for (OrderedText line : textRenderer.wrapLines(Text.literal(para), Math.min(400, width - 40))) {
                    y += 11;
                    if (y > height - 56) return;
                    context.drawCenteredTextWithShadow(textRenderer, line, cx, y, 0xFFDDDDDD);
                }
            }
            return;
        }
        String stage = MapPreparation.stage();
        String detail = MapPreparation.detail();
        Text stageText = stage == null ? Text.translatable("me_settings.map_prep.stage.start")
                : detail == null ? Text.translatable("me_settings.map_prep.stage." + stage)
                : Text.translatable("me_settings.map_prep.stage." + stage + ".detail", detail);
        context.drawCenteredTextWithShadow(textRenderer, stageText, cx, y + 20, 0xFFCCCCCC);

        int done = MapPreparation.done(), total = MapPreparation.total();
        int x0 = cx - BAR_WIDTH / 2, by = y + 36;
        context.fill(x0 - 1, by - 1, x0 + BAR_WIDTH + 1, by + BAR_HEIGHT + 1, 0xFF808080);
        context.fill(x0, by, x0 + BAR_WIDTH, by + BAR_HEIGHT, 0xFF202020);
        if (total > 0) {
            context.fill(x0, by, x0 + (int) ((long) BAR_WIDTH * Math.min(done, total) / total), by + BAR_HEIGHT, 0xFFE0C060);
        } else {
            // length unknown: a block slides along the bar
            int block = BAR_WIDTH / 5, pos = (int) (System.currentTimeMillis() / 8 % (BAR_WIDTH - block));
            context.fill(x0 + pos, by, x0 + pos + block, by + BAR_HEIGHT, 0xFFE0C060);
        }
        if (total > 0) {
            long left = MapPreparation.secondsLeft();
            Text count = MapPreparation.TERRAIN.equals(stage) ? Text.translatable("me_settings.map_prep.percent", done * 100 / total)
                    : Text.translatable("me_settings.map_prep.count", done, total);
            Text eta = left < 0 ? Text.empty() : left >= 90 ? Text.translatable("me_settings.map_prep.minutes_left", (left + 30) / 60)
                    : Text.translatable("me_settings.map_prep.seconds_left", Math.max(1, left));
            context.drawCenteredTextWithShadow(textRenderer, left < 0 ? count : count.copy().append("  ·  ").append(eta), cx, by + 16, 0xFFAAAAAA);
        }
    }
}
