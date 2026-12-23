package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.BuildSections.Section;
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

    // Reach is every box the piece has had, so closing also clears what a shrink or a move left behind.
    // PlacedAt is the origin its template's entities are counted from, which a resize moves away from
    public record Piece(Identifier template, BlockPos origin, BlockRotation rotation, BlockBox box, NbtCompound loaded, List<BlockBox> reach, BlockPos placedAt) implements EditTarget {
        // The first version had one box as reach, loot table seeds in loaded and no placed_at, which is null until the session is read
        static final Codec<Piece> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("template").forGetter(Piece::template),
                BlockPos.CODEC.fieldOf("origin").forGetter(Piece::origin),
                BlockRotation.CODEC.fieldOf("rotation").forGetter(Piece::rotation),
                BlockBox.CODEC.fieldOf("box").forGetter(Piece::box),
                NbtCompound.CODEC.xmap(TemplateSnapshot::withoutSeeds, Function.identity()).fieldOf("loaded").forGetter(Piece::loaded),
                Codec.withAlternative(BlockBox.CODEC.listOf(), BlockBox.CODEC, List::of).fieldOf("reach").forGetter(Piece::reach),
                BlockPos.CODEC.optionalFieldOf("placed_at").forGetter(piece -> Optional.of(piece.placedAt))
        ).apply(instance, (template, origin, rotation, box, loaded, reach, placedAt) -> new Piece(template, origin, rotation, box, loaded, reach, placedAt.orElse(null))));

        Piece withBox(BlockBox resized) {
            List<BlockBox> covered = Boxes.covers(reach, resized) ? reach
                    : Stream.concat(reach.stream().filter(box -> !Boxes.covers(List.of(resized), box)), Stream.of(resized)).toList();
            return new Piece(template, TemplateSnapshot.originOf(resized, rotation), rotation, resized, loaded, covered, placedAt);
        }

        // Its template now holds these blocks
        Piece saved(NbtCompound now) {
            return new Piece(template, origin, rotation, box, now, reach, origin);
        }
    }

    private record Change(Piece piece, NbtCompound now) {}

    // The id is saved as "structure"
    static final MapCodec<StructureEditSession> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            World.CODEC.fieldOf("dimension").forGetter(session -> session.dimension),
            Identifier.CODEC.fieldOf("structure").forGetter(session -> session.id),
            Codec.LONG.optionalFieldOf("seed").forGetter(session -> session.seed),
            Piece.CODEC.listOf().fieldOf("pieces").forGetter(session -> session.pieces)
    ).apply(instance, StructureEditSession::read));

    private final RegistryKey<World> dimension;
    private final Identifier id;
    private final Optional<Long> seed;
    private List<Piece> pieces;

    StructureEditSession(RegistryKey<World> dimension, Identifier id, Optional<Long> seed, List<Piece> pieces) {
        this.dimension = dimension;
        this.id = id;
        this.seed = seed;
        this.pieces = List.copyOf(pieces);
    }

    // The first version gave a single piece the seed 0
    private static StructureEditSession read(RegistryKey<World> dimension, Identifier id, Optional<Long> seed, List<Piece> pieces) {
        if(pieces.stream().allMatch(piece -> piece.placedAt() != null))
            return new StructureEditSession(dimension, id, seed, pieces);
        return new StructureEditSession(dimension, id, seed.filter(rolled -> rolled != 0 || pieces.size() > 1), pieces.stream().map(piece -> piece.saved(piece.loaded())).toList());
    }

    // The builder's session when it is in this world's dimension
    public static @Nullable StructureEditSession ofIn(ServerWorld world, UUID builder) {
        StructureEditSession session = SessionStore.of(world.getServer()).get(builder);
        return session == null || !session.dimension.equals(world.getRegistryKey()) ? null : session;
    }

    public void expand(ServerWorld world, Piece piece, Direction side, int blocks) throws CommandSyntaxException {
        BlockBox box = piece.box();
        resize(world, piece, BlockBox.createEncompassing(box, box.offset(side.getOffsetX() * blocks, side.getOffsetY() * blocks, side.getOffsetZ() * blocks)));
    }

    // Anything outside the box stays in the world, to take in again or clear by hand
    public void resize(ServerWorld world, Piece piece, BlockBox resized) throws CommandSyntaxException {
        BlockBox box = piece.box();
        BuildSectionEditing.requireFits(world, resized);
        SessionStore store = SessionStore.of(world.getServer());
        store.refuseOthers(world, this, resized);
        List<Piece> changed = new ArrayList<>(pieces);
        changed.set(changed.indexOf(piece), piece.withBox(resized));
        Piece inTheWay = inTheWay(changed, piece.template());
        if(inTheWay != null) {
            StructureEditing.log("%s not given the bounds %s: %s in %s is in the way".formatted(piece.template(), resized, inTheWay.template(), inTheWay.box()));
            throw StructureEditing.refuse(StructureEditing.text("structure_bounds.in_the_way", inTheWay.template()));
        }
        BlockPos.stream(resized).filter(pos -> !box.contains(pos) && world.getBlockState(pos).isAir())
                .forEach(pos -> world.setBlockState(pos, Blocks.STRUCTURE_VOID.getDefaultState(), TemplateSnapshot.AS_IS));
        pieces = List.copyOf(changed);
        store.changed(world.getServer());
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
        return world != null && (!unsavedSections(world).isEmpty() || !changes(world, cuts(world)).isEmpty());
    }

    private List<Change> changes(ServerWorld world, List<Section> cuts) {
        List<Change> changes = new ArrayList<>();
        for(Piece piece : pieces) {
            if(isCutUp(piece, cuts))
                continue;
            NbtCompound now = TemplateSnapshot.read(world, piece.box(), piece.rotation());
            if(!now.equals(piece.loaded()))
                changes.add(new Change(piece, now));
        }
        return changes;
    }

    // Saved as its sections instead
    private static boolean isCutUp(Piece piece, List<Section> cuts) {
        return Boxes.covers(cuts.stream().map(Section::box).toList(), piece.box());
    }

    private Stream<BlockBox> reached() {
        return pieces.stream().flatMap(piece -> piece.reach().stream());
    }

    boolean holds(BlockBox box) {
        return reached().anyMatch(whole -> Boxes.covers(List.of(whole), box));
    }

    boolean reaches(BlockBox box) {
        return reached().anyMatch(box::intersects);
    }

    // Everything cut out of the pieces, which goes when those are cleared
    List<Section> sections(ServerWorld world) {
        return sectionsNear(world, reached()).stream().filter(section -> holds(section.box())).toList();
    }

    static List<Section> sectionsNear(ServerWorld world, Stream<BlockBox> boxes) {
        return boxes.flatMap(box -> {
            // Only loaded chunks are searched, and an absent builder's may not be
            box.expand(1).streamChunkPos().forEach(chunk -> world.getChunk(chunk.x, chunk.z));
            return BuildSections.near(world, box.getCenter()).stream();
        }).distinct().toList();
    }

    // A box with the name of a piece is left from when `load` made sections, and would be saved over that piece
    boolean isPiece(Section section) {
        return pieces.stream().anyMatch(piece -> piece.template().equals(section.template()));
    }

    // The ones that are saved, each to its own template
    private List<Section> cuts(ServerWorld world) {
        return sections(world).stream().filter(section -> !isPiece(section)).toList();
    }

    List<Section> unsavedSections(ServerWorld world) {
        return cuts(world).stream().filter(section -> !TemplateSnapshot.isSaved(world, section)).toList();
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

    void takeOut(MinecraftServer server) {
        ServerWorld world = server.getWorld(dimension);
        // Its dimension may have gone with a datapack
        if(world == null)
            return;
        // A structure block can stand beside the piece its section is in
        List<Section> sections = sections(world);
        for(Piece piece : pieces)
            piece.reach().forEach(box -> TemplateSnapshot.fill(world, box, Blocks.AIR.getDefaultState()));
        for(Section section : sections)
            world.setBlockState(section.block(), Blocks.AIR.getDefaultState(), TemplateSnapshot.AS_IS);
        StructureEditing.log("%s taken out of the world, %d pieces and %d sections cut from them".formatted(id, pieces.size(), sections.size()));
    }

    // Neither is written if two pieces of one template were changed differently
    public void save(ServerWorld world, EditSaving.Saved saved) {
        List<Section> cuts = cuts(world);
        List<Change> changes = changes(world, cuts);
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
            if(!saved.written().contains(piece.template()) || isCutUp(piece, cuts)) {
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
        SessionStore.of(world.getServer()).sessionChanged(world.getServer());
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
