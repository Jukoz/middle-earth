package net.sevenstars.middleearth.features.entjars;

import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.sevenstars.middleearth.common.feature.ClientFeature;

/** The surface in an Ent-jar takes its contents' colour: clear water, the amber of deep-root, the green-gold of clear-spring. */
public class EntJarsClient implements ClientFeature {
    @Override
    public void registerClient() {
        ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> switch (state.get(EntJarBlock.CONTENT)) {
            case DEEP_ROOT -> 0xA0702C;
            case CLEAR_SPRING -> 0xBFD27A;
            default -> 0x4F7FD6;
        }, EntJars.ENT_JAR);
    }
}
