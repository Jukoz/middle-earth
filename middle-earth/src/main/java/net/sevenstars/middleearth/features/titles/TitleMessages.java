package net.sevenstars.middleearth.features.titles;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.features.titles.network.TitleMessagePacket;

// Client code calls TitleMessagesClient.show instead
public final class TitleMessages {
    private TitleMessages() {}

    public static void send(ServerPlayerEntity player, Text title, Text subtitle, TitleDivider divider) {
        ServerPlayNetworking.send(player, new TitleMessagePacket(title, subtitle, divider));
    }
}
