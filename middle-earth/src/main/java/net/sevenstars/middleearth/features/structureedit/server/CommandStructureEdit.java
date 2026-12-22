package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import net.minecraft.block.Blocks;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.Vec3i;
import net.minecraft.block.Block;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.gen.structure.Structure;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.registry.Registry;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.block.JigsawBlock;
import net.minecraft.block.entity.JigsawBlockEntity;
import net.minecraft.block.enums.Orientation;
import net.minecraft.structure.pool.StructurePools;
import com.google.gson.JsonParseException;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import java.util.HashMap;
import java.util.Map;

public class CommandStructureEdit {
    private static final String COMMAND = "structedit";
    private static final String LOAD = "load";
    private static final String SAVE = "save";
    private static final String TEMPLATE = "template";
    private static final String STRUCTURE = "structure";
    private static final String PIECE = "piece";
    private static final String CORNER = "corner";
    private static final String SEED = "seed";
    private static final String CLOSE = "close";
    private static final String REMOVE = "remove";
    private static final String NO_CLIP = "noclip";
    private static final String POOLS = "pools";
    private static final String NEW_STRUCTURE = "newstructure";
    private static final String NAME = "name";
    private static final String NEW = "new";
    private static final String PLUG = "plug";
    private static final String SIZE_X = "x";
    private static final String SIZE_Y = "y";
    private static final String SIZE_Z = "z";
    private static final Vec3i DEFAULT_NEW_SIZE = new Vec3i(16, 8, 16);
    private static final String PROJECTION = "projection";
    private static final String RIGID = "rigid";
    private static final String TERRAIN_MATCHING = "terrain_matching";
    private static final String POOL = "pool";
    private static final String TEST = "test";
    private static final String CLEAR = "clear";
    private static final String GAP = "gap";
    private static final String EXPAND = "expand";
    private static final String BLOCKS = "blocks";
    private static final int MAXIMUM_EXPANSION = 64;
    // Degrees from level
    private static final float LOOKING_UP = 45;
    private static final int DISTANCE_IN_FRONT = 3;
    // Vanilla saves from one block above the structure block
    private static final BlockPos SAVE_OFFSET = new BlockPos(0, 1, 0);

    private static final SuggestionProvider<ServerCommandSource> TEMPLATES = (context, builder) ->
            CommandSource.suggestIdentifiers(context.getSource().getServer().getStructureTemplateManager().streamTemplates(), builder);

    private static final SuggestionProvider<ServerCommandSource> STRUCTURES = (context, builder) ->
            CommandSource.suggestIdentifiers(context.getSource().getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getIds(), builder);

