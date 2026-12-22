package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.text.Text;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.EditTarget;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Pieces set apart, edits saved to each template. /structedit test shows the structure put together
public class StructureEditSession {
    public static final int MAXIMUM_GAP = 64;
    private static final int DISTANCE_IN_FRONT = 3;
    // Always assembled in this chunk, then moved, so a seed gives the same pieces anywhere
    private static final ChunkPos ASSEMBLY_CHUNK = new ChunkPos(0, 0);

    // Reach is every box the piece has had, so closing also clears what a shrink or a move left behind.
    // PlacedAt is the origin its template's entities are counted from, which a resize moves away from
    public record Piece(Identifier template, BlockPos origin, BlockRotation rotation, BlockBox box, NbtCompound loaded, List<BlockBox> reach, BlockPos placedAt) implements EditTarget {
        // Loot table seeds are left out of what comes back from the save. Reach was one box before
        static final Codec<Piece> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("template").forGetter(Piece::template),
                BlockPos.CODEC.fieldOf("origin").forGetter(Piece::origin),
                BlockRotation.CODEC.fieldOf("rotation").forGetter(Piece::rotation),
                BlockBox.CODEC.fieldOf("box").forGetter(Piece::box),
                NbtCompound.CODEC.xmap(TemplateSnapshot::withoutSeeds, Function.identity()).fieldOf("loaded").forGetter(Piece::loaded),
                Codec.withAlternative(BlockBox.CODEC.listOf(), BlockBox.CODEC, List::of).fieldOf("reach").forGetter(Piece::reach),
                BlockPos.CODEC.optionalFieldOf("placed_at").forGetter(piece -> Optional.of(piece.placedAt))
        ).apply(instance, (template, origin, rotation, box, loaded, reach, placedAt) -> new Piece(template, origin, rotation, box, loaded, reach, placedAt.orElse(origin))));

        Piece withBox(BlockBox resized) {
            List<BlockBox> covered = BoxParts.covers(reach, resized) ? reach
                    : Stream.concat(reach.stream().filter(box -> !BoxParts.covers(List.of(resized), box)), Stream.of(resized)).toList();
            return new Piece(template, TemplateSnapshot.originOf(resized, rotation), rotation, resized, loaded, covered, placedAt);
        }

        // Its template now holds these blocks
        Piece saved(NbtCompound now) {
            return new Piece(template, origin, rotation, box, now, reach, origin);
        }
    }

    // Failed could not be written to disk
    public record Saved(List<Identifier> written, List<Identifier> conflicts, List<Identifier> failed) {}

    // Singles is whether a `new` build was let go of too. Its blocks stay
    public record Absent(List<Identifier> closed, List<Identifier> kept, boolean singles) {}

    private record Change(Piece piece, NbtCompound now) {}

    // The id is saved as "structure", and a single piece used to be saved with the seed 0
    static final Codec<StructureEditSession> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.STRING_CODEC.fieldOf("builder").forGetter(session -> session.builder),
            World.CODEC.fieldOf("dimension").forGetter(session -> session.dimension),
            Identifier.CODEC.fieldOf("structure").forGetter(session -> session.id),
            Codec.LONG.optionalFieldOf("seed").forGetter(session -> session.seed),
            Piece.CODEC.listOf().fieldOf("pieces").forGetter(session -> session.pieces)
    ).apply(instance, (builder, dimension, id, seed, pieces) -> new StructureEditSession(builder, dimension, id, seed.filter(rolled -> rolled != 0 || pieces.size() > 1), pieces)));

    private final UUID builder;
    private final RegistryKey<World> dimension;
    private final Identifier id;
    private final Optional<Long> seed;
    private List<Piece> pieces;

    private StructureEditSession(UUID builder, RegistryKey<World> dimension, Identifier id, Optional<Long> seed, List<Piece> pieces) {
        this.builder = builder;
        this.dimension = dimension;
        this.id = id;
        this.seed = seed;
        this.pieces = List.copyOf(pieces);
    }

    // The builder's session when it is in this world's dimension
    public static @Nullable StructureEditSession ofIn(ServerWorld world, UUID builder) {
        StructureEditSession session = SessionStore.of(world.getServer()).get(builder);
        return session == null || !session.dimension.equals(world.getRegistryKey()) ? null : session;
    }

    public static void register() {
        // Every tick, as edits that came back with the world have no freeze yet, and /tick unfreeze or a sprint takes it away
        ServerTickEvents.START_SERVER_TICK.register(server -> SessionStore.of(server).pause(server));
    }

    public @Nullable Piece pieceAt(BlockPos pos) {
        Piece nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for(Piece piece : pieces) {
            if(piece.box().contains(pos))
                return piece;
            double distance = piece.box().getCenter().getSquaredDistance(pos);
            if(distance < nearestDistance) {
                nearestDistance = distance;
                nearest = piece;
            }
        }
        return nearest;
    }

    public @Nullable Piece pieceContaining(BlockPos pos) {
        return pieces.stream().filter(piece -> piece.box().contains(pos)).findFirst().orElse(null);
    }

    public void expand(ServerWorld world, Piece piece, Direction side, int blocks) throws CommandSyntaxException {
        BlockBox box = piece.box();
        BlockBox moved = box.offset(side.getOffsetX() * blocks, side.getOffsetY() * blocks, side.getOffsetZ() * blocks);
        resize(world, piece, BlockBox.encompass(List.of(box, moved)).orElseThrow());
    }

    // Anything outside the box stays in the world, to take in again or clear by hand
    public void resize(ServerWorld world, Piece piece, BlockBox resized) throws CommandSyntaxException {
        BlockBox box = piece.box();
        if(!BuildSectionEditing.fits(world, resized))
            throw StructureEditing.refuse(Text.literal("%s can be at most %d blocks a side and has to stay between the bottom and top of the world".formatted(piece.template(), StructureEditing.MAXIMUM_SIZE)));
        List<Piece> changed = new ArrayList<>(pieces);
        changed.set(changed.indexOf(piece), piece.withBox(resized));
        Piece inTheWay = inTheWay(changed, piece.template());
        if(inTheWay != null) {
            StructureEditing.log("%s not given the bounds %s: %s in %s is in the way".formatted(piece.template(), resized, inTheWay.template(), inTheWay.box()));
            throw StructureEditing.refuse(Text.literal("%s is in the way of %s or a copy of it. /structedit gap <blocks> sets the pieces further apart".formatted(inTheWay.template(), piece.template())));
        }
        for(BlockBox added : BoxParts.without(resized, box)) {
            for(BlockPos pos : BlockPos.iterate(added.getMinX(), added.getMinY(), added.getMinZ(), added.getMaxX(), added.getMaxY(), added.getMaxZ())) {
                if(world.getBlockState(pos).isAir())
                    world.setBlockState(pos, Blocks.STRUCTURE_VOID.getDefaultState(), TemplateSnapshot.AS_IS);
            }
        }
        pieces = List.copyOf(changed);
        SessionStore.of(world.getServer()).changed(world.getServer());
        StructureEditing.log("%s given the bounds %s where it had %s".formatted(piece.template(), resized, box));
    }

    // Saving a template sets every copy of it down again at the new size, so that room has to be free as well
    private static @Nullable Piece inTheWay(List<Piece> pieces, Identifier template) {
        for(Piece piece : pieces) {
            if(!piece.template().equals(template))
                continue;
            for(BlockBox room : roomFor(pieces, piece)) {
                for(Piece other : pieces) {
                    if(other != piece && roomFor(pieces, other).stream().anyMatch(room::intersects))
                        return other;
                }
            }
        }
        return null;
    }

    // Its box now, and the ones it gets if another copy is saved. One with bounds of its own is saved itself, not set down again
    private static List<BlockBox> roomFor(List<Piece> pieces, Piece piece) {
        if(!TemplateSnapshot.sizeOf(piece.box(), piece.rotation()).equals(TemplateSnapshot.sizeIn(piece.loaded())))
            return List.of(piece.box());
        return pieces.stream().filter(copy -> copy.template().equals(piece.template()))
                .map(copy -> TemplateSnapshot.boxOf(TemplateSnapshot.sizeOf(copy.box(), copy.rotation()), piece.origin(), piece.rotation())).toList();
    }

    public boolean hasChanges(MinecraftServer server) {
        ServerWorld world = server.getWorld(dimension);
        if(world == null)
            return false;
        List<BuildSections.Section> sections = sections(world);
        StructureTemplateManager manager = world.getStructureTemplateManager();
        return sections.stream().anyMatch(section -> manager.getTemplate(section.template()).isEmpty()) || !changes(world, sections).isEmpty();
    }

    private List<Change> changes(ServerWorld world, List<BuildSections.Section> sections) {
        List<Change> changes = new ArrayList<>();
        for(Piece piece : pieces) {
            if(isCutUp(piece, sections))
                continue;
            NbtCompound now = TemplateSnapshot.read(world, piece.box(), piece.rotation());
            if(!now.equals(piece.loaded()))
                changes.add(new Change(piece, now));
        }
        return changes;
    }

    // Saved as its sections instead
    private static boolean isCutUp(Piece piece, List<BuildSections.Section> sections) {
        return BoxParts.covers(sections.stream().map(BuildSections.Section::box).toList(), piece.box());
    }

    // The ones cut out of the pieces, which go when those are cleared
    private List<BuildSections.Section> sections(ServerWorld world) {
        List<BuildSections.Section> sections = new ArrayList<>();
        for(BlockBox box : pieces.stream().flatMap(piece -> piece.reach().stream()).toList()) {
            // Only loaded chunks are searched, and an absent builder's may not be
            box.expand(1).streamChunkPos().forEach(chunk -> world.getChunk(chunk.x, chunk.z));
            BuildSections.near(world, box.getCenter()).stream().filter(section -> BoxParts.covers(List.of(box), section.box()) && !sections.contains(section)).forEach(sections::add);
        }
        return sections;
    }

    StructureEditSession ownedBy(UUID other) {
        return new StructureEditSession(other, dimension, id, seed, pieces);
    }

    UUID getBuilder() {
        return builder;
    }

    public RegistryKey<World> getDimension() {
        return dimension;
    }

    // Of the structure, or of the template for a single piece
    public Identifier getId() {
        return id;
    }

    // Empty for a single piece
    public Optional<Long> getSeed() {
        return seed;
    }

    public List<Piece> getPieces() {
        return pieces;
    }

    public static void refuseUnsaved(ServerPlayerEntity player) throws CommandSyntaxException {
        MinecraftServer server = player.getEntityWorld().getServer();
        StructureEditSession open = SessionStore.of(server).get(player.getUuid());
        if(open != null && open.hasChanges(server))
            throw StructureEditing.refuse(Text.literal("%s has changes that are not saved. /structedit save them or /structedit close first".formatted(open.id)));
    }

    public static BlockPos originInFront(ServerPlayerEntity player, Vec3i size) {
        Direction facing = player.getHorizontalFacing();
        BlockPos feet = player.getBlockPos();
        int x = facing.getOffsetX() > 0 ? feet.getX() + DISTANCE_IN_FRONT
                : facing.getOffsetX() < 0 ? feet.getX() - DISTANCE_IN_FRONT - size.getX() + 1 : feet.getX() - size.getX() / 2;
        int z = facing.getOffsetZ() > 0 ? feet.getZ() + DISTANCE_IN_FRONT
                : facing.getOffsetZ() < 0 ? feet.getZ() - DISTANCE_IN_FRONT - size.getZ() + 1 : feet.getZ() - size.getZ() / 2;
        return new BlockPos(x, feet.getY(), z);
    }

    public static StructureEditSession loadStructure(ServerPlayerEntity player, Identifier id, long seed) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        RegistryEntry<Structure> structure = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getEntry(id)
                .orElseThrow(() -> StructureEditing.refuse(Text.literal("No structure " + id)));
        refuseUnsaved(player);
        for(Identifier template : assembled(world, structure, seed).stream().map(PieceLayout.Placement::template).distinct().toList())
            ModSources.refresh(world, template);
        // Again, as newer plugs may ask for other pieces
        List<PieceLayout.Placement> assembled = assembled(world, structure, seed);
        if(assembled.isEmpty())
            throw StructureEditing.refuse(Text.literal("Could not put %s together from the seed %d. Another seed may do, and only structures made of jigsaw pieces can be loaded".formatted(id, seed)));

        List<PieceLayout.Placement> spread = PieceLayout.spread(assembled, SessionStore.of(world.getServer()).gapOf(player.getUuid()));
        BlockBox whole = PieceLayout.boundsOf(spread);
        BlockPos corner = originInFront(player, TemplateSnapshot.sizeOf(whole, BlockRotation.NONE));
        return open(world, player.getUuid(), id, Optional.of(seed),
                spread.stream().map(piece -> piece.moved(corner.getX() - whole.getMinX(), corner.getY() - whole.getMinY(), corner.getZ() - whole.getMinZ())).toList());
    }

    // One template alone. Unlike a structure block it keeps the animals and the open cells when saved
    public static StructureEditSession loadPiece(ServerPlayerEntity player, Identifier id, @Nullable BlockPos corner) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        refuseUnsaved(player);
        ModSources.refresh(world, id);
        StructureTemplate template = world.getStructureTemplateManager().getTemplate(id).orElseThrow(() -> StructureEditing.refuse(Text.literal("No structure template " + id)));
        BlockPos origin = corner != null ? corner : originInFront(player, template.getSize());
        return open(world, player.getUuid(), id, Optional.empty(),
                List.of(new PieceLayout.Placement(id, origin, BlockRotation.NONE, TemplateSnapshot.boxOf(template.getSize(), origin, BlockRotation.NONE))));
    }

    private static List<PieceLayout.Placement> assembled(ServerWorld world, RegistryEntry<Structure> structure, long seed) {
        StructureTemplateManager manager = world.getStructureTemplateManager();
        List<PieceLayout.Placement> found = new ArrayList<>();
        for(StructurePiece child : StructureAssembly.fullest(world, structure, seed, ASSEMBLY_CHUNK).start().getChildren()) {
            if(!(child instanceof PoolStructurePiece piece))
                continue;
            for(Identifier template : StructureAssembly.templatesOf(piece.getPoolElement()))
                manager.getTemplate(template).ifPresent(known -> found.add(new PieceLayout.Placement(template, piece.getPos(), piece.getRotation(),
                        TemplateSnapshot.boxOf(known.getSize(), piece.getPos(), piece.getRotation()))));
        }
        return found;
    }

    private static StructureEditSession open(ServerWorld world, UUID builder, Identifier id, Optional<Long> seed, List<PieceLayout.Placement> placements) throws CommandSyntaxException {
        for(PieceLayout.Placement piece : placements) {
            if(!BuildSectionEditing.fits(world, piece.box()))
                throw StructureEditing.refuse(Text.literal("%s does not fit here: it would stand from y %d to %d, and the world goes from %d to %d"
                        .formatted(piece.template(), piece.box().getMinY(), piece.box().getMaxY(), world.getBottomY(), world.getTopYInclusive())));
        }
        for(Identifier template : placements.stream().map(PieceLayout.Placement::template).distinct().toList()) {
            // Only the one the game picked by chance would be left after a save
            if(world.getStructureTemplateManager().getTemplate(template).orElseThrow().writeNbt(new NbtCompound()).contains(StructureTemplate.PALETTES_KEY))
                throw StructureEditing.refuse(Text.literal("%s has several palettes, which can't be edited here".formatted(template)));
        }
        SessionStore store = SessionStore.of(world.getServer());
        StructureEditSession before = store.get(builder);
        if(before != null)
            before.takeOut(world.getServer());
        BlockBox whole = PieceLayout.boundsOf(placements);
        TemplateSnapshot.fill(world, whole, Blocks.AIR.getDefaultState());
        for(PieceLayout.Placement piece : placements)
            TemplateSnapshot.place(world, piece.template(), piece.origin(), piece.rotation());
        // Read once all stand, in case one changed the blocks along another's seam
        List<Piece> pieces = placements.stream().map(piece -> new Piece(piece.template(), piece.origin(), piece.rotation(), piece.box(),
                TemplateSnapshot.read(world, piece.box(), piece.rotation()), List.of(piece.box()), piece.origin())).toList();
        StructureEditSession session = new StructureEditSession(builder, world.getRegistryKey(), id, seed, pieces);
        store.change(world.getServer(), builder, held -> held.withSession(session));
        StructureEditing.log("loaded %s%s, %d apart, %d pieces in %s".formatted(id, seed.map(rolled -> " from the seed " + rolled).orElse(""), store.gapOf(builder), pieces.size(), whole));
        for(Piece piece : pieces)
            StructureEditing.log("  piece %s turned %s in %s".formatted(piece.template(), piece.rotation().asString(), piece.box()));
        return session;
    }

    // Sessions whose owner is not online, which nobody else could close, and `new` builds, which only hold the pause
    public static Absent closeAbsent(MinecraftServer server, boolean evenChanged) {
        SessionStore store = SessionStore.of(server);
        List<Identifier> closed = new ArrayList<>();
        List<Identifier> kept = new ArrayList<>();
        boolean singles = false;
        for(UUID builder : store.absent(server)) {
            singles |= store.endSingle(server, builder);
            StructureEditSession session = store.get(builder);
            if(session == null)
                continue;
            if(!evenChanged && session.hasChanges(server)) {
                kept.add(session.id);
            } else {
                close(server.getOverworld(), builder);
                closed.add(session.id);
            }
        }
        return new Absent(closed, kept, singles);
    }

    public static boolean close(ServerWorld world, UUID builder) {
        SessionStore store = SessionStore.of(world.getServer());
        StructureEditSession session = store.get(builder);
        if(session == null)
            return false;
        session.takeOut(world.getServer());
        store.change(world.getServer(), builder, held -> held.withSession(null));
        return true;
    }

    private void takeOut(MinecraftServer server) {
        ServerWorld world = server.getWorld(dimension);
        // Its dimension may have gone with a datapack
        if(world == null)
            return;
        // A structure block can stand beside the piece its section is in
        List<BuildSections.Section> sections = sections(world);
        for(Piece piece : pieces)
            piece.reach().forEach(box -> TemplateSnapshot.fill(world, box, Blocks.AIR.getDefaultState()));
        for(BuildSections.Section section : sections)
            world.setBlockState(section.block(), Blocks.AIR.getDefaultState(), TemplateSnapshot.AS_IS);
        StructureEditing.log("%s taken out of the world, %d pieces and %d sections cut from them".formatted(id, pieces.size(), sections.size()));
    }

    // Neither is written if two pieces of one template were changed differently
    public Saved save(ServerWorld world) {
        List<BuildSections.Section> sections = sections(world);
        List<Change> changes = changes(world, sections);
        Saved saved = new Saved(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        Map<Identifier, List<Change>> byTemplate = changes.stream().collect(Collectors.groupingBy(change -> change.piece().template(), LinkedHashMap::new, Collectors.toList()));
        byTemplate.forEach((template, copies) -> {
            Change first = copies.getFirst();
            StructureEditing.log("  changed: %s in %s, size %s where it was %s".formatted(template, first.piece().box(),
                    TemplateSnapshot.sizeIn(first.now()).toShortString(), TemplateSnapshot.sizeIn(first.piece().loaded()).toShortString()));
            if(copies.stream().anyMatch(copy -> !copy.now().equals(first.now())))
                saved.conflicts().add(template);
            else
                (write(world, first) ? saved.written() : saved.failed()).add(template);
        });
        // What was saved is the new baseline. The other copies are placed again, or the old one would be saved over it
        List<Piece> updated = new ArrayList<>();
        for(Piece piece : pieces) {
            if(!saved.written().contains(piece.template()) || isCutUp(piece, sections)) {
                updated.add(piece);
                continue;
            }
            Change first = byTemplate.get(piece.template()).getFirst();
            if(changes.stream().anyMatch(change -> change.piece() == piece)) {
                updated.add(piece.saved(first.now()));
                continue;
            }
            Piece copy = piece.withBox(TemplateSnapshot.boxOf(TemplateSnapshot.sizeIn(first.now()), piece.origin(), piece.rotation()));
            TemplateSnapshot.place(world, copy.template(), copy.origin(), copy.rotation());
            updated.add(copy.saved(TemplateSnapshot.read(world, copy.box(), copy.rotation())));
        }
        pieces = List.copyOf(updated);
        SessionStore.of(world.getServer()).changed(world.getServer());
        StructureEditing.log("saved %s: wrote %s, left unwritten for differing copies %s, could not write %s".formatted(id, saved.written(), saved.conflicts(), saved.failed()));
        return saved;
    }

    // False if the template is gone or its file can't be written. The game then goes on with the one it had
    private static boolean write(ServerWorld world, Change change) {
        Piece piece = change.piece();
        StructureTemplateManager manager = world.getStructureTemplateManager();
        StructureTemplate template = manager.getTemplate(piece.template()).orElse(null);
        if(template == null)
            return false;
        NbtCompound nbt = template.writeNbt(new NbtCompound());
        Vec3i size = TemplateSnapshot.sizeIn(change.now());
        BlockPos shift = TemplateSnapshot.turnedBack(piece.placedAt().subtract(piece.origin()), piece.rotation());
        if(!shift.equals(BlockPos.ORIGIN) || !size.equals(template.getSize()))
            TemplateSnapshot.moveEntities(nbt, shift, size);
        nbt.remove(StructureTemplate.PALETTES_KEY);
        nbt.copyFrom(change.now());
        template.readNbt(world.getRegistryManager().getOrThrow(RegistryKeys.BLOCK), nbt);
        if(manager.saveTemplate(piece.template()))
            return true;
        manager.unloadTemplate(piece.template());
        return false;
    }
}
