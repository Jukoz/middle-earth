package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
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
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

// Pieces set apart, edits saved to each template. /structedit test shows the structure put together
public class StructureEditSession {
    public static final int MAXIMUM_GAP = 64;
    // Always assembled in this chunk, then moved, so a seed gives the same pieces anywhere
    private static final ChunkPos ASSEMBLY_CHUNK = new ChunkPos(0, 0);

    // Reach is all the piece has covered, so closing also clears what a shrink left behind
    public record Piece(Identifier template, BlockPos origin, BlockRotation rotation, BlockBox box, NbtCompound loaded, BlockBox reach) {
        // Loot table seeds are left out of what comes back from the save
        static final Codec<Piece> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("template").forGetter(Piece::template),
                BlockPos.CODEC.fieldOf("origin").forGetter(Piece::origin),
                BlockRotation.CODEC.fieldOf("rotation").forGetter(Piece::rotation),
                BlockBox.CODEC.fieldOf("box").forGetter(Piece::box),
                NbtCompound.CODEC.xmap(TemplateSnapshot::withoutSeeds, Function.identity()).fieldOf("loaded").forGetter(Piece::loaded),
                BlockBox.CODEC.fieldOf("reach").forGetter(Piece::reach)
        ).apply(instance, Piece::new));

        public Piece(Identifier template, BlockPos origin, BlockRotation rotation, BlockBox box, NbtCompound loaded) {
            this(template, origin, rotation, box, loaded, box);
        }

        Piece withBox(BlockBox resized) {
            return new Piece(template, originOf(resized, rotation), rotation, resized, loaded, spanning(reach, resized));
        }
    }

    static BlockBox spanning(BlockBox first, BlockBox second) {
        return BlockBox.encompass(List.of(first, second)).orElseThrow();
    }

    public record Saved(List<Identifier> written, List<Identifier> conflicts) {}

    static final Codec<StructureEditSession> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.STRING_CODEC.fieldOf("builder").forGetter(session -> session.builder),
            World.CODEC.fieldOf("dimension").forGetter(session -> session.dimension),
            Identifier.CODEC.fieldOf("structure").forGetter(session -> session.structure),
            Codec.LONG.fieldOf("seed").forGetter(session -> session.seed),
            Piece.CODEC.listOf().fieldOf("pieces").forGetter(session -> session.pieces)
    ).apply(instance, StructureEditSession::new));

    private final UUID builder;
    private final RegistryKey<World> dimension;
    private final Identifier structure;
    private final long seed;
    private List<Piece> pieces;

    StructureEditSession(UUID builder, RegistryKey<World> dimension, Identifier structure, long seed, List<Piece> pieces) {
        this.builder = builder;
        this.dimension = dimension;
        this.structure = structure;
        this.seed = seed;
        this.pieces = List.copyOf(pieces);
    }

    // The builder's session when it is in this world's dimension
    public static @Nullable StructureEditSession ofIn(ServerWorld world, UUID builder) {
        StructureEditSession session = SessionStore.of(world.getServer()).get(builder);
        return session == null || !session.dimension.equals(world.getRegistryKey()) ? null : session;
    }

    public static @Nullable Piece pieceAt(ServerWorld world, UUID builder, BlockPos pos) {
        StructureEditSession session = ofIn(world, builder);
        return session == null ? null : session.pieceContaining(pos);
    }

    public static void register() {
        // A frozen game isn't saved, so sessions that came back with the world freeze it again
        ServerLifecycleEvents.SERVER_STARTED.register(WorldFreeze::pause);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WorldFreeze.endSingle(server, handler.getPlayer().getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            WorldFreeze.clear();
            TestStructures.clear();
        });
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

    // Null on success, else the piece in the way
    public @Nullable Piece expand(ServerWorld world, Piece piece, Direction side, int blocks) {
        BlockBox box = piece.box();
        return resize(world, piece, spanning(box, box.offset(side.getOffsetX() * blocks, side.getOffsetY() * blocks, side.getOffsetZ() * blocks)));
    }

    // Anything outside the box stays in the world, to take in again or clear by hand
    public @Nullable Piece resize(ServerWorld world, Piece piece, BlockBox resized) {
        BlockBox box = piece.box();
        for(Piece other : pieces) {
            if(other != piece && other.box().intersects(resized)) {
                StructureEditing.log("%s not given the bounds %s: %s in %s is in the way".formatted(piece.template(), resized, other.template(), other.box()));
                return other;
            }
        }
        for(BlockBox added : BoxParts.without(resized, box)) {
            for(BlockPos pos : BlockPos.iterate(added.getMinX(), added.getMinY(), added.getMinZ(), added.getMaxX(), added.getMaxY(), added.getMaxZ())) {
                if(world.isInBuildLimit(pos) && world.getBlockState(pos).isAir())
                    world.setBlockState(pos, Blocks.STRUCTURE_VOID.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
        }
        replace(piece, piece.withBox(resized));
        BuilderSync.refresh(world.getServer(), builder);
        SessionStore.of(world.getServer()).markDirty();
        StructureEditing.log("%s given the bounds %s where it had %s".formatted(piece.template(), resized, box));
        return null;
    }

    private void replace(Piece old, Piece replacement) {
        List<Piece> changed = new ArrayList<>(pieces);
        changed.set(changed.indexOf(old), replacement);
        pieces = List.copyOf(changed);
    }

    private static BlockPos originOf(BlockBox box, BlockRotation rotation) {
        return switch (rotation) {
            case NONE -> new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ());
            case CLOCKWISE_90 -> new BlockPos(box.getMaxX(), box.getMinY(), box.getMinZ());
            case CLOCKWISE_180 -> new BlockPos(box.getMaxX(), box.getMinY(), box.getMaxZ());
            case COUNTERCLOCKWISE_90 -> new BlockPos(box.getMinX(), box.getMinY(), box.getMaxZ());
        };
    }

    public boolean hasChanges(MinecraftServer server) {
        ServerWorld world = server.getWorld(dimension);
        if(world == null)
            return false;
        for(Piece piece : pieces) {
            StructureTemplate template = world.getStructureTemplateManager().getTemplate(piece.template()).orElse(null);
            if(template != null && !TemplateSnapshot.read(world, piece, piece.loaded()).equals(piece.loaded()))
                return true;
        }
        return false;
    }

    UUID getBuilder() {
        return builder;
    }

    public RegistryKey<World> getDimension() {
        return dimension;
    }

    public Identifier getStructure() {
        return structure;
    }

    public long getSeed() {
        return seed;
    }

    public List<Piece> getPieces() {
        return pieces;
    }

    public static @Nullable StructureEditSession load(ServerWorld world, UUID builder, RegistryEntry<Structure> structure, Identifier id, long seed, Function<Vec3i, BlockPos> cornerFor) {
        StructureStart start = StructureAssembly.fullest(world, structure, seed, ASSEMBLY_CHUNK).start();
        if(!start.hasChildren()) {
            StructureEditing.log("%s from the seed %d: the game put no pieces together".formatted(id, seed));
            return null;
        }

        List<Piece> assembled = templatePieces(world, start);
        if(assembled.isEmpty()) {
            StructureEditing.log("%s from the seed %d: %d pieces, none of them a template of its own".formatted(id, seed, start.getChildren().size()));
            return null;
        }

        List<Piece> placed = PieceLayout.spread(assembled, SessionStore.of(world.getServer()).gapOf(builder));
        BlockBox whole = PieceLayout.boundsOf(placed);
        BlockPos corner = cornerFor.apply(new Vec3i(whole.getBlockCountX(), whole.getBlockCountY(), whole.getBlockCountZ()));
        Vec3i move = new Vec3i(corner.getX() - whole.getMinX(), corner.getY() - whole.getMinY(), corner.getZ() - whole.getMinZ());
        List<Piece> pieces = new ArrayList<>();
        for(Piece piece : placed)
            pieces.add(new Piece(piece.template(), piece.origin().add(move), piece.rotation(), piece.box().offset(move.getX(), move.getY(), move.getZ()), piece.loaded()));

        return open(world, builder, id, seed, pieces);
    }

    // One template alone. Unlike a structure block it keeps the animals and the open cells when saved
    public static StructureEditSession loadPiece(ServerWorld world, UUID builder, Identifier id, StructureTemplate template, BlockPos corner) {
        BlockBox box = TemplateSnapshot.boxOf(template, corner, BlockRotation.NONE);
        return open(world, builder, id, 0, List.of(new Piece(id, corner, BlockRotation.NONE, box, new NbtCompound())));
    }

    private static StructureEditSession open(ServerWorld world, UUID builder, Identifier id, long seed, List<Piece> pieces) {
        close(world, builder);
        TemplateSnapshot.fill(world, PieceLayout.boundsOf(pieces), Blocks.AIR.getDefaultState());
        List<Piece> loaded = new ArrayList<>();
        for(Piece piece : pieces)
            loaded.add(TemplateSnapshot.place(world, piece));
        // A piece changes the blocks along its seam after the earlier one was read, so read them all again
        loaded.replaceAll(piece -> new Piece(piece.template(), piece.origin(), piece.rotation(), piece.box(), TemplateSnapshot.read(world, piece, null)));
        StructureEditSession session = new StructureEditSession(builder, world.getRegistryKey(), id, seed, loaded);
        SessionStore store = SessionStore.of(world.getServer());
        store.put(session);
        BuilderSync.refresh(world.getServer(), builder);
        WorldFreeze.pause(world.getServer());
        StructureEditing.log("loaded %s from the seed %d, %d apart, %d pieces in %s".formatted(id, seed, store.gapOf(builder), loaded.size(), PieceLayout.boundsOf(loaded)));
        for(Piece piece : loaded)
            StructureEditing.log("  piece %s turned %s in %s".formatted(piece.template(), piece.rotation().asString(), piece.box()));
        return session;
    }

    private static List<Piece> templatePieces(ServerWorld world, StructureStart start) {
        StructureTemplateManager manager = world.getStructureTemplateManager();
        List<Piece> found = new ArrayList<>();
        for(StructurePiece child : start.getChildren()) {
            if(!(child instanceof PoolStructurePiece piece))
                continue;
            for(Identifier template : StructureAssembly.templatesOf(piece.getPoolElement())) {
                StructureTemplate known = manager.getTemplate(template).orElse(null);
                if(known != null)
                    found.add(new Piece(template, piece.getPos(), piece.getRotation(), TemplateSnapshot.boxOf(known, piece.getPos(), piece.getRotation()), new NbtCompound()));
            }
        }
        return found;
    }

    // Sessions in this dimension whose owner is not online, which nobody else could close
    public static int closeOrphans(ServerWorld world) {
        int closed = 0;
        SessionStore store = SessionStore.of(world.getServer());
        for(UUID builder : store.builders()) {
            StructureEditSession session = store.get(builder);
            if(session != null && session.dimension.equals(world.getRegistryKey()) && world.getServer().getPlayerManager().getPlayer(builder) == null && close(world, builder))
                closed++;
        }
        return closed;
    }

    public static boolean close(ServerWorld world, UUID builder) {
        SessionStore store = SessionStore.of(world.getServer());
        StructureEditSession session = store.get(builder);
        if(session == null)
            return false;
        ServerWorld held = session.dimension.equals(world.getRegistryKey()) ? world : world.getServer().getWorld(session.dimension);
        if(held == null)
            return false;
        store.remove(builder);
        BuilderSync.refresh(world.getServer(), builder);
        StructureEditing.log("closed %s, %d pieces taken out of the world".formatted(session.structure, session.pieces.size()));
        for(Piece piece : session.pieces)
            TemplateSnapshot.fill(held, piece.reach(), Blocks.AIR.getDefaultState());
        WorldFreeze.pause(world.getServer());
        return true;
    }

    // Neither is written if two pieces of one template were changed differently
    public Saved save(ServerWorld world) {
        StructureTemplateManager manager = world.getStructureTemplateManager();
        Map<Identifier, NbtCompound> changed = new LinkedHashMap<>();
        List<Identifier> conflicts = new ArrayList<>();
        for(Piece piece : pieces) {
            StructureTemplate template = manager.getTemplate(piece.template()).orElse(null);
            if(template == null)
                continue;
            NbtCompound now = TemplateSnapshot.read(world, piece, piece.loaded());
            if(now.equals(piece.loaded()))
                continue;
            StructureEditing.log("  changed: %s in %s, size %s where it was %s".formatted(piece.template(), piece.box(),
                    now.getListOrEmpty(TemplateSnapshot.SIZE), piece.loaded().getListOrEmpty(TemplateSnapshot.SIZE)));
            NbtCompound other = changed.put(piece.template(), now);
            if(other != null && !other.equals(now) && !conflicts.contains(piece.template()))
                conflicts.add(piece.template());
        }
        List<Identifier> written = new ArrayList<>();
        for(Map.Entry<Identifier, NbtCompound> entry : changed.entrySet()) {
            if(!conflicts.contains(entry.getKey()) && writeTemplate(world, entry.getKey(), entry.getValue()))
                written.add(entry.getKey());
        }
        // What was saved is the new baseline. Other pieces of that template are updated, or the old one would be saved over it
        List<Piece> updated = new ArrayList<>(pieces);
        for(int i = 0; i < updated.size(); i++) {
            Piece piece = updated.get(i);
            if(written.contains(piece.template()))
                updated.set(i, TemplateSnapshot.place(world, piece));
        }
        pieces = List.copyOf(updated);
        BuilderSync.refresh(world.getServer(), builder);
        SessionStore.of(world.getServer()).markDirty();
        StructureEditing.log("saved %s: wrote %s, left unwritten for differing copies %s, %d pieces unchanged".formatted(structure, written, conflicts,
                pieces.stream().filter(piece -> !changed.containsKey(piece.template())).count()));
        return new Saved(written, conflicts);
    }

    private static boolean writeTemplate(ServerWorld world, Identifier id, NbtCompound blocks) {
        StructureTemplateManager manager = world.getStructureTemplateManager();
        StructureTemplate template = manager.getTemplateOrBlank(id);
        NbtCompound nbt = template.writeNbt(new NbtCompound());
        nbt.put(TemplateSnapshot.SIZE, blocks.getListOrEmpty(TemplateSnapshot.SIZE));
        nbt.remove(TemplateSnapshot.PALETTES);
        nbt.put(TemplateSnapshot.PALETTE, blocks.getListOrEmpty(TemplateSnapshot.PALETTE));
        nbt.put(TemplateSnapshot.BLOCKS, blocks.getListOrEmpty(TemplateSnapshot.BLOCKS));
        template.readNbt(world.getRegistryManager().getOrThrow(RegistryKeys.BLOCK), nbt);
        if(!manager.saveTemplate(id))
            return false;
        return true;
    }
}
