package net.sevenstars.middleearth.datageneration.content;

import net.sevenstars.middleearth.MiddleEarth;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * English text for player customisation: the screen's rows and buttons and the race kits' messages, added by the
 * LanguageProvider. Values without an entry are named from their ids on the screen. Kit and mirror names come from
 * their ids like every other Middle-earth item.
 */
public class AppearanceTranslations {
    private static final String SCREEN = "screen." + MiddleEarth.MOD_ID + ".appearance";

    public static final Map<String, String> ENTRIES = new LinkedHashMap<>();

    private static void put(String key, String value) {
        ENTRIES.put(key, value);
    }

    static {
        put("item." + MiddleEarth.MOD_ID + ".grooming_kit.wrong_race", "These tools are not made for your kind");
        put(SCREEN, "Appearance");
        put(SCREEN + ".skin_mode", "Skin");
        put(SCREEN + ".own_skin", "Your own skin");
        put(SCREEN + ".npc_skin", "Of your people");
        put(SCREEN + ".sex", "Body");
        put(SCREEN + ".male", "Male");
        put(SCREEN + ".female", "Female");
        put(SCREEN + ".skin", "Skin tone");
        put(SCREEN + ".body", "Build");
        put(SCREEN + ".head", "Head");
        put(SCREEN + ".eyes", "Eyes");
        put(SCREEN + ".eye_colour", "Eye color");
        put(SCREEN + ".eyebrows", "Brows");
        put(SCREEN + ".ears", "Ears");
        put(SCREEN + ".nose", "Nose");
        put(SCREEN + ".scar", "Scars");
        put(SCREEN + ".feet", "Feet");
        put(SCREEN + ".hair", "Hair");
        put(SCREEN + ".hair_colour", "Hair color");
        put(SCREEN + ".adornments", "Adornments");
        put(SCREEN + ".units_cm", "cm");
        put(SCREEN + ".units_ft", "ft");
        put(SCREEN + ".beard", "Beard");
        put(SCREEN + ".clothes_base", "Clothes");
        put(SCREEN + ".clothes_over", "Overgarment");
        put(SCREEN + ".clothes_extra", "Extras");
        put(SCREEN + ".none", "None");
        put(SCREEN + ".height", "Height %s");
        put(SCREEN + ".randomise", "Randomize");
        put(SCREEN + ".apply", "Apply");
        put(SCREEN + ".cancel", "Cancel");
        put(SCREEN + ".turn_left", "Turn left");
        put(SCREEN + ".turn_right", "Turn right");
        put(SCREEN + ".turn_reset", "Face forward");
        put(SCREEN + ".value.beard_very_large_mustache", "Great mustache");
    }

    private AppearanceTranslations() {
    }
}
