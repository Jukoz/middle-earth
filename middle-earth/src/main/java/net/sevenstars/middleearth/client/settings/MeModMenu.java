package net.sevenstars.middleearth.client.settings;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;

/** Mod Menu's config button opens the Middle-earth video settings. Only loaded when Mod Menu is installed. */
@Environment(EnvType.CLIENT)
public class MeModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new MeAdvancedOptionsScreen(parent, MinecraftClient.getInstance().options);
    }
}
