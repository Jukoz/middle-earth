package net.sevenstars.middleearth.features.smithing.client;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.metal.SmithingMetal;

/** With Shift held, soft metal pieces say they can be hammered cold. */
public final class SoftMetalTooltip {
    private SoftMetalTooltip() {}

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.world == null || !client.isShiftPressed()) return;
            SmithingMetal metal = SmithingMetal.of(client.world.getRegistryManager(), stack);
            if (metal != null && metal.soft()) {
                lines.add(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".soft_metal").formatted(Formatting.DARK_GRAY));
            }
        });
    }
}
