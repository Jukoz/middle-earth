package net.sevenstars.middleearth.client.renderer.armor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cached armour texture ids. Vanilla rebuilds them every frame (registry lookup, concat, a regex replaceAll and
 * Identifier validation per piece per entity); here each derived id is made once, with the same result.
 */
@Environment(EnvType.CLIENT)
public final class ArmorTextureIds {
    private static final Map<Item, String> ARMOR_PATHS = new ConcurrentHashMap<>();
    private static final Map<String, Identifier> IDS = new ConcurrentHashMap<>();
    private static final Map<String, Map<String, String>> REPLACED = new ConcurrentHashMap<>();

    private ArmorTextureIds() {
    }

    /** "textures/models/armor/<item path>.png" */
    public static String armorPath(Item item) {
        String path = ARMOR_PATHS.get(item);
        if (path == null) {
            path = "textures/models/armor/" + Registries.ITEM.getId(item).getPath() + ".png";
            ARMOR_PATHS.put(item, path);
        }
        return path;
    }

    /** Identifier.of(MiddleEarth.MOD_ID, path), memoised. */
    public static Identifier id(String path) {
        Identifier id = IDS.get(path);
        if (id == null) {
            id = Identifier.of(MiddleEarth.MOD_ID, path);
            IDS.put(path, id);
        }
        return id;
    }

    /** text.replaceAll(regex, replacement), memoised (same regex semantics as before). */
    public static String replaceAll(String text, String regex, String replacement) {
        String key = regex + '\u0000' + replacement;
        Map<String, String> byText = REPLACED.get(key);
        if (byText == null) byText = REPLACED.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
        String result = byText.get(text);
        if (result == null) {
            result = text.replaceAll(regex, replacement);
            byText.put(text, result);
        }
        return result;
    }
}
