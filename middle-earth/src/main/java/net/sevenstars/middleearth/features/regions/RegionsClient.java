package net.sevenstars.middleearth.features.regions;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.features.titles.TitleDivider;
import net.sevenstars.middleearth.features.titles.TitleMessagesClient;
import org.jetbrains.annotations.Nullable;

public class RegionsClient implements ClientFeature {
    // Time inside a new region before its title shows
    private static final int SETTLE_TICKS = 400;

    @Nullable
    private ClientWorld world;
    @Nullable
    private Region current, entering;
    // Ticks since entering a region that isn't the current one
    private int settling;

    @Override
    public void registerClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        // New dimension or server, so its title shows again on arrival
        if(client.world != world) {
            world = client.world;
            current = entering = null;
        }
        if(world == null || client.player == null || client.isPaused())
            return;
        // Biomes without a region still count towards it
        if(entering != null)
            settling++;

        Region region = Region.of(world.getBiome(client.player.getBlockPos()));
        // Rivers, ponds, caves and woods shared between regions have none
        if(region == null)
            return;
        if(region == current) {
            entering = null;
            return;
        }
        if(region != entering) {
            entering = region;
            settling = 0;
        }
        if(settling < SETTLE_TICKS)
            return;

        current = region;
        entering = null;
        if(ClientConfigME.ENABLE_REGION_TITLES)
            TitleMessagesClient.show(Text.translatable(region.nameKey()), Text.translatable(region.subtitleKey()),
                    TitleDivider.classic(region.disposition()));
    }
}
