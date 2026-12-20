package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.BedPart;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.StationKind;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

// Every rule for reading and editing a bed's tag, shared by the commands, the wand, its labels and the debug lines
public class BedTags {
    // Farther than this from its bed a link is refused, as a misclick
    public static final int LINK_REACH = 32;

    public static final DynamicCommandExceptionType NOT_BED = new DynamicCommandExceptionType(pos -> Text.translatable(key("not_bed"), pos));
    public static final DynamicCommandExceptionType UNTAGGED = new DynamicCommandExceptionType(pos -> Text.translatable(key("untagged"), pos));
    public static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(id -> Text.translatable(key("unknown"), id));
    public static final Dynamic2CommandExceptionType NO_NEST = new Dynamic2CommandExceptionType((place, nest) -> Text.translatable(key("no_nest"), place, nest));
    public static final DynamicCommandExceptionType TOO_FAR = new DynamicCommandExceptionType(reach -> Text.translatable(key("too_far"), reach));
    public static final DynamicCommandExceptionType LINKED = new DynamicCommandExceptionType(pos -> Text.translatable(key("already_linked"), pos));
    public static final DynamicCommandExceptionType NO_LINK = new DynamicCommandExceptionType(pos -> Text.translatable(key("no_link"), pos));

    public static String key(String name) {
        return "command.%s.npc_tag.%s".formatted(MiddleEarth.MOD_ID, name);
    }

    // The head half, which holds the tag, of the bed at or next to the position
    public static BlockEntity bedAt(ServerWorld world, BlockPos pos) throws CommandSyntaxException {
        BlockState state = world.getBlockState(pos);
        if(!(state.getBlock() instanceof BedBlock))
            throw NOT_BED.create(pos.toShortString());
        BlockPos head = state.get(BedBlock.PART) == BedPart.HEAD ? pos : pos.offset(state.get(BedBlock.FACING));
        BlockEntity bed = world.getBlockEntity(head);
        if(bed == null)
            throw NOT_BED.create(head.toShortString());
        return bed;
    }

    public static Optional<BedTag> tag(BlockEntity bed) {
        return Optional.ofNullable(bed.getAttached(Residents.BED_TAG));
    }

    public static BedTag tagOrThrow(BlockEntity bed) throws CommandSyntaxException {
        BedTag tag = bed.getAttached(Residents.BED_TAG);
        if(tag == null)
            throw UNTAGGED.create(bed.getPos().toShortString());
        return tag;
    }

    private static Direction facing(BlockEntity bed) {
        return bed.getCachedState().get(BedBlock.FACING);
    }

    // The bed's links where they are in the world
    public static List<BlockPos> links(BlockEntity bed, BedTag tag) {
        return tag.links(bed.getPos(), facing(bed));
    }

    // Place and nest, keeping the rest of a tag the bed already has but a class override the new place never rolls
    public static BedTag place(ServerWorld world, BlockEntity bed, RegistryKey<Place> place, Nest nest) throws CommandSyntaxException {
        Place found = world.getRegistryManager().getOrThrow(DynamicRegistriesME.PLACE).getOptionalValue(place)
                .orElseThrow(() -> UNKNOWN.create(place.getValue().toString()));
        if(!found.nests().containsKey(nest))
            throw NO_NEST.create(pretty(place), nest.asString());
        BedTag tag = tag(bed).map(old -> old.withPlace(place, nest)).orElseGet(() -> new BedTag(place, nest, Optional.empty(), Optional.empty(), List.of(), Optional.empty()));
        if(tag.npcClass().filter(npcClass -> !found.rolls(npcClass)).isPresent())
            tag = tag.withClass(Optional.empty());
        save(bed, tag);
        return tag;
    }

    public static Nest parseNest(String name) throws CommandSyntaxException {
        Nest nest = Nest.CODEC.byId(name);
        if(nest == null)
            throw UNKNOWN.create(name);
        return nest;
    }

    // What the builder is told when a move took the bed's class override with it
    public static Optional<Text> dropped(Optional<BedTag> before, BedTag after) {
        return before.flatMap(BedTag::npcClass).filter(npcClass -> after.npcClass().isEmpty())
                .map(npcClass -> Text.translatable(key("class_dropped"), pretty(npcClass)).formatted(Formatting.GOLD));
    }

    public static BedTag edit(BlockEntity bed, UnaryOperator<BedTag> change) throws CommandSyntaxException {
        BedTag changed = change.apply(tagOrThrow(bed));
        save(bed, changed);
        return changed;
    }

