package net.sevenstars.middleearth.features.structureedit.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.structureedit.mixin.StructurePoolAccessor;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// A plug asking for a pool names a target, and pieces with a plug of that name fit the pool.
// Fitting is not belonging: a dead end fits its tunnel's pool but is kept out of it, so a save only publishes new fits
public class PiecePools {
    static final Identifier EMPTY = Identifier.ofVanilla("empty");
    private static final int DEFAULT_WEIGHT = 1;

    // Pool to the templates that fit it
    public record Fits(Map<Identifier, Set<Identifier>> templates) {}

    // The game only sees created pools once the world is reopened
    public record Result(List<Identifier> live, List<Path> written, List<Identifier> created) {}

    private static List<StructureTemplate.JigsawBlockInfo> plugsOf(ServerWorld world, Identifier template) {
        return world.getStructureTemplateManager().getTemplate(template).map(found -> found.getJigsawInfos(BlockPos.ORIGIN, BlockRotation.NONE)).orElse(List.of());
    }

    private static boolean asks(StructureTemplate.JigsawBlockInfo plug) {
        return !plug.pool().getValue().equals(EMPTY) && !plug.target().equals(EMPTY);
    }

    private static Set<Identifier> asked(ServerWorld world, Identifier template) {
        Set<Identifier> pools = new LinkedHashSet<>();
        for(StructureTemplate.JigsawBlockInfo plug : plugsOf(world, template)) {
            if(asks(plug))
                pools.add(plug.pool().getValue());
        }
        return pools;
    }

    // Made since the world was opened, so the game has not read them yet
    public static List<Identifier> unread(ServerWorld world, Identifier template) {
        Registry<StructurePool> pools = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        return asked(world, template).stream().filter(pool -> !pools.containsId(pool)).toList();
    }

    // Without the game's own pieces: over a thousand to read, and nobody saves those here
    public static Fits fits(ServerWorld world) {
        Fits fits = new Fits(new LinkedHashMap<>());
        world.getStructureTemplateManager().streamTemplates().map(Identifier::getNamespace).filter(namespace -> !namespace.equals(Identifier.DEFAULT_NAMESPACE)).distinct()
                .forEach(namespace -> collect(world, namespace, fits));
        return fits;
    }

    // Plug names are only matched within a namespace, or two mods using the same one would mix
    private static void collect(ServerWorld world, String namespace, Fits fits) {
        Map<Identifier, Set<Identifier>> named = new LinkedHashMap<>();
        List<StructureTemplate.JigsawBlockInfo> asking = new ArrayList<>();
        for(Identifier id : world.getStructureTemplateManager().streamTemplates().filter(id -> id.getNamespace().equals(namespace)).sorted().toList()) {
            for(StructureTemplate.JigsawBlockInfo plug : plugsOf(world, id)) {
                named.computeIfAbsent(plug.name(), key -> new LinkedHashSet<>()).add(id);
                if(asks(plug))
                    asking.add(plug);
            }
        }
        for(StructureTemplate.JigsawBlockInfo plug : asking) {
            if(named.containsKey(plug.target()))
                fits.templates().computeIfAbsent(plug.pool().getValue(), key -> new LinkedHashSet<>()).addAll(named.get(plug.target()));
        }
    }

    // What fits now and did not before
    public static Result publish(ServerWorld world, Fits before) throws IOException {
        Map<Identifier, Set<Identifier>> additions = new LinkedHashMap<>();
        fits(world).templates().forEach((pool, templates) -> {
            templates.removeAll(before.templates().getOrDefault(pool, Set.of()));
            if(!templates.isEmpty())
                additions.put(pool, templates);
        });
        return add(world, additions);
    }

    // Everywhere the template fits, new or not
    public static Result publish(ServerWorld world, Identifier template) throws IOException {
        return add(world, fitting(world, template));
    }

    static Result publishStart(ServerWorld world, Identifier template) throws IOException {
        Map<Identifier, Set<Identifier>> additions = fitting(world, template);
        additions.computeIfAbsent(template, key -> new LinkedHashSet<>()).add(template);
        return add(world, additions);
    }

    // Also the pools it asks for that are not loaded, with every piece that fits them
    static Map<Identifier, Set<Identifier>> fitting(ServerWorld world, Identifier template) {
        Registry<StructurePool> pools = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        Set<Identifier> asked = asked(world, template);
        Fits fits = new Fits(new LinkedHashMap<>());
        collect(world, template.getNamespace(), fits);
        Map<Identifier, Set<Identifier>> additions = new LinkedHashMap<>();
        fits.templates().forEach((pool, templates) -> {
            if(asked.contains(pool) && !pools.containsId(pool))
                additions.put(pool, templates);
            else if(templates.contains(template))
                additions.put(pool, new LinkedHashSet<>(Set.of(template)));
        });
        return additions;
    }

    // Every file is read before anything changes, so a damaged one leaves all as it was
    private static Result add(ServerWorld world, Map<Identifier, Set<Identifier>> additions) throws IOException {
        Registry<StructurePool> pools = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        ModSources sources = ModSources.find();
        List<PoolFile> changed = new ArrayList<>();
        List<Identifier> created = new ArrayList<>();
        if(sources != null) {
            for(Map.Entry<Identifier, Set<Identifier>> addition : additions.entrySet()) {
                PoolFile file = PoolFile.read(world, sources, addition.getKey());
                boolean any = false;
                for(Identifier template : addition.getValue())
                    any |= file.add(template);
                if(!any)
                    continue;
                changed.add(file);
                if(!pools.containsId(addition.getKey()))
                    created.add(addition.getKey());
            }
        }
        List<Path> written = new ArrayList<>();
        for(PoolFile file : changed)
            written.add(file.write());
        List<Identifier> live = new ArrayList<>();
        additions.forEach((id, templates) -> {
            StructurePool pool = pools.get(id);
            if(pool != null && addLive(world, pool, templates))
                live.add(id);
        });
        // How a piece meets the ground is shown, and that is up to its pools
        if(!live.isEmpty())
            BuilderSync.refreshAll(world.getServer());
        return new Result(live, written, created);
    }

    // An entry of a pool file
    static JsonObject elementOf(Identifier template) {
        JsonObject element = new JsonObject();
        element.addProperty("element_type", "minecraft:single_pool_element");
        element.addProperty("location", template.toString());
        element.addProperty("projection", StructurePool.Projection.RIGID.getId());
        element.addProperty("processors", EMPTY.toString());
        JsonObject entry = new JsonObject();
        entry.addProperty("weight", DEFAULT_WEIGHT);
        entry.add("element", element);
        return entry;
    }

    private static boolean addLive(ServerWorld world, StructurePool pool, Set<Identifier> templates) {
        RegistryOps<JsonElement> ops = world.getRegistryManager().getOps(JsonOps.INSTANCE);
        List<Pair<StructurePoolElement, Integer>> weights = new ArrayList<>(pool.getElementWeights());
        boolean any = false;
        for(Identifier template : templates) {
            if(StructureAssembly.offers(pool, template))
                continue;
            StructurePoolElement element = StructurePoolElement.CODEC.parse(ops, elementOf(template).get("element")).getOrThrow();
            weights.add(Pair.of(element, DEFAULT_WEIGHT));
            ((StructurePoolAccessor) pool).middleEarth$getElements().add(element);
            any = true;
        }
        if(any)
            ((StructurePoolAccessor) pool).middleEarth$setElementWeights(weights);
        return any;
    }
}
