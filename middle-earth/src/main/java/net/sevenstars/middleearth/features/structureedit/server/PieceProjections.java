package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

// Each pool offering a piece decides how it meets the ground, so one template can differ per pool
public class PieceProjections {
    // Loaded pools for what generates from now on, files for worlds opened after
    public record Changed(List<Identifier> live, List<Path> written) {}

    public static Map<Identifier, Set<StructurePool.Projection>> of(Registry<StructurePool> pools) {
        Map<Identifier, Set<StructurePool.Projection>> projections = new HashMap<>();
        for(StructurePool pool : pools) {
            for(var weighted : pool.getElementWeights()) {
                StructurePoolElement element = weighted.getFirst();
                for(Identifier template : StructureAssembly.templatesOf(element))
                    projections.computeIfAbsent(template, key -> EnumSet.noneOf(StructurePool.Projection.class)).add(element.getProjection());
            }
        }
        return projections;
    }

    // Both lists are empty if it was so everywhere already
    public static Changed set(ServerWorld world, Identifier template, StructurePool.Projection projection, @Nullable Identifier only) throws CommandSyntaxException, IOException {
        Registry<StructurePool> pools = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        ModSources sources = ModSources.find();
        boolean offered = false;
        List<PoolFile> files = new ArrayList<>();
        for(Identifier id : only != null ? Set.of(only) : candidates(world, pools, template)) {
            offered |= pools.containsId(id) && StructureAssembly.offers(pools.get(id), template);
            if(sources == null)
                continue;
            PoolFile file = PoolFile.read(world, sources, id);
            offered |= file.offers(template);
            if(file.setProjection(template, projection))
                files.add(file);
        }
        if(!offered)
            throw StructureEditing.refuse(Text.literal(only == null ? "No pool offers " + template : "The pool %s does not offer %s".formatted(only, template)));

        List<Path> written = new ArrayList<>();
        for(PoolFile file : files)
            written.add(file.write());
        List<Identifier> live = new ArrayList<>();
        for(Identifier id : pools.getIds()) {
            if((only == null || only.equals(id)) && setLive(pools.get(id), template, projection))
                live.add(id);
        }
        if(!live.isEmpty())
            BuilderSync.refreshAll(world.getServer());
        return new Changed(live, written);
    }

    // Pools made since the world was opened are in no registry, only in files
    private static Set<Identifier> candidates(ServerWorld world, Registry<StructurePool> pools, Identifier template) {
        Set<Identifier> candidates = pools.getIds().stream().filter(id -> StructureAssembly.offers(pools.get(id), template)).collect(Collectors.toCollection(TreeSet::new));
        candidates.addAll(PiecePools.fitting(world, template).keySet());
        candidates.add(template);
        return candidates;
    }

    private static boolean setLive(StructurePool pool, Identifier template, StructurePool.Projection projection) {
        boolean any = false;
        for(var weighted : pool.getElementWeights()) {
            StructurePoolElement element = weighted.getFirst();
            if(StructureAssembly.templatesOf(element).contains(template) && element.getProjection() != projection) {
                element.setProjection(projection);
                any = true;
            }
        }
        return any;
    }
}
