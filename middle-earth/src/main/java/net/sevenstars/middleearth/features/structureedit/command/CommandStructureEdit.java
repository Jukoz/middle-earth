package net.sevenstars.middleearth.features.structureedit.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.server.StructureEditSession;

import java.util.function.Function;
import java.util.stream.Stream;

// The /structedit tree. A handler gives 1 when all was done, 0 when some of it failed, and lets refusals through
public class CommandStructureEdit {
    static final String TEMPLATE = "template";
    static final String STRUCTURE = "structure";
    static final String NAME = "name";
    static final String CORNER = "corner";
    static final String BLOCKS = "blocks";
    static final String SEED = "seed";
    private static final String POOL = "pool";
    private static final String SIZE_X = "x";
    private static final String SIZE_Y = "y";
    private static final String SIZE_Z = "z";
    private static final Vec3i DEFAULT_NEW_SIZE = new Vec3i(16, 8, 16);
    private static final int MAXIMUM_EXPANSION = 64;

    private static final SuggestionProvider<ServerCommandSource> TEMPLATES = (context, builder) ->
            CommandSource.suggestIdentifiers(context.getSource().getServer().getStructureTemplateManager().streamTemplates(), builder);

    private static final SuggestionProvider<ServerCommandSource> STRUCTURES = (context, builder) ->
            CommandSource.suggestIdentifiers(context.getSource().getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getIds(), builder);

    private static final SuggestionProvider<ServerCommandSource> TESTABLE = (context, builder) ->
            CommandSource.suggestIdentifiers(Stream.concat(context.getSource().getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getIds().stream(),
                    context.getSource().getServer().getStructureTemplateManager().streamTemplates()), builder);

