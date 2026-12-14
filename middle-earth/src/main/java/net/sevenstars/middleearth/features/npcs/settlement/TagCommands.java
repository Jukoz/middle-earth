package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.BedPart;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.argument.RegistryKeyArgumentType;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

// Tags beds and markers in a world, to save into a template with a structure block
public class TagCommands {
    private static final String POS = "pos";
    private static final String PLACE = "place";
    private static final String NEST = "nest";
    private static final String JOB = "job";
    private static final String CLASS = "class";
    private static final String TARGET = "target";

    private static final DynamicCommandExceptionType NOT_BED = new DynamicCommandExceptionType(pos -> Text.translatable(key("not_bed"), pos));
    private static final DynamicCommandExceptionType UNTAGGED = new DynamicCommandExceptionType(pos -> Text.translatable(key("untagged"), pos));
    private static final DynamicCommandExceptionType NOT_MARKER = new DynamicCommandExceptionType(pos -> Text.translatable(key("not_marker"), pos));
    private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(id -> Text.translatable(key("unknown"), id));
    private static final Dynamic2CommandExceptionType NO_NEST = new Dynamic2CommandExceptionType((place, nest) -> Text.translatable(key("no_nest"), place, nest));
    private static final DynamicCommandExceptionType NO_LINK = new DynamicCommandExceptionType(pos -> Text.translatable(key("no_link"), pos));

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        LiteralArgumentBuilder<ServerCommandSource> watch = literal("watch").then(literal("none").executes(context -> edit(context, tag -> withWatch(tag, Optional.empty()))));
        for(BedTag.Watch value : BedTag.Watch.values())
            watch.then(literal(value.asString()).executes(context -> edit(context, tag -> withWatch(tag, Optional.of(value)))));
        var markerPos = argument(POS, BlockPosArgumentType.blockPos());
        for(MarkerKind kind : MarkerKind.values())
            markerPos.then(literal(kind.asString()).executes(context -> marker(context, kind)));

        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .then(literal("bedtag").then(argument(POS, BlockPosArgumentType.blockPos())
                        .then(literal("show").executes(TagCommands::show))
                        .then(literal("clear").executes(TagCommands::clear))
                        .then(literal("set").then(argument(PLACE, RegistryKeyArgumentType.registryKey(DynamicRegistriesME.PLACE))
                                .then(argument(NEST, StringArgumentType.word()).suggests(TagCommands::nests).executes(TagCommands::set))))
                        .then(literal("job")
                                .then(literal("none").executes(context -> edit(context, tag -> withJob(tag, Optional.empty()))))
                                .then(argument(JOB, RegistryKeyArgumentType.registryKey(DynamicRegistriesME.NPC_JOB))
                                        .executes(context -> edit(context, withJob(existing(context, JOB, DynamicRegistriesME.NPC_JOB))))))
                        .then(literal("class")
                                .then(literal("none").executes(context -> edit(context, tag -> withClass(tag, Optional.empty()))))
                                .then(argument(CLASS, RegistryKeyArgumentType.registryKey(DynamicRegistriesME.NPC_CLASS))
                                        .executes(context -> edit(context, withClass(existing(context, CLASS, DynamicRegistriesME.NPC_CLASS))))))
                        .then(watch)
                        .then(literal("link")
                                .then(literal("add").then(argument(TARGET, BlockPosArgumentType.blockPos()).executes(context -> link(context, true))))
                                .then(literal("remove").then(argument(TARGET, BlockPosArgumentType.blockPos()).executes(context -> link(context, false))))
                                .then(literal("clear").executes(context -> edit(context, tag -> withLinks(tag, List.of())))))))
                .then(literal("marker").then(markerPos)));
    }

    private static String key(String name) {
        return "command.%s.npc_tag.%s".formatted(MiddleEarth.MOD_ID, name);
    }

    // The head half, which holds the tag, of the bed at or next to the position
    private static BlockPos head(ServerWorld world, BlockPos pos) throws CommandSyntaxException {
        BlockState state = world.getBlockState(pos);
        if(!(state.getBlock() instanceof BedBlock))
            throw NOT_BED.create(pos.toShortString());
        return state.get(BedBlock.PART) == BedPart.HEAD ? pos : pos.offset(state.get(BedBlock.FACING));
    }

    private static BlockEntity bed(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerWorld world = context.getSource().getWorld();
        BlockPos head = head(world, BlockPosArgumentType.getLoadedBlockPos(context, POS));
        BlockEntity blockEntity = world.getBlockEntity(head);
        if(blockEntity == null)
            throw NOT_BED.create(head.toShortString());
        return blockEntity;
    }

    private static <T> RegistryKey<T> existing(CommandContext<ServerCommandSource> context, String name, RegistryKey<Registry<T>> registry) throws CommandSyntaxException {
        RegistryKey<T> key = RegistryKeyArgumentType.getKey(context, name, registry, UNKNOWN);
        if(!context.getSource().getRegistryManager().getOrThrow(registry).contains(key))
            throw UNKNOWN.create(key.getValue().toString());
        return key;
    }

    private static CompletableFuture<Suggestions> nests(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            RegistryKey<Place> place = RegistryKeyArgumentType.getKey(context, PLACE, DynamicRegistriesME.PLACE, UNKNOWN);
            context.getSource().getRegistryManager().getOrThrow(DynamicRegistriesME.PLACE).getOptionalValue(place)
                    .ifPresent(value -> CommandSource.suggestMatching(value.nests().keySet(), builder));
        } catch(CommandSyntaxException ignored) {
        }
        return builder.buildFuture();
    }

    // Place and nest, keeping the rest of a tag the bed already has. A newly tagged bed is queued, so it gets its resident
    private static int set(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        RegistryKey<Place> place = existing(context, PLACE, DynamicRegistriesME.PLACE);
        String nest = StringArgumentType.getString(context, NEST);
        if(!context.getSource().getRegistryManager().getOrThrow(DynamicRegistriesME.PLACE).getValueOrThrow(place).nests().containsKey(nest))
            throw NO_NEST.create(place.getValue().toString(), nest);
        BlockEntity bed = bed(context);
        BedTag old = bed.getAttached(Residents.BED_TAG);
        BedTag tag = old == null ? new BedTag(place, nest, Optional.empty(), Optional.empty(), List.of(), Optional.empty())
                : new BedTag(place, nest, old.job(), old.npcClass(), old.links(), old.watch());
        save(context, bed, tag);
        if(old == null)
            Residents.load(bed, context.getSource().getWorld());
        return 1;
    }

    private static int edit(CommandContext<ServerCommandSource> context, UnaryOperator<BedTag> change) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        BedTag tag = bed.getAttached(Residents.BED_TAG);
        if(tag == null)
            throw UNTAGGED.create(bed.getPos().toShortString());
        save(context, bed, change.apply(tag));
        return 1;
    }

    private static void save(CommandContext<ServerCommandSource> context, BlockEntity bed, BedTag tag) {
        bed.setAttached(Residents.BED_TAG, tag);
        bed.markDirty();
        context.getSource().sendFeedback(() -> describe(bed, tag), true);
    }

    private static int show(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        BedTag tag = bed.getAttached(Residents.BED_TAG);
        if(tag == null)
            throw UNTAGGED.create(bed.getPos().toShortString());
        context.getSource().sendFeedback(() -> describe(bed, tag), false);
        return 1;
    }

    private static int clear(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        bed.removeAttached(Residents.BED_TAG);
        bed.markDirty();
        context.getSource().sendFeedback(() -> Text.translatable(key("cleared"), bed.getPos().toShortString()), true);
        return 1;
    }

    private static int link(CommandContext<ServerCommandSource> context, boolean add) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        Direction facing = bed.getCachedState().get(BedBlock.FACING);
        BlockPos target = BlockPosArgumentType.getBlockPos(context, TARGET);
        BlockPos offset = BedTag.offset(bed.getPos(), facing, target);
        BedTag tag = bed.getAttached(Residents.BED_TAG);
        if(tag != null && !add && !tag.links().contains(offset))
            throw NO_LINK.create(target.toShortString());
        return edit(context, old -> {
            List<BlockPos> links = new ArrayList<>(old.links());
            if(add && !links.contains(offset))
                links.add(offset);
            else if(!add)
                links.remove(offset);
            return withLinks(old, links);
        });
    }

    private static int marker(CommandContext<ServerCommandSource> context, MarkerKind kind) throws CommandSyntaxException {
        BlockPos pos = BlockPosArgumentType.getLoadedBlockPos(context, POS);
        if(!(context.getSource().getWorld().getBlockEntity(pos) instanceof MarkerBlockEntity marker))
            throw NOT_MARKER.create(pos.toShortString());
        marker.setKind(kind);
        context.getSource().sendFeedback(() -> Text.translatable(key("marker"), pos.toShortString(), kind.asString()), true);
        return 1;
    }

    private static Text describe(BlockEntity bed, BedTag tag) {
        Direction facing = bed.getCachedState().get(BedBlock.FACING);
        String links = tag.links().stream().map(offset -> BedTag.resolve(bed.getPos(), facing, offset).toShortString()).toList().toString();
        return Text.translatable(key("show"), bed.getPos().toShortString(), tag.place().getValue().toString(), tag.word(),
                tag.job().map(job -> job.getValue().toString()).orElse("-"), tag.npcClass().map(npcClass -> npcClass.getValue().toString()).orElse("-"),
                tag.watch().map(BedTag.Watch::asString).orElse("-"), links);
    }

    private static UnaryOperator<BedTag> withJob(RegistryKey<NpcJob> job) {
        return tag -> withJob(tag, Optional.of(job));
    }

    private static BedTag withJob(BedTag tag, Optional<RegistryKey<NpcJob>> job) {
        return new BedTag(tag.place(), tag.word(), job, tag.npcClass(), tag.links(), tag.watch());
    }

    private static UnaryOperator<BedTag> withClass(RegistryKey<NpcClass> npcClass) {
        return tag -> withClass(tag, Optional.of(npcClass));
    }

    private static BedTag withClass(BedTag tag, Optional<RegistryKey<NpcClass>> npcClass) {
        return new BedTag(tag.place(), tag.word(), tag.job(), npcClass, tag.links(), tag.watch());
    }

    private static BedTag withWatch(BedTag tag, Optional<BedTag.Watch> watch) {
        return new BedTag(tag.place(), tag.word(), tag.job(), tag.npcClass(), tag.links(), watch);
    }

    private static BedTag withLinks(BedTag tag, List<BlockPos> links) {
        return new BedTag(tag.place(), tag.word(), tag.job(), tag.npcClass(), List.copyOf(links), tag.watch());
    }
}
