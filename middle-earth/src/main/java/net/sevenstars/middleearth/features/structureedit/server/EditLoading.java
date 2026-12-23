package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKeys;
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
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.structureedit.BuildSections.Section;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

// From the template files to pieces in the world
public class EditLoading {
    private static final int DISTANCE_IN_FRONT = 3;
    // Always assembled in this chunk, then moved, so a seed gives the same pieces anywhere
    private static final ChunkPos ASSEMBLY_CHUNK = new ChunkPos(0, 0);

    public static void refuseUnsaved(ServerPlayerEntity player) throws CommandSyntaxException {
        MinecraftServer server = player.getEntityWorld().getServer();
        StructureEditSession open = SessionStore.of(server).get(player.getUuid());
        if(open != null && open.hasChanges(server))
            throw StructureEditing.refuse(Text.literal("%s has changes that are not saved. /structedit save them or /structedit close first".formatted(open.getId())));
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

    public static StructureEditSession loadStructure(ServerPlayerEntity player, Identifier id, long seed, int gap) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        Structure structure = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getOptionalValue(id)
                .orElseThrow(() -> StructureEditing.refuse(Text.literal("No structure " + id)));
        refuseUnsaved(player);
        for(Identifier template : assembled(world, structure, seed).stream().map(PieceLayout.Placement::template).distinct().toList())
            ModSources.refresh(world, template);
        // Again, as newer plugs may ask for other pieces
        List<PieceLayout.Placement> assembled = assembled(world, structure, seed);
        if(assembled.isEmpty())
            throw StructureEditing.refuse(Text.literal("Could not put %s together from the seed %d. Another seed may do, and only structures made of jigsaw pieces can be loaded".formatted(id, seed)));

        List<PieceLayout.Placement> spread = PieceLayout.spread(assembled, gap);
        BlockBox whole = PieceLayout.boundsOf(spread);
        BlockPos corner = originInFront(player, Boxes.sizeOf(whole));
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

    private static List<PieceLayout.Placement> assembled(ServerWorld world, Structure structure, long seed) {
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
        BlockBox whole = PieceLayout.boundsOf(placements);
        refuseOverUnsaved(world, builder, whole, placements);
        SessionStore store = SessionStore.of(world.getServer());
        StructureEditSession before = store.get(builder);
        if(before != null)
            before.takeOut(world.getServer());
        TemplateSnapshot.fill(world, whole, Blocks.AIR.getDefaultState());
        for(PieceLayout.Placement piece : placements)
            TemplateSnapshot.place(world, piece.template(), piece.origin(), piece.rotation());
        // Read once all stand, in case one changed the blocks along another's seam
        List<StructureEditSession.Piece> pieces = placements.stream().map(piece -> new StructureEditSession.Piece(piece.template(), piece.origin(), piece.rotation(), piece.box(),
                TemplateSnapshot.read(world, piece.box(), piece.rotation()), List.of(piece.box()), piece.origin())).toList();
        StructureEditSession session = new StructureEditSession(world.getRegistryKey(), id, seed, pieces);
        store.setSession(world.getServer(), builder, session);
        StructureEditing.log("loaded %s%s, %d pieces in %s".formatted(id, seed.map(rolled -> " from the seed " + rolled).orElse(""), pieces.size(), whole));
        for(StructureEditSession.Piece piece : pieces)
            StructureEditing.log("  piece %s turned %s in %s".formatted(piece.template(), piece.rotation().asString(), piece.box()));
        return session;
    }

    // Everything between the pieces is cleared too. What the builder has open goes anyway, and was checked before
    private static void refuseOverUnsaved(ServerWorld world, UUID builder, BlockBox whole, List<PieceLayout.Placement> placements) throws CommandSyntaxException {
        StructureEditSession own = StructureEditSession.ofIn(world, builder);
        SessionStore.of(world.getServer()).refuseOthers(world, own, whole);
        List<Section> cut = own == null ? List.of() : own.sections(world);
        // A search does not reach across a large structure
        for(Section section : StructureEditSession.sectionsNear(world, Stream.concat(Stream.of(whole), placements.stream().map(PieceLayout.Placement::box)))) {
            if((section.box().intersects(whole) || whole.contains(section.block())) && !cut.contains(section) && !TemplateSnapshot.isSaved(world, section))
                throw StructureEditing.refuse(Text.literal("%s stands there and is not saved. /structedit save it, or load this somewhere else".formatted(section.template())));
        }
    }
}
