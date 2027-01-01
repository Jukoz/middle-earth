package net.sevenstars.middleearth.features.titles;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.titles.network.TitleMessagePacket;

public class TitleMessages implements Feature {
    @Override
    public void register() {
        PayloadTypeRegistry.playS2C().register(TitleMessagePacket.ID, TitleMessagePacket.CODEC);
    }
}