    // The tag goes, and its resident with it
    public static void clear(BlockEntity bed) {
        bed.removeAttached(Residents.BED_TAG);
        bed.markDirty();
        if(bed.getWorld() instanceof ServerWorld world)
            Residents.release(world, bed.getPos());
    }

    // Adds the link, or with add false takes it away. A link the bed already has, or lacks, is refused
    public static BedTag link(BlockEntity bed, BlockPos target, boolean add) throws CommandSyntaxException {
        BedTag tag = tagOrThrow(bed);
        BlockPos offset = BedTag.offset(bed.getPos(), facing(bed), target);
        List<BlockPos> links = new ArrayList<>(tag.links());
        if(add) {
            if(!bed.getPos().isWithinDistance(target, LINK_REACH))
                throw TOO_FAR.create(LINK_REACH);
            if(links.contains(offset))
                throw LINKED.create(target.toShortString());
            links.add(offset);
        } else if(!links.remove(offset))
            throw NO_LINK.create(target.toShortString());
        return edit(bed, old -> old.withLinks(links));
    }

    // Adds the link, or takes it away when the bed already has it. True when it was added
    public static boolean toggleLink(BlockEntity bed, BlockPos target) throws CommandSyntaxException {
        boolean add = !links(bed, tagOrThrow(bed)).contains(target);
        link(bed, target, add);
        return add;
    }

    // Every write releases the resident and queues the bed, so the resident is rebuilt from the tag
    private static void save(BlockEntity bed, BedTag tag) {
        bed.setAttached(Residents.BED_TAG, tag);
        bed.markDirty();
        if(bed.getWorld() instanceof ServerWorld world) {
            Residents.release(world, bed.getPos());
            Residents.load(bed, world);
        }
    }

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

    public static List<StationKind> stations(RegistryWrapper.WrapperLookup registries, BedTag tag) {
        return job(registries, tag).map(job -> job.value().stations()).orElse(List.of());
    }

    // A job that works at stations, and nothing to work at. The resident still lives there
    public static boolean needsLinks(RegistryWrapper.WrapperLookup registries, BedTag tag) {
        return tag.links().isEmpty() && !stations(registries, tag).isEmpty();
    }

    public static boolean rolls(RegistryWrapper.WrapperLookup registries, RegistryKey<Place> place, RegistryKey<NpcClass> npcClass) {
        return registries.getOrThrow(DynamicRegistriesME.PLACE).getOptional(place).map(found -> found.value().rolls(npcClass)).orElse(false);
    }

    // The loaded block entities within the radius
    public static List<BlockEntity> blockEntitiesNear(ServerWorld world, BlockPos center, int radius) {
        List<BlockEntity> found = new ArrayList<>();
        for(int cx = (center.getX() - radius) >> 4; cx <= (center.getX() + radius) >> 4; cx++)
            for(int cz = (center.getZ() - radius) >> 4; cz <= (center.getZ() + radius) >> 4; cz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
                if(chunk != null)
                    chunk.getBlockEntities().values().stream().filter(blockEntity -> blockEntity.getPos().isWithinDistance(center, radius)).forEach(found::add);
            }
        return found;
    }

    public static boolean isBedHead(BlockEntity blockEntity) {
        return isBedHead(blockEntity.getCachedState());
    }

    public static boolean isBedHead(BlockState state) {
        return state.getBlock() instanceof BedBlock && state.get(BedBlock.PART) == BedPart.HEAD;
    }

    // The head halves of the loaded beds within the radius
    public static List<BlockEntity> bedHeads(ServerWorld world, BlockPos center, int radius) {
        return blockEntitiesNear(world, center, radius).stream().filter(BedTags::isBedHead).toList();
    }

    // Short enough for the action bar: worker / smith (dale village)
    public static String summary(BedTag tag) {
        return tag.nest().asString() + tag.job().map(job -> " / " + pretty(job)).orElse("") + " (" + pretty(tag.place()) + ")";
    }

    // An id as a builder reads it: stables_master is stables master
    public static String pretty(RegistryKey<?> key) {
        return key.getValue().getPath().replace('_', ' ');
    }

    public static Text describe(BlockEntity bed, BedTag tag) {
        String links = links(bed, tag).stream().map(BlockPos::toShortString).reduce((a, b) -> a + "  |  " + b).orElse("none");
        var text = Text.translatable(key("show"), bed.getPos().toShortString(), summary(tag), links);
        tag.watch().ifPresent(watch -> text.append(Text.translatable(key("show_watch"), watch.asString())));
        tag.npcClass().ifPresent(npcClass -> text.append(Text.translatable(key("show_class"), pretty(npcClass))));
        return text;
    }
}
