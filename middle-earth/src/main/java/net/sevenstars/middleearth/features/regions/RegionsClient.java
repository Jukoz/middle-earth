package net.sevenstars.middleearth.features.regions;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.features.titles.TitleDivider;
import net.sevenstars.middleearth.features.titles.TitleMessage;
import net.sevenstars.middleearth.features.titles.TitleMessagesClient;
import net.sevenstars.middleearth.features.titles.TitleTheme;
import net.sevenstars.middleearth.sound.SoundsME;
import org.jetbrains.annotations.Nullable;

public class RegionsClient implements ClientFeature {
    // Time inside a new region before its title shows
    private static final int SETTLE_TICKS = 100;

    @Nullable
    private ClientWorld world;
    @Nullable
    private Region current, latest;
    // Ticks since entering the latest region
    private int settling;
    @Nullable
    private TitleMessage title;

    @Override
    public void registerClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        // New dimension or server, so its title shows again on arrival
        if(client.world != world) {
            world = client.world;
            current = latest = null;
            if(title != null)
                TitleMessagesClient.remove(title);
        }
        if(world == null || client.player == null || !client.player.isAlive() || client.isPaused())
            return;
        // Titles wait for screens to close, so regions passed behind one would all play after it
        if(client.currentScreen != null)
            return;
        // Biomes without a region still count towards it
        settling++;

        Region region = Region.of(world.getBiome(client.player.getBlockPos()));
        // Rivers, ponds, caves and woods shared between regions have none
        if(region == null)
            return;
        if(region != latest) {
            latest = region;
            settling = 0;
        }
        if(region == current || settling < SETTLE_TICKS)
            return;

        current = region;
        if(ClientConfigME.ENABLE_REGION_TITLES) {
            title = new TitleMessage(Text.translatable(region.nameKey()), Text.translatable(region.subtitleKey()),
                    TitleDivider.CLASSIC, TitleTheme.of(region.disposition()), SoundsME.REGION_ENTERED);
            TitleMessagesClient.show(title);
        }
    }
}
