package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.datafixers.util.Pair;
import net.minecraft.block.entity.JigsawBlockEntity;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.structure.pool.StructurePools;
import net.minecraft.structure.processor.StructureProcessorList;
import net.minecraft.structure.processor.StructureProcessorLists;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.structureedit.mixin.StructurePoolAccessor;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// A plug asking for a pool names a target, and pieces with a plug of that name fit the pool.
// Fitting is not belonging: a dead end fits its tunnel's pool but is kept out of it, so a save only publishes new fits
public class PiecePools {
    static final int DEFAULT_WEIGHT = 1;

    // Unread pools are not loaded: the game only sees one made in the sources once the world is reopened
    public record Result(List<Identifier> live, List<Path> written, List<Identifier> unread) {
        public boolean isEmpty() {
            return live.isEmpty() && written.isEmpty() && unread.isEmpty();
        }
    }

    private static List<StructureTemplate.JigsawBlockInfo> plugsOf(ServerWorld world, Identifier template) {
        return world.getStructureTemplateManager().getTemplate(template).map(found -> found.getJigsawInfos(BlockPos.ORIGIN, BlockRotation.NONE)).orElse(List.of());
    }

    private static boolean asks(StructureTemplate.JigsawBlockInfo plug) {
        return !plug.pool().equals(StructurePools.EMPTY) && !plug.target().equals(JigsawBlockEntity.DEFAULT_NAME);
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

    // Pool to the templates that fit it. Plug names are only matched within a namespace, or two mods using the same one would mix
    public static Map<Identifier, Set<Identifier>> fits(ServerWorld world, Collection<String> namespaces) {
        Map<Identifier, Set<Identifier>> fits = new LinkedHashMap<>();
        for(String namespace : namespaces) {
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
                    fits.computeIfAbsent(plug.pool().getValue(), key -> new LinkedHashSet<>()).addAll(named.get(plug.target()));
            }
        }
        return fits;
    }

    // What fits now and did not before
    public static Result publish(ServerWorld world, Collection<String> namespaces, Map<Identifier, Set<Identifier>> before) throws IOException {
        Map<Identifier, Set<Identifier>> additions = new LinkedHashMap<>();
        fits(world, namespaces).forEach((pool, templates) -> {
            templates.removeAll(before.getOrDefault(pool, Set.of()));
            if(!templates.isEmpty())
                additions.put(pool, templates);
        });
        return add(world, additions);
    }

    // Everywhere the template fits, new or not
    public static Result publish(ServerWorld world, Identifier template) throws IOException {
        return add(world, fitting(world, template));
    }

    // Also the pools it asks for that are not loaded, with every piece that fits them
    static Map<Identifier, Set<Identifier>> fitting(ServerWorld world, Identifier template) {
        Registry<StructurePool> pools = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        Set<Identifier> asked = asked(world, template);
        Map<Identifier, Set<Identifier>> additions = new LinkedHashMap<>();
        fits(world, List.of(template.getNamespace())).forEach((pool, templates) -> {
            if(asked.contains(pool) && !pools.containsId(pool))
                additions.put(pool, templates);
            else if(templates.contains(template))
                additions.put(pool, new LinkedHashSet<>(Set.of(template)));
        });
        return additions;
    }

    // Every file is read before anything changes, so a damaged one leaves all as it was
    static Result add(ServerWorld world, Map<Identifier, Set<Identifier>> additions) throws IOException {
        Registry<StructurePool> pools = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        ModSources sources = ModSources.find();
        List<PoolFile> changed = new ArrayList<>();
        if(sources != null) {
            for(Map.Entry<Identifier, Set<Identifier>> addition : additions.entrySet()) {
                PoolFile file = PoolFile.read(world, sources, addition.getKey());
                boolean any = false;
                for(Identifier template : addition.getValue())
                    any |= file.add(template);
                if(any)
                    changed.add(file);
            }
        }
        List<Path> written = new ArrayList<>();
        for(PoolFile file : changed)
            written.add(file.write());
        List<Identifier> live = new ArrayList<>();
        List<Identifier> unread = new ArrayList<>();
        additions.forEach((id, templates) -> {
            StructurePool pool = pools.get(id);
            if(pool == null)
                unread.add(id);
            else if(addLive(world, pool, templates))
                live.add(id);
        });
        // How a piece meets the ground is shown, and that is up to its pools
        if(!live.isEmpty())
            BuilderSync.refreshAll(world.getServer());
        return new Result(live, written, unread);
    }

    private static boolean addLive(ServerWorld world, StructurePool pool, Set<Identifier> templates) {
        RegistryEntry<StructureProcessorList> unprocessed = world.getRegistryManager().getOrThrow(RegistryKeys.PROCESSOR_LIST).getOrThrow(StructureProcessorLists.EMPTY);
        List<Pair<StructurePoolElement, Integer>> weights = new ArrayList<>(pool.getElementWeights());
        boolean any = false;
        for(Identifier template : templates) {
            if(StructureAssembly.offers(pool, template))
                continue;
            StructurePoolElement element = StructurePoolElement.ofProcessedSingle(template.toString(), unprocessed).apply(StructurePool.Projection.RIGID);
            weights.add(Pair.of(element, DEFAULT_WEIGHT));
            ((StructurePoolAccessor) pool).middleEarth$getElements().add(element);
            any = true;
        }
        if(any)
            ((StructurePoolAccessor) pool).middleEarth$setElementWeights(weights);
        return any;
    }
}
