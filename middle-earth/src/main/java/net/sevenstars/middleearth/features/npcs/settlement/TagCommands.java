package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.argument.RegistryKeyArgumentType;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

// The typed form of the tagging wand: tag beds and markers in a world, to save into a template with a structure block. The rules are in BedTags
public class TagCommands {
    private static final String POS = "pos";
    private static final String PLACE = "place";
    private static final String NEST = "nest";
    private static final String JOB = "job";
    private static final String CLASS = "class";
    private static final String TARGET = "target";
    private static final String RADIUS = "radius";
    private static final int CHECK_RADIUS = 64;
    private static final int CHECK_LINES = 20;

    private static final DynamicCommandExceptionType NOT_MARKER = new DynamicCommandExceptionType(pos -> Text.translatable(BedTags.key("not_marker"), pos));

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        LiteralArgumentBuilder<ServerCommandSource> watch = literal("watch").then(literal("none").executes(context -> edit(context, tag -> tag.withWatch(Optional.empty()))));
        for(BedTag.Watch value : BedTag.Watch.values())
            watch.then(literal(value.asString()).executes(context -> edit(context, tag -> tag.withWatch(Optional.of(value)))));
        var markerPos = argument(POS, BlockPosArgumentType.blockPos());
        for(MarkerKind kind : MarkerKind.values())
            markerPos.then(literal(kind.asString()).executes(context -> marker(context, kind)));

        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .then(literal("bedtag")
                        .then(literal("check").executes(context -> check(context, CHECK_RADIUS))
                                .then(argument(RADIUS, IntegerArgumentType.integer(1, 256)).executes(context -> check(context, IntegerArgumentType.getInteger(context, RADIUS)))))
                        .then(argument(POS, BlockPosArgumentType.blockPos())
                                .then(literal("show").executes(TagCommands::show))
                                .then(literal("clear").executes(TagCommands::clear))
                                .then(literal("set").then(argument(PLACE, RegistryKeyArgumentType.registryKey(DynamicRegistriesME.PLACE))
                                        .then(argument(NEST, StringArgumentType.word()).suggests(TagCommands::nests).executes(TagCommands::set))))
                                .then(literal("job")
                                        .then(literal("none").executes(context -> edit(context, tag -> tag.withJob(Optional.empty()))))
                                        .then(argument(JOB, RegistryKeyArgumentType.registryKey(DynamicRegistriesME.NPC_JOB)).executes(context -> {
                                            var job = existing(context, JOB, DynamicRegistriesME.NPC_JOB);
                                            return edit(context, tag -> tag.withJob(Optional.of(job)));
                                        })))
                                .then(literal("class")
                                        .then(literal("none").executes(context -> edit(context, tag -> tag.withClass(Optional.empty()))))
                                        .then(argument(CLASS, RegistryKeyArgumentType.registryKey(DynamicRegistriesME.NPC_CLASS)).executes(TagCommands::setClass)))
                                .then(watch)
                                .then(literal("link")
                                        .then(literal("add").then(argument(TARGET, BlockPosArgumentType.blockPos()).executes(context -> link(context, true))))
                                        .then(literal("remove").then(argument(TARGET, BlockPosArgumentType.blockPos()).executes(context -> link(context, false))))
                                        .then(literal("clear").executes(context -> edit(context, tag -> tag.withLinks(List.of())))))))
                .then(literal("marker").then(markerPos)));
    }

    private static BlockEntity bed(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return BedTags.bedAt(context.getSource().getWorld(), BlockPosArgumentType.getLoadedBlockPos(context, POS));
    }

    // A bare name such as smith reads as minecraft:smith; every one of these is the mod's
    private static <T> RegistryKey<T> existing(CommandContext<ServerCommandSource> context, String name, RegistryKey<Registry<T>> registry) throws CommandSyntaxException {
        RegistryKey<T> key = RegistryKeyArgumentType.getKey(context, name, registry, BedTags.UNKNOWN);
        var entries = context.getSource().getRegistryManager().getOrThrow(registry);
        if(!entries.contains(key) && key.getValue().getNamespace().equals(Identifier.DEFAULT_NAMESPACE))
            key = RegistryKey.of(registry, MiddleEarth.id(key.getValue().getPath()));
        if(!entries.contains(key))
            throw BedTags.UNKNOWN.create(key.getValue().toString());
        return key;
    }

    private static CompletableFuture<Suggestions> nests(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            RegistryKey<Place> place = existing(context, PLACE, DynamicRegistriesME.PLACE);
            context.getSource().getRegistryManager().getOrThrow(DynamicRegistriesME.PLACE).getOptionalValue(place)
                    .ifPresent(value -> CommandSource.suggestMatching(value.nests().keySet().stream().map(Nest::asString), builder));
        } catch(CommandSyntaxException ignored) {
        }
        return builder.buildFuture();
    }

    private static int reply(CommandContext<ServerCommandSource> context, BlockEntity bed, BedTag tag) {
        context.getSource().sendFeedback(() -> BedTags.describe(bed, tag), true);
        return 1;
    }

    private static int set(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        Optional<BedTag> before = BedTags.tag(bed);
        BedTag tag = BedTags.place(context.getSource().getWorld(), bed, existing(context, PLACE, DynamicRegistriesME.PLACE), BedTags.parseNest(StringArgumentType.getString(context, NEST)));
        BedTags.dropped(before, tag).ifPresent(text -> context.getSource().sendFeedback(() -> text, false));
        return reply(context, bed, tag);
    }

    private static int edit(CommandContext<ServerCommandSource> context, UnaryOperator<BedTag> change) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        return reply(context, bed, BedTags.edit(bed, change));
    }

    // A class none of the place's nests can roll is allowed, as an override, but said
    private static int setClass(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        RegistryKey<NpcClass> npcClass = existing(context, CLASS, DynamicRegistriesME.NPC_CLASS);
        BlockEntity bed = bed(context);
        BedTag tag = BedTags.edit(bed, old -> old.withClass(Optional.of(npcClass)));
        if(!BedTags.rolls(context.getSource().getRegistryManager(), tag.place(), npcClass))
            context.getSource().sendFeedback(() -> Text.translatable(BedTags.key("foreign_class"), BedTags.pretty(npcClass), BedTags.pretty(tag.place())).formatted(Formatting.GOLD), false);
        return reply(context, bed, tag);
    }

    private static int link(CommandContext<ServerCommandSource> context, boolean add) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        return reply(context, bed, BedTags.link(bed, BlockPosArgumentType.getBlockPos(context, TARGET), add));
    }

    private static int show(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        BedTag tag = BedTags.tagOrThrow(bed);
        context.getSource().sendFeedback(() -> BedTags.describe(bed, tag), false);
        return 1;
    }

    private static int clear(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        BlockEntity bed = bed(context);
        BedTags.clear(bed);
        context.getSource().sendFeedback(() -> Text.translatable(BedTags.key("cleared"), bed.getPos().toShortString()), true);
        return 1;
    }

    private static int marker(CommandContext<ServerCommandSource> context, MarkerKind kind) throws CommandSyntaxException {
        BlockPos pos = BlockPosArgumentType.getLoadedBlockPos(context, POS);
        if(!(context.getSource().getWorld().getBlockEntity(pos) instanceof MarkerBlockEntity marker))
            throw NOT_MARKER.create(pos.toShortString());
        marker.setKind(kind);
        context.getSource().sendFeedback(() -> Text.translatable(BedTags.key("marker"), pos.toShortString(), kind.asString()), true);
        return 1;
    }

    // Beds near the caller that nobody will live in, and job beds with nowhere to work. Each line puts a teleport in the chat box
    private static int check(CommandContext<ServerCommandSource> context, int radius) {
        ServerWorld world = context.getSource().getWorld();
        List<BlockEntity> beds = BedTags.bedHeads(world, BlockPos.ofFloored(context.getSource().getPosition()), radius);
        List<Text> found = beds.stream().flatMap(bed -> problem(world, bed).stream()).toList();
        context.getSource().sendFeedback(() -> found.isEmpty() ? Text.translatable(BedTags.key("check_none"), beds.size(), radius).formatted(Formatting.GREEN)
                : Text.translatable(BedTags.key("check"), found.size(), beds.size(), radius), false);
        found.stream().limit(CHECK_LINES).forEach(line -> context.getSource().sendFeedback(() -> line, false));
        if(found.size() > CHECK_LINES)
            context.getSource().sendFeedback(() -> Text.translatable(BedTags.key("check_more"), found.size() - CHECK_LINES), false);
        return found.size();
    }

    private static Optional<Text> problem(ServerWorld world, BlockEntity bed) {
        Optional<BedTag> tag = BedTags.tag(bed);
        Optional<String> unusable = tag.flatMap(value -> BedTags.unusable(world.getRegistryManager(), value));
        if(tag.isPresent() && unusable.isEmpty() && !BedTags.needsLinks(world.getRegistryManager(), tag.get()))
            return Optional.empty();
        BlockPos pos = bed.getPos();
        String teleport = "/tp @s %d %d %d".formatted(pos.getX(), pos.getY() + 1, pos.getZ());
        Text what = tag.isEmpty() ? Text.translatable(BedTags.key("check_untagged")).formatted(Formatting.RED)
                : unusable.isPresent() ? Text.translatable(BedTags.key("check_unusable"), BedTags.summary(tag.get()), unusable.get()).formatted(Formatting.RED)
                : Text.translatable(BedTags.key("check_no_links"), BedTags.summary(tag.get())).formatted(Formatting.GOLD);
        return Optional.of(Text.literal(pos.toShortString() + "  ").formatted(Formatting.AQUA).append(what)
                .styled(style -> style.withClickEvent(new ClickEvent.SuggestCommand(teleport)).withHoverEvent(new HoverEvent.ShowText(Text.literal(teleport)))));
    }
}
