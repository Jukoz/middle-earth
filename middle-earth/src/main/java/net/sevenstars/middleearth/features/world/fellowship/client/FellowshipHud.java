package net.sevenstars.middleearth.features.world.fellowship.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipSyncPayload.Entry;

/** The small panel at the top left: each other member's name and health bar, greyed when offline or in another world. */
@Environment(EnvType.CLIENT)
public final class FellowshipHud {
    private static final int X = 4, Y = 4, BAR_WIDTH = 60, ROW = 14;

    private FellowshipHud() {}

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!ClientConfigME.SHOW_FELLOWSHIP_PANEL || !ClientFellowship.active() || client.player == null
                || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud())
            return;
        TextRenderer text = client.textRenderer;
        int y = Y;
        for (Entry entry : ClientFellowship.members()) {
            if (entry.id().equals(client.player.getUuid()))
                continue;
            boolean here = entry.online() && client.world != null && client.world.getRegistryKey().getValue().equals(entry.world());
            String name = (entry.id().equals(ClientFellowship.leader()) ? "♛ " : "") + entry.name();
            context.drawTextWithShadow(text, name, X, y, here ? 0xFFFFFFFF : 0xFF909090);
            float[] health = health(client, entry);
            int filled = health[1] <= 0 ? 0 : Math.round(BAR_WIDTH * Math.min(1, health[0] / health[1]));
            int barY = y + 10;
            context.fill(X, barY, X + BAR_WIDTH, barY + 2, 0xC0202020);
            if (entry.online())
                context.fill(X, barY, X + filled, barY + 2, here ? 0xFFD03030 : 0xFF804040);
            else
                context.drawTextWithShadow(text, FellowshipScreen.clock(entry.secondsLeft()), X + BAR_WIDTH + 4, y + 4, 0xFF909090);
            y += ROW;
        }
    }

    // a loaded member's live health, else the last synced value
    static float[] health(MinecraftClient client, Entry entry) {
        if (client.world != null) {
            for (Entity entity : client.world.getPlayers())
                if (entity.getUuid().equals(entry.id()) && entity instanceof LivingEntity living)
                    return new float[]{living.getHealth(), living.getMaxHealth()};
        }
        return new float[]{entry.health(), entry.maxHealth()};
    }
}
