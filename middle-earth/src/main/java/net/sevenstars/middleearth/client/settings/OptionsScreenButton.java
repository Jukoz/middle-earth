package net.sevenstars.middleearth.client.settings;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.compat.ModCompat;

/**
 * Sodium replaces vanilla's Video Settings page, which is where our levers live. With Sodium installed the Options
 * screen gets its own button to the Middle-earth settings instead.
 */
@Environment(EnvType.CLIENT)
public final class OptionsScreenButton {
    private OptionsScreenButton() {
    }

    public static void register() {
        if (!ModCompat.SODIUM) return;
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof OptionsScreen)) return;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.translatable("me_settings.group.main"),
                    b -> client.setScreen(new MeAdvancedOptionsScreen(screen, client.options))).dimensions(5, 5, 90, 20).build());
        });
    }
}
