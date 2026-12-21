package net.sevenstars.middleearth.client.settings;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;

/** Whether an Iris shader pack is drawing the world, via Iris' public API (looked up reflectively, no compile dependency). */
@Environment(EnvType.CLIENT)
public final class ShaderPacks {
    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");
    private static Object api;
    private static Method inUse;
    private static boolean failed;

    private ShaderPacks() {
    }

    public static boolean inUse() {
        if (!IRIS || failed) return false;
        try {
            if (inUse == null) {
                Class<?> cls = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = cls.getMethod("getInstance").invoke(null);
                inUse = cls.getMethod("isShaderPackInUse");
            }
            return (Boolean) inUse.invoke(api);
        } catch (Throwable t) {
            failed = true;
            return false;
        }
    }

    public static boolean sodium() {
        return FabricLoader.getInstance().isModLoaded("sodium");
    }
}
