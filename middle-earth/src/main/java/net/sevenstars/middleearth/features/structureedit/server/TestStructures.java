package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePiecesList;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.structure.Structure;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

// Structures set down for a builder to look at, and taken away again: blocks cleared, entities inside the box removed
public class TestStructures {
    public record Generated(BlockBox box, int pieces) {}

    // Kept with the world, so it can still be taken away after the game was closed
    record Test(RegistryKey<World> dimension, RegistryKey<Structure> structure, ChunkPos chunk) {
        static final Codec<Test> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                World.CODEC.fieldOf("dimension").forGetter(Test::dimension),
                RegistryKey.createCodec(RegistryKeys.STRUCTURE).fieldOf("structure").forGetter(Test::structure),
                ChunkPos.CODEC.fieldOf("chunk").forGetter(Test::chunk)
        ).apply(instance, Test::new));
    }

    // Placed as a real structure, so its markers do their work and the test can be found again
    // One the ground would cut short is placed whole at the builder's height
    public static Generated generate(ServerWorld world, UUID builder, RegistryEntry<Structure> structure, long seed, BlockPos at) throws CommandSyntaxException {
        ChunkPos chunk = new ChunkPos(at);
        StructureAssembly.Assembled assembled = StructureAssembly.fullest(world, structure.value(), seed, chunk);
        StructureStart start = assembled.start();
        if(assembled.freeStanding()) {
            List<StructurePiece> pieces = start.getChildren();
            BlockBox whole = StructurePiece.boundingBox(pieces.stream());
            int rise = at.getY() - pieces.getFirst().getBoundingBox().getMinY();
            rise += Math.max(0, world.getBottomY() + 1 - (whole.getMinY() + rise));
            rise -= Math.max(0, whole.getMaxY() + rise - (world.getTopYInclusive() - 1));
            if(whole.getMinY() + rise <= world.getBottomY())
                throw StructureEditing.refuse(Text.literal("%s from the seed %d is %d blocks tall, more than the world".formatted(structure.getIdAsString(), seed, whole.getBlockCountY())));
            for(StructurePiece piece : pieces)
                piece.translate(0, rise, 0);
            // A start remembers its bounds from before the pieces moved
            start = new StructureStart(structure.value(), chunk, 0, new StructurePiecesList(pieces));
        }
        if(!start.hasChildren())
            throw StructureEditing.refuse(Text.literal("The game put no pieces of %s together from the seed %d here".formatted(structure.getIdAsString(), seed)));
        BlockBox box = StructurePiece.boundingBox(start.getChildren().stream());
        place(world, builder, structure, start, chunk);
        StructureEditing.log("generated %s from the seed %d: %d pieces in %s".formatted(structure.getIdAsString(), seed, start.getChildren().size(), box));
        return new Generated(box, start.getChildren().size());
    }

    // In front of the builder, with what its plugs ask for. The game turns it by the seed, so its size is only known once it is put together
    public static Generated generatePiece(ServerPlayerEntity player, Identifier template, long seed) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        if(world.getStructureTemplateManager().getTemplate(template).isEmpty())
            throw StructureEditing.refuse(Text.literal("No structure and no template " + template));
        RegistryEntry<Structure> carrier = carrierFor(world, template);
        List<StructurePiece> pieces = StructureAssembly.around(world, template, seed, player.getBlockPos());
        if(pieces.isEmpty())
            throw StructureEditing.refuse(Text.literal("The game could not set down %s here".formatted(template)));
        BlockBox first = pieces.getFirst().getBoundingBox();
        BlockPos corner = EditLoading.originInFront(player, Boxes.sizeOf(first));
        // Work out the offset first, translating a piece moves its box too
        BlockPos move = corner.subtract(Boxes.cornerOf(first));
        for(StructurePiece piece : pieces)
            piece.translate(move.getX(), move.getY(), move.getZ());
        ChunkPos chunk = new ChunkPos(corner);
        place(world, player.getUuid(), carrier, new StructureStart(carrier.value(), chunk, 0, new StructurePiecesList(pieces)), chunk);
        BlockBox box = StructurePiece.boundingBox(pieces.stream());
        StructureEditing.log("generated the piece %s from the seed %d: %d pieces in %s, kept as %s".formatted(template, seed, pieces.size(), box, carrier.getIdAsString()));
        return new Generated(box, pieces.size());
    }

    // The structure a piece's start is kept under, just a key. One of the piece's folder, else the first one
    private static RegistryEntry<Structure> carrierFor(ServerWorld world, Identifier template) throws CommandSyntaxException {
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        String folder = template.getPath().split("/")[0];
        List<Identifier> known = structures.getIds().stream().filter(id -> id.getNamespace().equals(template.getNamespace())).sorted().toList();
        return known.stream().filter(id -> id.getPath().startsWith(folder)).findFirst().or(() -> known.stream().findFirst()).flatMap(structures::getEntry)
                .orElseThrow(() -> StructureEditing.refuse(Text.literal("The game has no structure of %s to keep the piece under".formatted(template.getNamespace()))));
    }

    // Found again by its start, and a chunk holds one start of each structure
    private static void place(ServerWorld world, UUID builder, RegistryEntry<Structure> entry, StructureStart start, ChunkPos chunk) throws CommandSyntaxException {
        Structure structure = entry.value();
        Test test = new Test(world.getRegistryKey(), entry.getKey().orElseThrow(), chunk);
        SessionStore store = SessionStore.of(world.getServer());
        if(store.isTest(test))
            clear(world, structure, chunk);
        else if(startIn(world, structure, chunk) != null)
            throw StructureEditing.refuse(Text.literal("A real %s starts in this chunk, and a test here would take its place. Try it some blocks away".formatted(entry.getIdAsString())));
        // Wider than its pieces if it adapts the ground
        start.getBoundingBox().streamChunkPos().forEach(in -> {
            start.place(world, world.getStructureAccessor(), world.getChunkManager().getChunkGenerator(), world.getRandom(),
                    new BlockBox(in.getStartX(), world.getBottomY(), in.getStartZ(), in.getEndX(), world.getTopYInclusive() + 1, in.getEndZ()), in);
            world.getStructureAccessor().addStructureReference(ChunkSectionPos.from(in, 0), structure, chunk.toLong(), world.getChunk(in.x, in.z));
        });
        world.getStructureAccessor().setStructureStart(ChunkSectionPos.from(chunk, 0), structure, start, world.getChunk(chunk.x, chunk.z));
        store.addTest(world.getServer(), builder, test);
    }

    private static @Nullable StructureStart startIn(ServerWorld world, Structure structure, ChunkPos chunk) {
        StructureStart start = world.getStructureAccessor().getStructureStart(ChunkSectionPos.from(chunk, 0), structure, world.getChunk(chunk.x, chunk.z));
        return start != null && start.hasChildren() ? start : null;
    }

    // The ground it was placed on isn't restored
    public static int clearTests(ServerWorld world, UUID builder) {
        SessionStore store = SessionStore.of(world.getServer());
        Map<Boolean, List<Test>> here = store.testsOf(builder).stream().collect(Collectors.partitioningBy(test -> test.dimension().equals(world.getRegistryKey())));
        if(here.get(true).isEmpty())
            return 0;
        store.setTests(world.getServer(), builder, here.get(false));
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        return (int) here.get(true).stream().filter(test -> structures.contains(test.structure()) && clear(world, structures.get(test.structure()), test.chunk())).count();
    }

    private static boolean clear(ServerWorld world, Structure structure, ChunkPos chunk) {
        StructureStart start = startIn(world, structure, chunk);
        if(start == null)
            return false;
        BlockBox box = StructurePiece.boundingBox(start.getChildren().stream());
        for(Entity entity : world.getOtherEntities(null, Box.from(box), entity -> !(entity instanceof PlayerEntity)))
            entity.discard();
        for(StructurePiece piece : start.getChildren())
            TemplateSnapshot.fill(world, piece.getBoundingBox(), Blocks.AIR.getDefaultState());
        start.getBoundingBox().streamChunkPos().forEach(in -> {
            Chunk within = world.getChunk(in.x, in.z);
            within.getStructureReferences(structure).remove(chunk.toLong());
            within.markNeedsSaving();
        });
        world.getStructureAccessor().setStructureStart(ChunkSectionPos.from(chunk, 0), structure, StructureStart.DEFAULT, world.getChunk(chunk.x, chunk.z));
        StructureEditing.log("took away the generated structure in %s, %d pieces".formatted(box, start.getChildren().size()));
        return true;
    }
}
