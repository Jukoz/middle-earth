package net.sevenstars.middleearth.features.npcs.settlement;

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

import java.util.List;
import java.util.Optional;

// What a bed tag means in the data the game has
public class BedTags {
    public static Optional<WeightedPool<RegistryKey<NpcClass>>> nest(RegistryWrapper.WrapperLookup registries, BedTag tag) {
        return registries.getOrThrow(DynamicRegistriesME.PLACE).getOptional(tag.place()).map(place -> place.value().nests().get(tag.nest()));
    }

    // Empty for no job, and for a job the data does not have
    public static Optional<RegistryEntry<NpcJob>> job(RegistryWrapper.WrapperLookup registries, BedTag tag) {
        return tag.job().flatMap(registries.getOrThrow(DynamicRegistriesME.NPC_JOB)::getOptional);
    }

    // The classes the bed can give: its override, or whatever the nest rolls
    public static List<RegistryKey<NpcClass>> classes(BedTag tag, WeightedPool<RegistryKey<NpcClass>> nest) {
        return tag.npcClass().map(List::of).orElseGet(() -> nest.getEntries().stream().map(Weighted::value).toList());
    }

    // Why nobody can live here: the first of the place, nest, job and the classes it can give that the data does not have
    public static Optional<String> unusable(RegistryWrapper.WrapperLookup registries, BedTag tag) {
        if(registries.getOrThrow(DynamicRegistriesME.PLACE).getOptional(tag.place()).isEmpty())
            return Optional.of(tag.place().getValue() + " is gone");
        Optional<WeightedPool<RegistryKey<NpcClass>>> nest = nest(registries, tag);
        if(nest.isEmpty())
            return Optional.of(tag.place().getValue() + " has no nest " + tag.nest().asString());
        if(tag.job().isPresent() && job(registries, tag).isEmpty())
            return Optional.of("job " + tag.job().get().getValue() + " is not defined");
        RegistryWrapper.Impl<NpcClass> defined = registries.getOrThrow(DynamicRegistriesME.NPC_CLASS);
        return classes(tag, nest.get()).stream().filter(key -> defined.getOptional(key).isEmpty()).findFirst().map(key -> "class " + key.getValue() + " is not defined");
    }

    // A job with work, and nothing to work at. The resident still lives there
    public static boolean needsLinks(RegistryWrapper.WrapperLookup registries, BedTag tag) {
        return tag.links().isEmpty() && job(registries, tag).flatMap(job -> job.value().work()).isPresent();
    }

    public static boolean isBedHead(BlockState state) {
        return state.getBlock() instanceof BedBlock && state.get(BedBlock.PART) == BedPart.HEAD;
    }
}
