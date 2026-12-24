package net.sevenstars.middleearth.features.npcs.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.data.DataProvider;
import net.minecraft.data.DataWriter;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcBlocks;
import net.sevenstars.middleearth.features.npcs.NpcIdentity;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.pathing.Openable;
import net.sevenstars.middleearth.features.npcs.settlement.BedTag;
import net.sevenstars.middleearth.features.npcs.settlement.BedTags;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Fails datagen when a shipped bed or marker holds data the game cannot use
public class NestCheck implements DataProvider {
    // Beds meant to have a trade and nowhere to work at it
    private static final Set<String> IDLE = Set.of("longbeards/house.nbt [3,1,6]: ");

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
        check(FabricLoader.getInstance().getModContainer(MiddleEarth.MOD_ID).orElseThrow()
                .findPath("data/" + MiddleEarth.MOD_ID + "/structure").orElseThrow(), registries);
    }

    // Every template under the folder
    public static void check(Path root, RegistryWrapper.WrapperLookup registries) {
        Set<String> failures = new TreeSet<>();
        try(Stream<Path> files = Files.walk(root)) {
            for(Path file : files.filter(path -> path.toString().endsWith(".nbt")).toList())
                check(root.relativize(file).toString(), NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes()), failures, registries);
        } catch(IOException e) {
            throw new UncheckedIOException(e);
        }
        if(!failures.isEmpty())
            throw new IllegalStateException("Bad bed and marker data:\n" + String.join("\n", failures));
    }

    private static void check(String name, NbtCompound template, Set<String> failures, RegistryWrapper.WrapperLookup registries) {
        NbtList palette = template.getListOrEmpty("palette");
        if(palette.isEmpty())
            palette = template.getListOrEmpty("palettes").getListOrEmpty(0);
        List<BlockState> states = palette.streamCompounds().map(entry -> NbtHelper.toBlockState(Registries.BLOCK, entry)).toList();
        // Vanilla skips a template entity whose id is not registered
        for(NbtCompound entity : template.getListOrEmpty("entities").streamCompounds().toList()) {
            String id = entity.getCompoundOrEmpty("nbt").getString("id", "");
            Identifier identifier = Identifier.tryParse(id);
            if(identifier == null || !Registries.ENTITY_TYPE.containsId(identifier))
                failures.add(name + " " + entity.getListOrEmpty("blockPos") + ": the entity id '" + id + "' is not a registered entity type");
        }
        List<NbtCompound> blocks = template.getListOrEmpty("blocks").streamCompounds().toList();
        Map<BlockPos, BlockState> cells = blocks.stream().collect(Collectors.toMap(NestCheck::cell, block -> states.get(block.getInt("state", 0)), (first, second) -> second));
        Set<BlockPos> markable = new HashSet<>();
        cells.forEach((pos, state) -> {
            Openable opening = Openable.of(state, cells.getOrDefault(pos.down(), Blocks.AIR.getDefaultState()));
            // An npc opens a door by its lower half
            if(opening != null && state.get(DoorBlock.HALF, DoubleBlockHalf.LOWER) == DoubleBlockHalf.LOWER)
                opening.markerCells(pos, state).forEach(markable::add);
        });
        for(NbtCompound block : blocks) {
            BlockPos pos = cell(block);
            BlockState state = cells.get(pos);
            String at = name + " " + block.getListOrEmpty("pos") + ": ";
            NbtCompound data = block.getCompoundOrEmpty("nbt");
            if(state.isOf(NpcBlocks.OFF_LIMITS) && !markable.contains(pos))
                failures.add(at + "off limits beside nothing an npc opens");
            NbtCompound tagData = data.getCompoundOrEmpty("fabric:attachments").getCompound(Residents.BED_TAG.identifier().toString()).orElse(null);
            if(tagData == null)
                continue;
            if(!BedTags.isBedHead(state)) {
                failures.add(at + "a bed tag on something that is not a bed head");
                continue;
            }
            BedTag tag = BedTag.CODEC.parse(NbtOps.INSTANCE, tagData).getOrThrow(message -> new IllegalStateException(name + ": " + message));
            bedProblems(tag, at, failures, registries);
        }
    }

    private static BlockPos cell(NbtCompound block) {
        NbtList pos = block.getListOrEmpty("pos");
        return new BlockPos(pos.getInt(0, 0), pos.getInt(1, 0), pos.getInt(2, 0));
    }

    // Data the game cannot use fails, and so does a job with nowhere to do its work, and a watch that does not match the classes the nest can roll.
    // A host needs a watch exactly when it can roll a class that is not flagged and keeps shifts, since a flagged class keeps night hours and never reads one
    private static void bedProblems(BedTag tag, String at, Set<String> failures, RegistryWrapper.WrapperLookup registries) {
        Optional<String> unusable = BedTags.unusable(registries, tag);
        if(unusable.isPresent()) {
            failures.add(at + unusable.get());
            return;
        }
        if(BedTags.needsLinks(registries, tag) && !IDLE.contains(at))
            failures.add(at + "a " + tag.job().orElseThrow().getValue().getPath() + " with no link to work at");
        Optional<NpcJob> job = BedTags.job(registries, tag).map(RegistryEntry::value);
        RegistryWrapper.Impl<NpcClass> registry = registries.getOrThrow(DynamicRegistriesME.NPC_CLASS);
        List<NpcClass> classes = BedTags.classes(tag, BedTags.nest(registries, tag).orElseThrow()).stream().map(key -> registry.getOrThrow(key).value()).toList();
        boolean shifts = classes.stream().anyMatch(npcClass -> NpcIdentity.routine(npcClass, job) == Routine.SHIFTS && !npcClass.shunsSun());
        if(!tag.links().isEmpty() && classes.stream().allMatch(npcClass -> NpcIdentity.isGuard(npcClass, job)))
            failures.add(at + "links a guard, whose posts are blocks on the floor");
        if(shifts != tag.watch().isPresent())
            failures.add(at + (shifts ? "can roll a shift worker but has no watch" : "has a watch but cannot roll a shift worker that reads it"));
    }
}
