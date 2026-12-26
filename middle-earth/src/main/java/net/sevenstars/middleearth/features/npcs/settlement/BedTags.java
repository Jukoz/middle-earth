package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.DataResult;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.Optional;

// What a bed tag means in the data the game has
public class BedTags {
    // The classes the bed can give, its override or whatever the nest rolls
    public record Lodging(WeightedPool<RegistryEntry.Reference<NpcClass>> classes, Optional<RegistryEntry<NpcJob>> job) {}

    // An error says why nobody can live here: the first of the place, nest, job and classes that the data does not have
    public static DataResult<Lodging> resolve(RegistryWrapper.WrapperLookup registries, BedTag tag) {
        Optional<RegistryEntry.Reference<Place>> place = registries.getOrThrow(DynamicRegistriesME.PLACE).getOptional(tag.place());
        if(place.isEmpty())
            return DataResult.error(() -> tag.place().getValue() + " is gone");
        WeightedPool<RegistryKey<NpcClass>> nest = place.get().value().nests().get(tag.nest());
        if(nest == null)
            return DataResult.error(() -> tag.place().getValue() + " has no nest " + tag.nest().asString());
        Optional<RegistryEntry<NpcJob>> job = tag.job().flatMap(registries.getOrThrow(DynamicRegistriesME.NPC_JOB)::getOptional);
        if(tag.job().isPresent() && job.isEmpty())
            return DataResult.error(() -> "job " + tag.job().get().getValue() + " is not defined");
        RegistryWrapper.Impl<NpcClass> defined = registries.getOrThrow(DynamicRegistriesME.NPC_CLASS);
        WeightedPool<RegistryKey<NpcClass>> classes = tag.npcClass().map(key -> WeightedPool.of(key)).orElse(nest);
        for(Weighted<RegistryKey<NpcClass>> entry : classes.getEntries())
            if(defined.getOptional(entry.value()).isEmpty())
                return DataResult.error(() -> "class " + entry.value().getValue() + " is not defined");
        return DataResult.success(new Lodging(classes.transform(key -> defined.getOrThrow(key)), job));
    }

    // A job with work, and nothing to work at. The resident still lives there
    public static boolean needsLinks(BedTag tag, Lodging lodging) {
        return tag.links().isEmpty() && lodging.job().filter(job -> job.value().isTrade()).isPresent();
    }

    public static boolean isBedHead(BlockState state) {
        return state.getBlock() instanceof BedBlock && state.get(BedBlock.PART) == BedPart.HEAD;
    }
}