    private static final SuggestionProvider<ServerCommandSource> SECTIONS = (context, builder) ->
            CommandSource.suggestMatching(BuildSections.near(context.getSource().getWorld(), BlockPos.ofFloored(context.getSource().getPosition())).stream().map(BuildSections.Section::name), builder);

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal(COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .then(CommandManager.literal(LOAD)
                        .then(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier())
                                .suggests(TEMPLATES)
                                .executes(CommandStructureEdit::load)))
                .then(CommandManager.literal(PIECE)
                        .then(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier())
                                .suggests(TEMPLATES)
                                .executes(context -> loadPiece(context, null))
                                .then(CommandManager.argument(CORNER, BlockPosArgumentType.blockPos())
                                        .executes(context -> loadPiece(context, BlockPosArgumentType.getLoadedBlockPos(context, CORNER))))))
                .then(CommandManager.literal(STRUCTURE)
                        .then(CommandManager.argument(STRUCTURE, IdentifierArgumentType.identifier())
                                .suggests(STRUCTURES)
                                .executes(context -> loadStructure(context, null))
                                .then(CommandManager.argument(SEED, LongArgumentType.longArg())
                                        .executes(context -> loadStructure(context, LongArgumentType.getLong(context, SEED))))))
                .then(CommandManager.literal(CLOSE).executes(CommandStructureEdit::close))
                .then(CommandManager.literal(REMOVE)
                        .executes(context -> remove(context, null))
                        .then(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier())
                                .suggests(SECTIONS)
                                .executes(context -> remove(context, identifier(context, TEMPLATE)))))
                .then(CommandManager.literal(NO_CLIP).executes(CommandStructureEdit::noClip))
                .then(CommandManager.literal(POOLS)
                        .then(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier())
                                .suggests(TEMPLATES)
                                .executes(CommandStructureEdit::pools)))
                .then(CommandManager.literal(NEW_STRUCTURE)
                        .then(CommandManager.argument(NAME, IdentifierArgumentType.identifier())
                                .then(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier())
                                        .suggests(TEMPLATES)
                                        .then(CommandManager.argument(STRUCTURE, IdentifierArgumentType.identifier())
                                                .suggests(STRUCTURES)
                                                .executes(CommandStructureEdit::newStructure)))))
                .then(CommandManager.literal(NEW)
                        .then(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier())
                                .executes(context -> create(context, DEFAULT_NEW_SIZE, false))
                                .then(CommandManager.literal(PLUG).executes(context -> create(context, DEFAULT_NEW_SIZE, true)))
                                .then(CommandManager.argument(SIZE_X, IntegerArgumentType.integer(1, StructureEditing.MAXIMUM_SIZE))
                                        .then(CommandManager.argument(SIZE_Y, IntegerArgumentType.integer(1, StructureEditing.MAXIMUM_SIZE))
                                                .then(CommandManager.argument(SIZE_Z, IntegerArgumentType.integer(1, StructureEditing.MAXIMUM_SIZE))
                                                        .executes(context -> create(context, sizeOf(context), false))
                                                        .then(CommandManager.literal(PLUG).executes(context -> create(context, sizeOf(context), true))))))))
                .then(CommandManager.literal(PROJECTION)
                        .then(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier())
                                .suggests(TEMPLATES)
                                .then(projection(RIGID, StructurePool.Projection.RIGID))
                                .then(projection(TERRAIN_MATCHING, StructurePool.Projection.TERRAIN_MATCHING))))
                .then(CommandManager.literal(TEST)
                        .then(CommandManager.literal(CLEAR).executes(CommandStructureEdit::clearTest))
                        .then(CommandManager.argument(STRUCTURE, IdentifierArgumentType.identifier())
                                .suggests(STRUCTURES)
                                .executes(context -> test(context, null))
                                .then(CommandManager.argument(SEED, LongArgumentType.longArg())
                                        .executes(context -> test(context, LongArgumentType.getLong(context, SEED))))))
                .then(CommandManager.literal(GAP)
                        .then(CommandManager.argument(BLOCKS, IntegerArgumentType.integer(0, StructureEditSession.MAXIMUM_GAP))
                                .executes(CommandStructureEdit::gap)))
                .then(CommandManager.literal(EXPAND)
                        .then(CommandManager.argument(BLOCKS, IntegerArgumentType.integer(1, MAXIMUM_EXPANSION))
                                .executes(context -> expand(context, null))
                                .then(CommandManager.literal("up").executes(context -> expand(context, Direction.UP)))
                                .then(CommandManager.literal("down").executes(context -> expand(context, Direction.DOWN)))
                                .then(CommandManager.literal("north").executes(context -> expand(context, Direction.NORTH)))
                                .then(CommandManager.literal("south").executes(context -> expand(context, Direction.SOUTH)))
                                .then(CommandManager.literal("east").executes(context -> expand(context, Direction.EAST)))
                                .then(CommandManager.literal("west").executes(context -> expand(context, Direction.WEST)))))
                .then(CommandManager.literal(SAVE)
                        .executes(context -> save(context, null))
                        .then(CommandManager.argument(TEMPLATE, IdentifierArgumentType.identifier())
                                .suggests(TEMPLATES)
                                .executes(context -> save(context, identifier(context, TEMPLATE))))));
    }

    // No seed rolls one and reports it, so the same pieces can be loaded again
    private static int loadStructure(CommandContext<ServerCommandSource> context, @Nullable Long seed) throws CommandSyntaxException {
        Identifier id = identifier(context, STRUCTURE);
        return loadStructure(context.getSource(), id, seed != null ? seed : context.getSource().getWorld().getRandom().nextLong());
    }

    private static int loadStructure(ServerCommandSource source, Identifier id, long seed) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = source.getWorld();
        RegistryEntry<Structure> structure = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getEntry(id).orElse(null);
        if(structure == null) {
            source.sendError(Text.literal("No structure " + id));
            return 0;
        }
        if(hasUnsaved(source, player))
            return 0;
        StructureEditSession session = StructureEditSession.load(world, player.getUuid(), structure, id, seed, size -> originInFront(player, size));
        if(session == null) {
            source.sendError(Text.literal("Could not put %s together from the seed %d. Another seed may do, and only structures made of jigsaw pieces can be loaded".formatted(id, seed)));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("Loaded %s from the seed %d: %d pieces, %d blocks apart. The world stands still until /%s %s. /%s %s writes the pieces that were changed. /%s %s %s %d shows it put together"
                .formatted(id, seed, session.getPieces().size(), SessionStore.of(source.getServer()).gapOf(player.getUuid()), COMMAND, CLOSE, COMMAND, SAVE, COMMAND, TEST, id, seed)), false);
        return 1;
    }

    private static boolean hasUnsaved(ServerCommandSource source, ServerPlayerEntity player) {
        StructureEditSession before = SessionStore.of(source.getServer()).get(player.getUuid());
        if(before == null || !before.hasChanges(source.getServer()))
            return false;
        source.sendError(Text.literal("The pieces of %s have changes that are not saved. /%s %s them or /%s %s first".formatted(before.getStructure(), COMMAND, SAVE, COMMAND, CLOSE)));
        return true;
    }

    private static int loadPiece(CommandContext<ServerCommandSource> context, @Nullable BlockPos given) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = source.getWorld();
        Identifier id = identifier(context, TEMPLATE);
        if(hasUnsaved(source, player))
            return 0;
        StructureTemplate template = world.getStructureTemplateManager().getTemplate(id).orElse(null);
        if(template == null) {
            source.sendError(Text.literal("No structure template " + id));
            return 0;
        }
        BlockPos corner = given != null ? given : originInFront(player, template.getSize());
        StructureEditSession.loadPiece(world, player.getUuid(), id, template, corner);
        source.sendFeedback(() -> Text.literal("Loaded %s from %s. The world stands still until /%s %s. /%s %s writes it if it was changed"
                .formatted(id, corner.toShortString(), COMMAND, CLOSE, COMMAND, SAVE)), false);
        return 1;
    }

    private static int gap(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        int blocks = IntegerArgumentType.getInteger(context, BLOCKS);
        SessionStore store = SessionStore.of(source.getServer());
        store.setGap(player.getUuid(), blocks);
        StructureEditSession session = store.get(player.getUuid());
        if(session == null) {
            source.sendFeedback(() -> Text.literal("Pieces will stand %d blocks apart".formatted(blocks)), false);
            return 1;
        }
        return loadStructure(source, session.getStructure(), session.getSeed());
    }

    private static int expand(CommandContext<ServerCommandSource> context, @Nullable Direction named) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        StructureEditSession session = SessionStore.of(source.getServer()).get(player.getUuid());
        if(session == null || !session.getDimension().equals(source.getWorld().getRegistryKey())) {
            source.sendError(Text.literal("Only the pieces of a loaded structure can be made bigger. /%s %s <structure> loads one".formatted(COMMAND, STRUCTURE)));
            return 0;
        }
        StructureEditSession.Piece piece = session.pieceAt(player.getBlockPos());
        if(piece == null)
            return 0;
        Direction side = named != null ? named : player.getPitch() < -LOOKING_UP ? Direction.UP : player.getPitch() > LOOKING_UP ? Direction.DOWN : player.getHorizontalFacing();
        int blocks = IntegerArgumentType.getInteger(context, BLOCKS);
        StructureEditSession.Piece inTheWay = session.expand(source.getWorld(), piece, side, blocks);
        if(inTheWay != null) {
            source.sendError(Text.literal("%s is in the way of %s to the %s. /%s %s <blocks> sets the pieces further apart".formatted(inTheWay.template(), piece.template(), side.asString(), COMMAND, GAP)));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("Made %s %d blocks bigger to the %s. /%s %s writes it".formatted(piece.template(), blocks, side.asString(), COMMAND, SAVE)), false);
        return 1;
    }

    private static int test(CommandContext<ServerCommandSource> context, @Nullable Long given) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = source.getWorld();
        Identifier id = identifier(context, STRUCTURE);
        RegistryEntry<Structure> structure = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getEntry(id).orElse(null);
        boolean piece = structure == null && world.getStructureTemplateManager().getTemplate(id).isPresent();
        if(structure == null && !piece) {
            source.sendError(Text.literal("No structure and no template " + id));
            return 0;
        }
        if(world.getServer().getTickManager().isFrozen()) {
            source.sendError(Text.literal("The world stands still. /%s %s first".formatted(COMMAND, CLOSE)));
            return 0;
        }
        if(piece) {
            RegistryEntry<Structure> carrier = carrierFor(world, id);
            TestStructures.Generated set = carrier == null ? null : TestStructures.generatePiece(world, player.getUuid(), id, carrier,
                    originInFront(player, world.getStructureTemplateManager().getTemplate(id).orElseThrow().getSize()));
            if(set == null) {
                source.sendError(Text.literal("Could not set down the piece " + id));
                return 0;
            }
            source.sendFeedback(() -> Text.literal("Set down the piece %s from %d, %d, %d%s. /%s %s %s takes it away again".formatted(id,
                    set.box().getMinX(), set.box().getMinY(), set.box().getMinZ(), set.pieces() == 1 ? " by itself" : " with what its plugs ask for, %d pieces".formatted(set.pieces()),
                    COMMAND, TEST, CLEAR)), false);
            List<Identifier> unread = PiecePools.asked(world, id).stream().filter(pool -> !world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL).containsId(pool)).toList();
            if(!unread.isEmpty())
                source.sendFeedback(() -> Text.literal("Its plugs ask for pools the game has not read yet, %s: save, leave the world and open it again to see them joined".formatted(unread)), false);
            return 1;
        }
        long seed = given != null ? given : world.getRandom().nextLong();
        TestStructures.Generated generated = TestStructures.generate(world, player.getUuid(), structure, seed, player.getBlockPos());
        if(generated == null) {
            source.sendError(Text.literal("The game put no pieces of %s together from the seed %d here".formatted(id, seed)));
            return 0;
        }
        BlockBox box = generated.box();
        source.sendFeedback(() -> Text.literal("Generated %s from the seed %d: %d pieces from %d, %d, %d to %d, %d, %d. /%s %s %s takes it away again".formatted(id, seed,
                generated.pieces(), box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX(), box.getMaxY(), box.getMaxZ(), COMMAND, TEST, CLEAR)), false);
        return 1;
    }

    // Stored under a structure of the piece's folder, else the first one
    private static @Nullable RegistryEntry<Structure> carrierFor(ServerWorld world, Identifier template) {
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        String folder = template.getPath().split("/")[0];
        RegistryEntry<Structure> first = null;
        for(Identifier id : structures.getIds().stream().sorted().toList()) {
            if(!id.getNamespace().equals(template.getNamespace()))
                continue;
            RegistryEntry<Structure> entry = structures.getEntry(id).orElse(null);
            if(first == null)
                first = entry;
            if(entry != null && id.getPath().startsWith(folder))
                return entry;
        }
        return first;
    }

    private static int clearTest(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        int cleared = TestStructures.clearTests(source.getWorld(), player.getUuid());
        if(cleared == 0) {
            source.sendError(Text.literal("Nothing to take away: no test structure of yours in this dimension"));
            return 0;
        }
        int count = cleared;
        source.sendFeedback(() -> Text.literal("Took away %d generated structure%s, their blocks and the entities inside them".formatted(count, count == 1 ? "" : "s")), false);
        return 1;
    }

    private static final SuggestionProvider<ServerCommandSource> POOL_NAMES = (context, builder) ->
            CommandSource.suggestIdentifiers(context.getSource().getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL).getIds(), builder);

    private static LiteralArgumentBuilder<ServerCommandSource> projection(String name, StructurePool.Projection projection) {
        return CommandManager.literal(name)
                .executes(context -> setProjection(context, projection, null))
                .then(CommandManager.argument(POOL, IdentifierArgumentType.identifier())
                        .suggests(POOL_NAMES)
                        .executes(context -> setProjection(context, projection, identifier(context, POOL))));
    }

    // Changes the loaded pools, and the mod's own files too when running from sources
    private static int setProjection(CommandContext<ServerCommandSource> context, StructurePool.Projection projection, @Nullable Identifier pool) {
        ServerCommandSource source = context.getSource();
        Identifier template = identifier(context, TEMPLATE);
        Registry<StructurePool> pools = source.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        if(pools.stream().noneMatch(offering -> StructureAssembly.offers(offering, template))) {
            source.sendError(Text.literal("No pool offers the template " + template));
            return 0;
        }
        List<Identifier> changed = PieceProjections.set(pools, template, projection, pool);
        String how = projection == StructurePool.Projection.TERRAIN_MATCHING ? "follows the ground" : "is set as it was built";
        if(changed.isEmpty()) {
            source.sendFeedback(() -> Text.literal("%s already %s in %s".formatted(template, how, pool == null ? "every pool that offers it" : pool.toString())), false);
            return 1;
        }
        StructureEditing.log("%s now %s in the pools %s".formatted(template, how, changed));
        BuilderSync.refreshAll(source.getServer());
        source.sendFeedback(() -> Text.literal("%s now %s in %s, for what is generated from now on".formatted(template, how, changed)), false);
        ModSources sources = ModSources.find();
        if(sources == null) {
            source.sendFeedback(() -> Text.literal("Not written to any file: it lasts until this world is closed"), false);
            return 1;
        }
        try {
            List<Path> written = PieceProjections.write(sources.root(), template, projection, pool);
            StructureEditing.log("  written to %s".formatted(written));
            source.sendFeedback(() -> Text.literal("Written to %d pool file%s of the mod".formatted(written.size(), written.size() == 1 ? "" : "s")), false);
        } catch (IOException e) {
            source.sendError(Text.literal("Could not write the pool files: " + e.getMessage()));
        }
        return 1;
    }

    private static BlockPos originInFront(ServerPlayerEntity player, Vec3i size) {
        Direction facing = player.getHorizontalFacing();
        BlockPos feet = player.getBlockPos();
        int x = facing.getOffsetX() > 0 ? feet.getX() + DISTANCE_IN_FRONT
                : facing.getOffsetX() < 0 ? feet.getX() - DISTANCE_IN_FRONT - size.getX() + 1 : feet.getX() - size.getX() / 2;
        int z = facing.getOffsetZ() > 0 ? feet.getZ() + DISTANCE_IN_FRONT
                : facing.getOffsetZ() < 0 ? feet.getZ() - DISTANCE_IN_FRONT - size.getZ() + 1 : feet.getZ() - size.getZ() / 2;
        return new BlockPos(x, feet.getY(), z);
    }

    private static Vec3i sizeOf(CommandContext<ServerCommandSource> context) {
        return new Vec3i(IntegerArgumentType.getInteger(context, SIZE_X), IntegerArgumentType.getInteger(context, SIZE_Y), IntegerArgumentType.getInteger(context, SIZE_Z));
    }

    // Plug builds get a jigsaw named after the build mid-side, for another piece's plug to target
    private static int create(CommandContext<ServerCommandSource> context, Vec3i size, boolean plug) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = source.getWorld();
        Identifier id = identifier(context, TEMPLATE);
        if(world.getStructureTemplateManager().getTemplate(id).isPresent()) {
            source.sendError(Text.literal("There is a template %s already. /%s %s %s to change it".formatted(id, COMMAND, LOAD, id)));
            return 0;
        }
        Direction facing = player.getHorizontalFacing();
        BlockPos origin = originInFront(player, size);
        BlockPos saveBlock = origin.subtract(SAVE_OFFSET);
        if(!world.isInBuildLimit(saveBlock) || !world.isInBuildLimit(origin.add(size).add(-1, -1, -1))) {
            source.sendError(Text.literal("A box of that size does not fit in the world here"));
            return 0;
        }
        if(!BuildSectionEditing.place(world, player, id, BlockBox.create(origin, origin.add(size).add(-1, -1, -1)), saveBlock)) {
            source.sendError(Text.literal("Could not place the structure block at " + saveBlock.toShortString()));
            return 0;
        }

        BlockPos plugPos = null;
        if(plug) {
            Direction out = facing.getOpposite();
            int along = (out.getAxis() == Direction.Axis.X ? size.getZ() : size.getX()) / 2;
            plugPos = out.getAxis() == Direction.Axis.X
                    ? new BlockPos(out == Direction.WEST ? origin.getX() : origin.getX() + size.getX() - 1, origin.getY(), origin.getZ() + along)
                    : new BlockPos(origin.getX() + along, origin.getY(), out == Direction.NORTH ? origin.getZ() : origin.getZ() + size.getZ() - 1);
            world.setBlockState(plugPos, Blocks.JIGSAW.getDefaultState().with(JigsawBlock.ORIENTATION, Orientation.byDirections(out, Direction.UP)), Block.NOTIFY_ALL);
            if(world.getBlockEntity(plugPos) instanceof JigsawBlockEntity jigsaw) {
                jigsaw.setName(id);
                jigsaw.setTarget(PiecePools.EMPTY);
                jigsaw.setPool(StructurePools.EMPTY);
                jigsaw.setFinalState(BuildSectionEditing.AIR);
                jigsaw.setJoint(JigsawBlockEntity.Joint.ROLLABLE);
                jigsaw.markDirty();
                world.updateListeners(plugPos, world.getBlockState(plugPos), world.getBlockState(plugPos), Block.NOTIFY_ALL);
            }
        }
        WorldFreeze.beginSingle(world.getServer(), player.getUuid());
        BlockPos placedPlug = plugPos;
        StructureEditing.log("new build %s, %dx%dx%d from %s, structure block at %s%s".formatted(id, size.getX(), size.getY(), size.getZ(), origin.toShortString(),
                saveBlock.toShortString(), placedPlug == null ? "" : ", plug at " + placedPlug.toShortString()));
        source.sendFeedback(() -> Text.literal("New build %s: a box of %dx%dx%d from %s, its structure block below the first corner at %s%s. /%s %s writes it".formatted(id,
                size.getX(), size.getY(), size.getZ(), origin.toShortString(), saveBlock.toShortString(),
                placedPlug == null ? "" : ", and a plug named %s at %s".formatted(id, placedPlug.toShortString()), COMMAND, SAVE)), false);
        return 1;
    }

    // No namespace means the mod's, not the game's
    private static Identifier identifier(CommandContext<ServerCommandSource> context, String argument) {
        Identifier id = IdentifierArgumentType.getIdentifier(context, argument);
        for(ParsedCommandNode<ServerCommandSource> node : context.getNodes()) {
            if(node.getNode() instanceof ArgumentCommandNode<?, ?> && node.getNode().getName().equals(argument) && !node.getRange().get(context.getInput()).contains(":"))
                return Identifier.of(MiddleEarth.MOD_ID, id.getPath());
        }
        return id;
    }

    private static @Nullable ModSources sources(ServerCommandSource source) {
        ModSources sources = ModSources.find();
        if(sources == null)
            source.sendError(Text.literal("Pool and structure files are written to the mod's own sources, which this game does not run from. Start it with -D%s=<folder> to have them written there".formatted(ModSources.propertyName())));
        return sources;
    }

    private static int pools(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        Identifier template = identifier(context, TEMPLATE);
        if(source.getWorld().getStructureTemplateManager().getTemplate(template).isEmpty()) {
            source.sendError(Text.literal("No template " + template));
            return 0;
        }
        ModSources sources = sources(source);
        if(sources == null)
            return 0;
        try {
            PiecePools.Result result = PiecePools.publish(source.getWorld(), template, sources.root());
            StructureEditing.log("pools of %s: put in %s of the open world, wrote %s, new %s".formatted(template, result.live(), result.written(), result.created()));
            if(result.live().isEmpty() && result.written().isEmpty()) {
                source.sendFeedback(() -> Text.literal("%s is already in every pool its plugs fit, or no plug asks for it by name".formatted(template)), false);
                return 1;
            }
            source.sendFeedback(() -> Text.literal("%s: wrote %d pool file%s. In the open world it is now in %s".formatted(template, result.written().size(),
                    result.written().size() == 1 ? "" : "s", result.live().isEmpty() ? "no pool yet" : result.live().toString())), false);
            if(!result.created().isEmpty())
                source.sendFeedback(() -> Text.literal("New pools %s are only seen once the world is opened again".formatted(result.created())), false);
            return 1;
        } catch (IOException e) {
            source.sendError(Text.literal("Could not write the pool files: " + e.getMessage()));
            return 0;
        }
    }

    // Copies a similar structure's settings, so it generates where that one does
    private static int newStructure(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        Identifier name = identifier(context, NAME);
        Identifier template = identifier(context, TEMPLATE);
        Identifier like = identifier(context, STRUCTURE);
        ModSources sources = sources(source);
        if(sources == null)
            return 0;
        Path file;
        Path copied;
        try {
            file = sources.structureFile(name);
            copied = sources.structureFile(like);
        } catch (IOException e) {
            source.sendError(Text.literal("Could not write the structure: " + e.getMessage()));
            return 0;
        }
        if(Files.exists(file) || !Files.isRegularFile(copied) || source.getWorld().getStructureTemplateManager().getTemplate(template).isEmpty()) {
            source.sendError(Text.literal(Files.exists(file) ? "There is a structure %s already".formatted(name) : !Files.isRegularFile(copied)
                    ? "No structure file of %s to copy the settings from".formatted(like) : "No template " + template));
            return 0;
        }
        try {
            if(!sources.writeStructure(file, copied, template)) {
                source.sendError(Text.literal("The structure file of %s is empty".formatted(like)));
                return 0;
            }
            boolean started = PiecePools.writeStart(sources.root(), template, template);
            PiecePools.Result result = PiecePools.publish(source.getWorld(), template, sources.root());
            int files = result.written().size() + (started ? 1 : 0);
            StructureEditing.log("new structure %s starting from %s, settings of %s, wrote %s and pools %s".formatted(name, template, like, file, result.written()));
            source.sendFeedback(() -> Text.literal("Wrote the structure %s, starting from %s with the settings of %s, and %d pool file%s. Leave the world and open it again, then /%s %s %s"
                    .formatted(name, template, like, files, files == 1 ? "" : "s", COMMAND, TEST, name)), false);
            return 1;
        } catch (IOException | JsonParseException e) {
            source.sendError(Text.literal("Could not write the structure: " + e.getMessage()));
            return 0;
        }
    }

    private static int noClip(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if(!player.isCreative()) {
            source.sendError(Text.literal("Passing through blocks is for creative mode"));
            return 0;
        }
        boolean on = StructureEditing.toggleNoClip(player);
        if(on) {
            player.getAbilities().flying = true;
            player.sendAbilitiesUpdate();
        }
        source.sendFeedback(() -> Text.literal(on ? "You pass through blocks now, flying. /%s %s again to stop".formatted(COMMAND, NO_CLIP) : "Blocks are solid to you again"), false);
        return 1;
    }

    private static int close(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        boolean single = WorldFreeze.endSingle(source.getServer(), source.getPlayerOrThrow().getUuid());
        int tests = TestStructures.clearTests(source.getWorld(), source.getPlayerOrThrow().getUuid());
        if(!StructureEditSession.close(source.getWorld(), source.getPlayerOrThrow().getUuid())) {
            if(tests > 0) {
                source.sendFeedback(() -> Text.literal("Took away %d generated structure%s, their blocks and the entities inside them".formatted(tests, tests == 1 ? "" : "s")), false);
                return 1;
            }
            if(single || WorldFreeze.endAbsentSingles(source.getServer())) {
                source.sendFeedback(() -> Text.literal("The world runs again. The template stays where it was loaded"), false);
                return 1;
            }
            int orphans = StructureEditSession.closeOrphans(source.getWorld());
            if(orphans > 0) {
                source.sendFeedback(() -> Text.literal("Took out %d structure%s loaded by players who are not online. Changes that were not saved are gone".formatted(orphans, orphans == 1 ? "" : "s")), false);
                return 1;
            }
            source.sendError(Text.literal("No structure is loaded in this dimension"));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("Took the pieces out of the world. Changes that were not saved are gone"), false);
        return 1;
    }

    private static int saveStructure(ServerCommandSource source, ServerWorld world, StructureEditSession session) {
        StructureEditSession.Saved saved = session.save(world);
        for(Identifier conflict : saved.conflicts())
            source.sendError(Text.literal("Several pieces of " + conflict + " were changed in different ways. Make them alike, or change only one, and save again"));
        if(saved.written().isEmpty() && saved.conflicts().isEmpty())
            source.sendFeedback(() -> Text.literal("No piece was changed since it was loaded or saved"), false);
        ModSources sources = ModSources.find();
        for(Identifier id : saved.written())
            reportSaved(source, world, id, sources);
        return saved.written().size();
    }

    private static int load(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = source.getWorld();
        Identifier id = identifier(context, TEMPLATE);

        StructureTemplateManager manager = world.getStructureTemplateManager();
        manager.unloadTemplate(id);
        StructureTemplate template = manager.getTemplate(id).orElse(null);
        if(template == null) {
            source.sendError(Text.literal("No structure template " + id));
            return 0;
        }

        Vec3i size = template.getSize();
        BlockPos origin = originInFront(player, size);

        StructurePlacementData placement = new StructurePlacementData().setIgnoreEntities(true);
        template.place(world, origin, origin, placement, world.getRandom(), Block.NOTIFY_LISTENERS);

        BlockPos saveBlock = origin.subtract(SAVE_OFFSET);
        if(!BuildSectionEditing.place(world, player, id, BlockBox.create(origin, origin.add(size).add(-1, -1, -1)), saveBlock)) {
            source.sendError(Text.literal("Could not place the structure block at " + saveBlock.toShortString()));
            return 0;
        }
        WorldFreeze.beginSingle(world.getServer(), player.getUuid());
        source.sendFeedback(() -> Text.literal("Loaded %s (%dx%dx%d) from %s. Its structure block is at %s, below the first corner."
                .formatted(id, size.getX(), size.getY(), size.getZ(), origin.toShortString(), saveBlock.toShortString())), false);
        return 1;
    }

    // No name: changed pieces, or the whole nearest build. Named: save just that section under it
    private static int save(CommandContext<ServerCommandSource> context, @Nullable Identifier override) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = source.getWorld();

        StructureEditSession session = SessionStore.of(source.getServer()).get(player.getUuid());
        if(override == null && session != null && session.getDimension().equals(world.getRegistryKey()))
            return saveStructure(source, world, session);

        List<BuildSections.Section> sections = BuildSections.buildAround(world, player.getBlockPos());
        if(sections.isEmpty()) {
            source.sendError(Text.literal("No build is near: /%s %s <name> starts one, /%s %s <template> loads one".formatted(COMMAND, NEW, COMMAND, LOAD)));
            return 0;
        }
        if(override != null) {
            List<BuildSections.Section> near = BuildSections.near(world, player.getBlockPos());
            BuildSections.Section own = BuildSections.atOrNearest(near, player.getBlockPos());
            if(near.stream().anyMatch(section -> section.name().equals(override.toString()))) {
                source.sendError(Text.literal("Another section here is named %s already".formatted(override)));
                return 0;
            }
            if(own == null || !BuildSectionEditing.rename(world, own, override)) {
                source.sendError(Text.literal("Could not rename the section to " + override));
                return 0;
            }
            StructureEditing.log("%s is now named %s".formatted(own.name(), override));
            sections = List.of(new BuildSections.Section(own.block(), override.toString(), own.box()));
        }

        ModSources sources = ModSources.find();
        List<Identifier> saved = new ArrayList<>();
        for(BuildSections.Section section : sections) {
            Identifier id = BuildSectionEditing.save(world, player, section);
            if(id == null) {
                source.sendError(Text.literal("Saving %s failed, see the log".formatted(section.name())));
                continue;
            }
            saved.add(id);
            reportSaved(source, world, id, sources);
        }
        publish(source, saved, sources);
        return saved.size();
    }

    // A plug only finds its piece if that was saved before the pools are made
    private static void publish(ServerCommandSource source, List<Identifier> saved, @Nullable ModSources sources) {
        if(sources == null)
            return;
        List<Path> written = new ArrayList<>();
        List<Identifier> created = new ArrayList<>();
        try {
            Map<String, Map<Identifier, PiecePools.Plugs>> plugs = new HashMap<>();
            for(Identifier id : saved) {
                PiecePools.Result result = PiecePools.publish(source.getWorld(), id, sources.root(),
                        plugs.computeIfAbsent(id.getNamespace(), namespace -> PiecePools.plugsIn(source.getWorld(), namespace)));
                result.written().stream().filter(file -> !written.contains(file)).forEach(written::add);
                result.created().stream().filter(pool -> !created.contains(pool)).forEach(created::add);
            }
        } catch (IOException e) {
            source.sendError(Text.literal("Could not write the pool files: " + e.getMessage()));
            return;
        }
        if(written.isEmpty())
            return;
        StructureEditing.log("pools of %s: wrote %s, new %s".formatted(saved, written, created));
        source.sendFeedback(() -> Text.literal("Wrote %d pool file%s for their plugs%s".formatted(written.size(), written.size() == 1 ? "" : "s",
                created.isEmpty() ? "" : ". New pools %s are only seen once the world is opened again".formatted(created))), false);
    }

    private static int remove(CommandContext<ServerCommandSource> context, @Nullable Identifier name) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = source.getWorld();
        List<BuildSections.Section> near = BuildSections.near(world, player.getBlockPos());
        BuildSections.Section section = name == null ? BuildSections.at(near, player.getBlockPos())
                : near.stream().filter(found -> found.name().equals(name.toString())).findFirst().orElse(null);
        if(section == null) {
            source.sendError(Text.literal(name == null ? "You stand in no section. /%s %s <name> takes one away by its name".formatted(COMMAND, REMOVE) : "No section %s is near".formatted(name)));
            return 0;
        }
        BuildSectionEditing.remove(world, section);
        source.sendFeedback(() -> Text.literal("%s is no section any more. What was built in it stands, and a file it was saved to is kept".formatted(section.name())), false);
        return 1;
    }

    private static void reportSaved(ServerCommandSource source, ServerWorld world, Identifier id, @Nullable ModSources sources) {
        Path file = world.getStructureTemplateManager().getTemplatePath(id, ".nbt");
        source.sendFeedback(() -> Text.literal("Saved " + id + " to " + ModSources.shown(file)), false);
        if(sources == null)
            return;
        try {
            Path target = sources.copyTemplate(id, file);
            source.sendFeedback(() -> Text.literal("Copied it over the mod template " + ModSources.shown(target) + ". Rerun datagen."), false);
        } catch (IOException e) {
            source.sendError(Text.literal("Could not copy it to " + ModSources.shown(sources.targetOf(id)) + ": " + e.getMessage()));
        }
    }
}
