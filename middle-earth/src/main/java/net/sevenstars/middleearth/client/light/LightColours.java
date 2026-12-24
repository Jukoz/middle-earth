package net.sevenstars.middleearth.client.light;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

import java.io.Reader;
import java.util.Map;

/**
 * The colour of each light source, from assets/&lt;namespace&gt;/light_colours.json in every resource pack (later packs
 * override). Colours are kept as 8-bit RGB scaled so the brightest channel is 255: they carry hue only, brightness is
 * always the block's own light level. 0 means unlisted, which renders exactly as vanilla.
 */
public final class LightColours {
    private static final Identifier FILE = MiddleEarth.id("light_colours.json");
    public static final int WHITE = 0xFFFFFF;

    // by block state raw id; replaced whole on reload, read from the light thread
    private static volatile int[] byState = new int[0];

    private LightColours() {
    }

    public static void register() {
        ResourceLoader.get(ResourceType.CLIENT_RESOURCES).registerReloader(MiddleEarth.id("light_colours"),
                (SynchronousResourceReloader) LightColours::load);
    }

    /** The hue of a light source, or 0 for vanilla's colour. */
    public static int of(BlockState state) {
        int[] table = byState;
        int id = Block.STATE_IDS.getRawId(state);
        return id >= 0 && id < table.length ? table[id] : 0;
    }

    private static void load(ResourceManager manager) {
        int[] table = new int[Block.STATE_IDS.size()];
        for (String namespace : manager.getAllNamespaces()) {
            for (Resource resource : manager.getAllResources(Identifier.of(namespace, FILE.getPath()))) {
                try (Reader reader = resource.getReader()) {
                    JsonObject colours = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("colours");
                    if (colours == null) continue;
                    for (Map.Entry<String, com.google.gson.JsonElement> entry : colours.entrySet()) {
                        try {
                            Identifier id = Identifier.tryParse(entry.getKey());
                            if (id == null || !Registries.BLOCK.containsId(id)) continue;
                            int hue = normalise(Integer.parseInt(entry.getValue().getAsString().replace("#", ""), 16));
                            for (BlockState state : Registries.BLOCK.get(id).getStateManager().getStates()) {
                                int raw = Block.STATE_IDS.getRawId(state);
                                if (raw >= 0 && raw < table.length) table[raw] = hue;
                            }
                        } catch (RuntimeException e) {
                            MiddleEarth.LOGGER.logError("Bad light colour " + entry.getKey() + " in " + resource.getPackId() + ": " + e.getMessage());
                        }
                    }
                } catch (Exception e) {
                    MiddleEarth.LOGGER.logError("Bad light colours in " + resource.getPackId() + ": " + e.getMessage());
                }
            }
        }
        byState = table;
        // colours already worked out used the old table
        LightBricks.requestAll();
    }

    /** Scales a colour so its brightest channel is 255; black becomes white. */
    public static int normalise(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        int max = Math.max(r, Math.max(g, b));
        if (max == 0) return WHITE;
        return (r * 255 / max) << 16 | (g * 255 / max) << 8 | b * 255 / max;
    }
}