    private static final SuggestionProvider<ServerCommandSource> POOL_NAMES = (context, builder) ->
            CommandSource.suggestIdentifiers(context.getSource().getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL).getIds(), builder);

    private static final SuggestionProvider<ServerCommandSource> SECTIONS = (context, builder) ->
            CommandSource.suggestIdentifiers(BuildSections.near(context.getSource().getWorld(), BlockPos.ofFloored(context.getSource().getPosition())).stream().map(BuildSections.Section::template), builder);

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        LiteralArgumentBuilder<ServerCommandSource> expand = CommandManager.literal("expand");
        RequiredArgumentBuilder<ServerCommandSource, Integer> blocks = CommandManager.argument(BLOCKS, IntegerArgumentType.integer(1, MAXIMUM_EXPANSION))
                .executes(context -> SessionCommands.expand(context, null));
        for(Direction side : Direction.values())
            blocks.then(CommandManager.literal(side.asString()).executes(context -> SessionCommands.expand(context, side)));

        dispatcher.register(CommandManager.literal("structedit")
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .then(piece("piece"))
                .then(piece("load"))
                .then(CommandManager.literal(STRUCTURE)
                        .then(identifier(STRUCTURE, STRUCTURES)
                                .executes(context -> SessionCommands.structure(context, null))
                                .then(CommandManager.argument(SEED, LongArgumentType.longArg())
                                        .executes(context -> SessionCommands.structure(context, LongArgumentType.getLong(context, SEED))))))
                .then(CommandManager.literal("gap")
                        .then(CommandManager.argument(BLOCKS, IntegerArgumentType.integer(0, StructureEditSession.MAXIMUM_GAP))
                                .executes(SessionCommands::gap)))
                .then(expand.then(blocks))
                .then(CommandManager.literal("save")
                        .executes(SessionCommands::save)
                        .then(identifier(TEMPLATE, TEMPLATES).executes(SessionCommands::saveSection)))
                .then(CommandManager.literal("close")
                        .executes(SessionCommands::close)
                        .then(CommandManager.literal("absent").executes(SessionCommands::closeAbsent)))
                .then(CommandManager.literal("new")
                        .then(withPlug(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier()), context -> DEFAULT_NEW_SIZE)
                                .then(size(SIZE_X)
                                        .then(size(SIZE_Y)
                                                .then(withPlug(size(SIZE_Z), CommandStructureEdit::sizeOf))))))
                .then(CommandManager.literal("remove")
                        .executes(context -> BuildCommands.remove(context, null))
                        .then(identifier(TEMPLATE, SECTIONS)
                                .executes(context -> BuildCommands.remove(context, identifier(context, TEMPLATE)))))
                .then(CommandManager.literal("noclip").executes(BuildCommands::noClip))
                .then(CommandManager.literal("projection")
                        .then(identifier(TEMPLATE, TEMPLATES)
                                .then(projection("rigid", StructurePool.Projection.RIGID))
                                .then(projection("terrain_matching", StructurePool.Projection.TERRAIN_MATCHING))))
                .then(CommandManager.literal("pools")
                        .then(identifier(TEMPLATE, TEMPLATES).executes(PoolCommands::pools)))
                .then(CommandManager.literal("newstructure")
                        .then(CommandManager.argument(NAME, IdentifierArgumentType.identifier())
                                .then(identifier(TEMPLATE, TEMPLATES)
                                        .then(identifier(STRUCTURE, STRUCTURES).executes(PoolCommands::newStructure)))))
                .then(CommandManager.literal("test")
                        .then(CommandManager.literal("clear").executes(TestCommands::clear))
                        .then(identifier(STRUCTURE, TESTABLE)
                                .executes(context -> TestCommands.test(context, null))
                                .then(CommandManager.argument(SEED, LongArgumentType.longArg())
                                        .executes(context -> TestCommands.test(context, LongArgumentType.getLong(context, SEED)))))));
    }

    private static RequiredArgumentBuilder<ServerCommandSource, Identifier> identifier(String name, SuggestionProvider<ServerCommandSource> suggestions) {
        return CommandManager.argument(name, IdentifierArgumentType.identifier()).suggests(suggestions);
    }

    private static LiteralArgumentBuilder<ServerCommandSource> piece(String name) {
        return CommandManager.literal(name)
                .then(identifier(TEMPLATE, TEMPLATES)
                        .executes(context -> SessionCommands.piece(context, null))
                        .then(CommandManager.argument(CORNER, BlockPosArgumentType.blockPos())
                                .executes(context -> SessionCommands.piece(context,
                                        BlockPosArgumentType.getLoadedBlockPos(context, context.getSource().getPlayerOrThrow().getEntityWorld(), CORNER)))));
    }

    private static RequiredArgumentBuilder<ServerCommandSource, Integer> size(String name) {
        return CommandManager.argument(name, IntegerArgumentType.integer(1, StructureEditing.MAXIMUM_SIZE));
    }

    private static <T extends ArgumentBuilder<ServerCommandSource, T>> T withPlug(T argument, Function<CommandContext<ServerCommandSource>, Vec3i> size) {
        return argument.executes(context -> BuildCommands.create(context, size.apply(context), false))
                .then(CommandManager.literal("plug").executes(context -> BuildCommands.create(context, size.apply(context), true)));
    }

    private static Vec3i sizeOf(CommandContext<ServerCommandSource> context) {
        return new Vec3i(IntegerArgumentType.getInteger(context, SIZE_X), IntegerArgumentType.getInteger(context, SIZE_Y), IntegerArgumentType.getInteger(context, SIZE_Z));
    }

    private static LiteralArgumentBuilder<ServerCommandSource> projection(String name, StructurePool.Projection projection) {
        return CommandManager.literal(name)
                .executes(context -> PoolCommands.projection(context, projection, null))
                .then(identifier(POOL, POOL_NAMES)
                        .executes(context -> PoolCommands.projection(context, projection, identifier(context, POOL))));
    }

    // No namespace means the mod's, not the game's
    static Identifier identifier(CommandContext<ServerCommandSource> context, String argument) {
        Identifier id = IdentifierArgumentType.getIdentifier(context, argument);
        for(ParsedCommandNode<ServerCommandSource> node : context.getNodes()) {
            if(node.getNode() instanceof ArgumentCommandNode<?, ?> && node.getNode().getName().equals(argument) && !node.getRange().get(context.getInput()).contains(":"))
                return MiddleEarth.id(id.getPath());
        }
        return id;
    }

    static void say(CommandContext<ServerCommandSource> context, String text, Object... args) {
        context.getSource().sendFeedback(() -> Text.literal(text.formatted(args)), false);
    }

    static void complain(CommandContext<ServerCommandSource> context, String text, Object... args) {
        context.getSource().sendError(Text.literal(text.formatted(args)));
    }
}
