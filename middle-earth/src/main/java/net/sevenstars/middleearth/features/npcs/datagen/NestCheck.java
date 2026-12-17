package net.sevenstars.middleearth.features.npcs.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BedBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.data.DataProvider;
import net.minecraft.data.DataWriter;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcIdentity;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.RoutineData.Period;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.settlement.BedTag;
import net.sevenstars.middleearth.features.npcs.settlement.MarkerKind;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

// Fails datagen when a shipped bed or marker holds data the game cannot use
public class NestCheck implements DataProvider {
    private static final Logger LOG = LoggerFactory.getLogger("NestCheck");
    // Whether the watch, marker and entity rules fail datagen or only warn
    private static final boolean STRICT = true;
    private static final String MARKER = "middle-earth:structure_marker";
    private static final String BED_TAG = "middle-earth:bed_tag";
    private static final Set<String> MARKER_PROPERTIES = Set.of("facing", "waterlogged");

    private final CompletableFuture<RegistryWrapper.WrapperLookup> registries;

    public NestCheck(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registries) {
        this.registries = registries;
    }

    @Override
    public CompletableFuture<?> run(DataWriter writer) {
        return registries.thenAccept(NestCheck::run);
    }

    @Override
    public String getName() {
        return "Nest check";
    }

    public static void run(RegistryWrapper.WrapperLookup registries) {
        Path root = FabricLoader.getInstance().getModContainer(MiddleEarth.MOD_ID).orElseThrow()
                .findPath("data/" + MiddleEarth.MOD_ID + "/structure").orElseThrow();
        check(root, STRICT, registries);
    }

    // Every template under the folder. The strict rules fail only when asked, and are logged otherwise
    public static void check(Path root, boolean strict, RegistryWrapper.WrapperLookup registries) {
        Set<String> failures = new TreeSet<>();
        Set<String> warnings = new TreeSet<>();
        try(Stream<Path> files = Files.walk(root)) {
            for(Path file : files.filter(path -> path.toString().endsWith(".nbt")).toList())
                check(root.relativize(file).toString(), NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes()), strict ? failures : warnings, failures, registries);
        } catch(IOException e) {
            throw new UncheckedIOException(e);
        }
        if(!warnings.isEmpty()) {
            LOG.warn("{} problems in templates that the strict nest check would fail on", warnings.size());
            warnings.forEach(LOG::debug);
        }
        if(!failures.isEmpty())
            throw new IllegalStateException("Bad bed and marker data:\n" + String.join("\n", failures));
    }

    private static void check(String name, NbtCompound template, Set<String> strictFound, Set<String> failures, RegistryWrapper.WrapperLookup registries) {
        NbtList palette = template.getListOrEmpty("palette");
        if(palette.isEmpty())
            palette = template.getListOrEmpty("palettes").getListOrEmpty(0);
        List<NbtCompound> states = palette.streamCompounds().toList();
        // Vanilla skips a template entity whose id is not registered
        for(NbtCompound entity : template.getListOrEmpty("entities").streamCompounds().toList()) {
            String id = entity.getCompoundOrEmpty("nbt").getString("id", "");
            Identifier identifier = Identifier.tryParse(id);
            if(identifier == null || !Registries.ENTITY_TYPE.containsId(identifier))
                strictFound.add(name + " " + entity.getListOrEmpty("blockPos") + ": the entity id '" + id + "' is not a registered entity type");
        }
        for(NbtCompound block : template.getListOrEmpty("blocks").streamCompounds().toList()) {
            NbtCompound state = states.get(block.getInt("state", 0));
            String at = name + " " + block.getListOrEmpty("pos") + ": ";
            NbtCompound data = block.getCompoundOrEmpty("nbt");
            if(state.getString("Name", "").equals(MARKER)) {
                markerProblems(data).forEach(problem -> strictFound.add(at + problem));
                state.getCompoundOrEmpty("Properties").getKeys().stream().filter(key -> !MARKER_PROPERTIES.contains(key)).sorted()
                        .forEach(key -> strictFound.add(at + "a marker still has the block state property " + key));
            }
            boolean head = Registries.BLOCK.get(Identifier.of(state.getString("Name", ""))) instanceof BedBlock && state.getCompoundOrEmpty("Properties").getString("part", "").equals("head");
            NbtCompound tagData = data.getCompoundOrEmpty("fabric:attachments").getCompound(BED_TAG).orElse(null);
            if(tagData == null)
                continue;
            if(!head) {
                failures.add(at + "a bed tag on something that is not a bed head");
                continue;
            }
            BedTag tag = BedTag.CODEC.parse(NbtOps.INSTANCE, tagData).getOrThrow(message -> new IllegalStateException(name + ": " + message));
            bedProblems(tag, at, strictFound, failures, registries);
        }
    }

    // Data the game cannot use fails; a watch that does not match the classes the nest can roll is strict. A host needs a watch exactly when it can roll
    // a class that is not flagged and keeps shifts, since a flagged class keeps night hours and never reads one
    private static void bedProblems(BedTag tag, String at, Set<String> strictFound, Set<String> failures, RegistryWrapper.WrapperLookup registries) {
        WeightedPool<RegistryKey<NpcClass>> nest = registries.getOrThrow(DynamicRegistriesME.PLACE).getOptional(tag.place()).map(place -> place.value().nests().get(tag.nest())).orElse(null);
        if(nest == null) {
            failures.add(at + tag.place().getValue() + " has no nest " + tag.nest());
            return;
        }
        Optional<NpcJob> job = tag.job().flatMap(registries.getOrThrow(DynamicRegistriesME.NPC_JOB)::getOptional).map(RegistryEntry::value);
        if(tag.job().isPresent() && job.isEmpty()) {
            failures.add(at + "job " + tag.job().get().getValue() + " is not defined");
            return;
        }
        List<RegistryKey<NpcClass>> rolled = tag.npcClass().map(List::of).orElseGet(() -> nest.getEntries().stream().map(Weighted::value).toList());
        RegistryWrapper.Impl<NpcClass> classes = registries.getOrThrow(DynamicRegistriesME.NPC_CLASS);
        boolean shifts = false;
        for(RegistryKey<NpcClass> key : rolled) {
            NpcClass npcClass = classes.getOptional(key).map(RegistryEntry::value).orElse(null);
            if(npcClass == null) {
                failures.add(at + "class " + key.getValue() + " is not defined");
                return;
            }
            shifts |= NpcIdentity.routine(npcClass, job).period() == Period.SHIFTS && !npcClass.shunsSun();
        }
        if(shifts != tag.watch().isPresent())
            strictFound.add(at + (shifts ? "can roll a shift worker but has no watch" : "has a watch but cannot roll a shift worker that reads it"));
    }

    // A marker holds a kind and nothing else for now
    private static List<String> markerProblems(NbtCompound data) {
        List<String> problems = new ArrayList<>();
        data.getKeys().stream().filter(key -> key.startsWith("structure_marker.")).sorted().forEach(key -> problems.add("a marker still has the old key " + key));
        NbtElement kind = data.get("kind");
        if(kind == null || MarkerKind.CODEC.parse(NbtOps.INSTANCE, kind).result().isEmpty())
            problems.add("a marker has no known kind");
        if(data.contains("count"))
            problems.add("a marker has a count, which nothing reads yet");
        return problems;
    }
}
