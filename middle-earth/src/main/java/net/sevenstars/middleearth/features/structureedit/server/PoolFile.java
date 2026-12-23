package net.sevenstars.middleearth.features.structureedit.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePools;
import net.minecraft.structure.processor.StructureProcessorLists;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

// A pool as the sources have it. Kept as raw JSON: the codec would drop the "name" most of the files carry
class PoolFile {
    private static final String FOLDER = "worldgen/template_pool";
    private static final String ELEMENTS = "elements";
    private static final String ELEMENT = "element";
    private static final String LOCATION = "location";
    private static final String PROJECTION = "projection";

    private final Path file;
    private final JsonObject root;

    private PoolFile(Path file, JsonObject root) {
        this.file = file;
        this.root = root;
    }

    // A file replaces the whole pool, so a missing one starts from what the game has loaded
    static PoolFile read(ServerWorld world, ModSources sources, Identifier id) throws IOException {
        Path file = sources.file(FOLDER, id, ".json");
        if(Files.isRegularFile(file))
            return new PoolFile(file, parse(file));
        StructurePool loaded = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL).get(id);
        if(loaded != null) {
            JsonElement encoded = StructurePool.CODEC.encodeStart(world.getRegistryManager().getOps(JsonOps.INSTANCE), loaded)
                    .getOrThrow(problem -> new IOException("The loaded pool %s can't be written: %s".formatted(id, problem)));
            return new PoolFile(file, encoded.getAsJsonObject());
        }
        JsonObject blank = new JsonObject();
        blank.addProperty("name", id.toString());
        blank.addProperty("fallback", StructurePools.EMPTY.getValue().toString());
        blank.add(ELEMENTS, new JsonArray());
        return new PoolFile(file, blank);
    }

    private static JsonObject parse(Path file) throws IOException {
        try {
            JsonObject root = JsonHelper.deserialize(Files.readString(file));
            JsonHelper.getArray(root, ELEMENTS);
            return root;
        } catch (JsonParseException e) {
            throw new IOException("%s is damaged: %s".formatted(ModSources.shown(file), e.getMessage()), e);
        }
    }

    boolean offers(Identifier template) {
        for(JsonElement entry : root.getAsJsonArray(ELEMENTS)) {
            if(offers(elementIn(entry), template))
                return true;
        }
        return false;
    }

    // False if it was listed already
    boolean add(Identifier template) {
        if(offers(template))
            return false;
        root.getAsJsonArray(ELEMENTS).add(entryOf(template));
        return true;
    }

    // False if it was so already. A list's own projection is the one its pieces get
    boolean setProjection(Identifier template, StructurePool.Projection projection) {
        boolean any = false;
        for(JsonElement entry : root.getAsJsonArray(ELEMENTS)) {
            JsonObject element = elementIn(entry);
            if(!offers(element, template) || projection.getId().equals(JsonHelper.getString(element, PROJECTION, null)))
                continue;
            element.addProperty(PROJECTION, projection.getId());
            any = true;
        }
        return any;
    }

    Path write() throws IOException {
        ModSources.write(file, root);
        return file;
    }

    private static JsonObject entryOf(Identifier template) {
        JsonObject element = new JsonObject();
        element.addProperty("element_type", "minecraft:single_pool_element");
        element.addProperty(LOCATION, template.toString());
        element.addProperty(PROJECTION, StructurePool.Projection.RIGID.getId());
        element.addProperty("processors", StructureProcessorLists.EMPTY.getValue().toString());
        JsonObject entry = new JsonObject();
        entry.addProperty("weight", PiecePools.DEFAULT_WEIGHT);
        entry.add(ELEMENT, element);
        return entry;
    }

    private static JsonObject elementIn(JsonElement entry) {
        return entry.isJsonObject() && JsonHelper.hasJsonObject(entry.getAsJsonObject(), ELEMENT) ? entry.getAsJsonObject().getAsJsonObject(ELEMENT) : new JsonObject();
    }

    private static boolean offers(JsonObject element, Identifier template) {
        if(JsonHelper.hasArray(element, ELEMENTS)) {
            for(JsonElement inner : element.getAsJsonArray(ELEMENTS)) {
                if(inner.isJsonObject() && offers(inner.getAsJsonObject(), template))
                    return true;
            }
            return false;
        }
        return JsonHelper.hasString(element, LOCATION) && template.equals(Identifier.tryParse(JsonHelper.getString(element, LOCATION)));
    }
}
