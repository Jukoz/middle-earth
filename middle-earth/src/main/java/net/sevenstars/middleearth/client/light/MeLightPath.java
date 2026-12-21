package net.sevenstars.middleearth.client.light;

import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.client.settings.ShaderPacks;

/**
 * The one switch shared by the coloured light and the render engine's light bricks.
 * When it is off both stand down together: meshes keep vanilla's per-vertex light and there is no colour. It is off
 * under Sodium, while an Iris shader pack draws the world, when the player turns coloured light off, and until the
 * render engine's brick atlas has passed its startup probe. Re-checked whenever Iris reloads the world renderer.
 */
public final class MeLightPath {
    private static final boolean SODIUM = ShaderPacks.sodium();
    private static volatile boolean gpuReady;
    private static volatile boolean active;

    private MeLightPath() {
    }

    public static boolean active() {
        return active;
    }

    /** Called by the render engine once its brick atlas probe has run. */
    public static void setGpuReady(boolean ready) {
        gpuReady = ready;
        recheck();
    }

    /** Called at startup, on a settings change and when Iris reloads the world renderer. */
    public static void recheck() {
        boolean was = active;
        active = gpuReady && AsyncClientLighting.inUse() && !SODIUM && !ShaderPacks.inUse() && MeOptions.COLOURED_LIGHT.getValue() && !MeOptions.vanillaVisuals()
                && Boolean.parseBoolean(System.getProperty("middleearth.colouredLight", "true"));
        if (active && !was) LightBricks.requestAll();
    }
}
