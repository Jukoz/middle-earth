package net.sevenstars.middleearth.features.titles;

import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

public enum TitleDivider {
    CLASSIC("hud/title_divider", "hud/title_divider_dark_classic"),
    LOOP("hud/title_divider_loop", "hud/title_divider_dark_loop");

    private final Identifier light, dark;

    TitleDivider(String light, String dark) {
        this.light = MiddleEarth.id(light);
        this.dark = MiddleEarth.id(dark);
    }

    Identifier texture(TitleTheme theme) {
        return theme == TitleTheme.DARK ? dark : light;
    }
}
