package net.sevenstars.middleearth.features.world;

import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.world.fellowship.client.FellowshipClient;

/** The World Update's client side: so far the fellowship screen, panel and sync. */
public class WorldUpdateClient implements ClientFeature {
    @Override
    public void registerClient() {
        FellowshipClient.register();
    }
}
