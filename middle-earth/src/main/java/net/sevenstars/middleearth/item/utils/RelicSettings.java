package net.sevenstars.middleearth.item.utils;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;

/**
 * Item settings shared by the relic war-gear recovered from the drowned and fallen Elven realms. A repaired piece is
 * rare and carries one line of lore under its name; the broken piece it was mended from carries neither.
 */
public final class RelicSettings {
    private RelicSettings() {
    }

    /** Rare, with the lore line "tooltip.middle-earth.&lt;name&gt;_lore_0". */
    public static Item.Settings repaired(String name) {
        return new Item.Settings().rarity(Rarity.RARE).component(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.translatable("tooltip.%s.%s_lore_0".formatted(MiddleEarth.MOD_ID, name))
                        .formatted(Formatting.GRAY, Formatting.ITALIC))));
    }

    public static Item.Settings broken() {
        return new Item.Settings();
    }

    /** A broken weapon: a hilt or haft with its fragments, kept but no use in a fight. */
    public static Item.Settings brokenWeapon() {
        return new Item.Settings().maxCount(1);
    }
}
