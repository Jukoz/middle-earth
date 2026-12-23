package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.StructureBlockBlockEntity;
import net.minecraft.block.enums.StructureBlockMode;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.BuildSections.Section;
import net.sevenstars.middleearth.features.structureedit.EditTarget;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Stream;

public class BuildSectionEditing {
    // As the metadata of a structure block that stands in an open cell. A block that saves has no other use for it
    static final String OPEN_CELL = "open_cell";

    // Not too large, and inside the world
    public static boolean fits(ServerWorld world, BlockBox box) {
        int limit = StructureEditing.MAXIMUM_SIZE;
        return box.getBlockCountX() <= limit && box.getBlockCountY() <= limit && box.getBlockCountZ() <= limit
                && world.isInBuildLimit(Boxes.cornerOf(box)) && world.isInBuildLimit(new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()));
    }

    private static String shownSize(BlockBox box) {
        return "%dx%dx%d".formatted(box.getBlockCountX(), box.getBlockCountY(), box.getBlockCountZ());
    }

    // Empty block by the box nearest the first corner, in no section. Buried boxes use the block below the first corner if it is free, else none
    private static @Nullable BlockPos blockFor(ServerWorld world, BlockBox box, List<Section> sections) {
        BlockPos corner = Boxes.cornerOf(box);
        BlockBox around = box.expand(1);
        BlockPos nearest = BlockPos.findClosest(corner, Math.max(box.getBlockCountX(), box.getBlockCountZ()), box.getBlockCountY(),
                pos -> around.contains(pos) && !box.contains(pos) && world.isInBuildLimit(pos) && world.getBlockState(pos).isAir() && EditTarget.at(sections.stream(), pos) == null)
                .map(BlockPos::toImmutable).orElse(null);
        if(nearest != null)
            return nearest;
        // Boxed in: the block below the corner, if nothing is lost by a structure block there
        BlockPos below = corner.down();
        return world.isInBuildLimit(below) && world.getBlockState(below).isReplaceable() && world.getBlockEntity(below) == null && EditTarget.at(sections.stream(), below) == null ? below : null;
    }

    private static void place(ServerWorld world, ServerPlayerEntity player, Identifier id, BlockBox box, BlockPos at) {
        boolean open = world.getBlockState(at).isOf(Blocks.STRUCTURE_VOID);
        world.setBlockState(at, Blocks.STRUCTURE_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        StructureBlockBlockEntity block = blockOf(world, at);
        block.setMode(StructureBlockMode.SAVE);
        block.setTemplateName(id);
        block.setIgnoreEntities(true);
        block.setAuthor(player);
        if(open)
            block.setMetadata(OPEN_CELL);
        setBox(block, box);
    }

    // An open cell is open again
    private static void takeAway(ServerWorld world, BlockPos at) {
        boolean open = blockOf(world, at).getMetadata().equals(OPEN_CELL);
        world.setBlockState(at, (open ? Blocks.STRUCTURE_VOID : Blocks.AIR).getDefaultState(), Block.NOTIFY_ALL);
    }

    private static StructureBlockBlockEntity blockOf(ServerWorld world, BlockPos at) {
        return (StructureBlockBlockEntity) world.getBlockEntity(at);
    }

    private static void setBox(StructureBlockBlockEntity block, BlockBox box) {
        block.setOffset(Boxes.cornerOf(box).subtract(block.getPos()));
        block.setSize(Boxes.sizeOf(box));
        changed(block);
    }

    // Saves it and sends it to the clients
    static void changed(BlockEntity entity) {
        entity.markDirty();
        entity.getWorld().updateListeners(entity.getPos(), entity.getCachedState(), entity.getCachedState(), Block.NOTIFY_ALL);
    }

    // The structure block moves if the box would hold it, which leaves its cell out of the save, or if it is too far for its offset
    public static void resize(ServerWorld world, ServerPlayerEntity player, Section section, BlockBox box) throws CommandSyntaxException {
        requireFits(world, box);
        BlockPos at = section.block();
        if(!box.contains(at) && Boxes.cornerOf(box).getChebyshevDistance(at) <= StructureEditing.MAXIMUM_SIZE) {
            setBox(blockOf(world, at), box);
        } else {
            List<Section> others = BuildSections.near(world, at).stream().filter(other -> !other.equals(section)).toList();
            at = blockFor(world, box, others);
            if(at == null)
                throw StructureEditing.refuse(StructureEditing.text("build_section.no_room"));
            place(world, player, section.template(), box, at);
            takeAway(world, section.block());
        }
        StructureEditing.log("%s given the bounds %s where it had %s, by its structure block at %s".formatted(section.template(), box, section.box(), at.toShortString()));
    }

    public static void rename(ServerWorld world, Section section, Identifier name) {
        StructureBlockBlockEntity block = blockOf(world, section.block());
        block.setTemplateName(name);
        changed(block);
        StructureEditing.log("%s is now named %s".formatted(section.template(), name));
    }

    public static void remove(ServerWorld world, Section section) {
        takeAway(world, section.block());
        StructureEditing.log("%s is no section any more, its structure block at %s taken away".formatted(section.template(), section.block().toShortString()));
    }

    // Skips other sections' blocks inside the box, like a build's open blocks
    public static boolean save(ServerWorld world, Section section) {
        String author = world.getBlockEntity(section.block()) instanceof StructureBlockBlockEntity block
                ? block.createNbt(world.getRegistryManager()).getString(StructureBlockBlockEntity.AUTHOR_KEY, "") : "";
        if(!StructureBlockBlockEntity.saveStructure(world, section.template(), Boxes.cornerOf(section.box()), Boxes.sizeOf(section.box()), true, author, true, List.of(Blocks.STRUCTURE_BLOCK))) {
            // Or the game goes on with a template that has no file
            world.getStructureTemplateManager().unloadTemplate(section.template());
            return false;
        }
        StructureEditing.log("saved the section %s, %s".formatted(section.template(), section.box()));
        return true;
    }

    // Box between two corners becomes the piece's or section's bounds. With a name, a new section instead
    public static void setBounds(ServerWorld world, ServerPlayerEntity player, BlockPos anchor, BlockPos first, BlockPos second, String name) throws CommandSyntaxException {
        if(!StructureEditing.isNear(world, second, first) || !StructureEditing.isNear(world, second, anchor))
            throw StructureEditing.refuse(StructureEditing.text("structure_bounds.far"));
        // Both corners on one block is a slip
        if(first.equals(second))
            throw StructureEditing.refuse(StructureEditing.text("structure_bounds.same_corner"));
        BlockBox box = BlockBox.create(first, second);
        if(!name.isBlank()) {
            create(player, named(name), box, null);
            return;
        }
        EditTarget target = EditTargets.at(world, player, anchor);
        switch(target) {
            case StructureEditSession.Piece piece -> StructureEditSession.ofIn(world, player.getUuid()).resize(world, piece, box);
            case Section section -> resize(world, player, section, box);
            case null, default -> throw StructureEditing.refuse(StructureEditing.text("structure_bounds.no_build"));
        }
        StructureEditing.tell(player, StructureEditing.text("structure_bounds.set", target.template().getPath(), shownSize(box)));
    }

    static void requireFits(ServerWorld world, BlockBox box) throws CommandSyntaxException {
        if(!fits(world, box))
            throw StructureEditing.refuse(StructureEditing.text("structure_bounds.too_big", StructureEditing.MAXIMUM_SIZE));
    }

    private static Identifier named(String typed) throws CommandSyntaxException {
        Identifier id = BuildSections.named(typed);
        if(id == null)
            throw StructureEditing.refuse(StructureEditing.text("build_section.bad_name"));
        return id;
    }

    // For a template to be made: a name that can be a file, and that nothing has yet
    static void requireFree(ServerWorld world, List<Section> sections, Identifier id) throws CommandSyntaxException {
        named(id.toString());
        if(world.getStructureTemplateManager().getTemplate(id).isPresent() || sections.stream().anyMatch(section -> section.template().equals(id)))
            throw StructureEditing.refuse(StructureEditing.text("build_section.taken", id.getPath()));
    }

    // Its structure block goes below the first corner, out of the way, unless that would replace a chest or a block of another build
    public static Section createInFront(ServerPlayerEntity player, Identifier id, Vec3i size) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        BlockPos corner = EditLoading.originInFront(player, size);
        BlockPos below = corner.down();
        boolean free = world.isInBuildLimit(below) && world.getBlockEntity(below) == null && EditTargets.at(world, player, below) == null;
        return create(player, id, BlockBox.create(corner, corner.add(size).add(-1, -1, -1)), free ? below : null);
    }

    // A new section for the box, which cuts up or overlaps the sections it lies in. Without a place for the structure block it gets a free one
    public static Section create(ServerPlayerEntity player, Identifier id, BlockBox box, @Nullable BlockPos structureBlockAt) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        List<Section> sections = BuildSections.near(world, box.getCenter());
        requireFits(world, box);
        requireFree(world, sections, id);
        BlockPos at = structureBlockAt == null ? blockFor(world, box, sections) : structureBlockAt;
        if(at == null)
            throw StructureEditing.refuse(StructureEditing.text("build_section.no_room"));
        place(world, player, id, box, at);
        // Cut out of an open piece it is part of that, and goes with it
        StructureEditSession session = StructureEditSession.ofIn(world, player.getUuid());
        if(session == null || !session.holds(box))
            SessionStore.of(world.getServer()).beginSingle(world.getServer(), player.getUuid());
        StructureEditing.log("new section %s, %s, structure block at %s".formatted(id, box, at.toShortString()));
        StructureEditing.tell(player, StructureEditing.text("build_section.made", id.getPath(), shownSize(box)));
        Section made = new Section(at, id, box);
        List<Section> all = Stream.concat(sections.stream(), Stream.of(made)).toList();
        Section over = null;
        for(Section section : all) {
            if(!section.box().intersects(box))
                continue;
            // Fully covered by smaller ones it saves nothing extra
            if(Boxes.covers(all.stream().filter(other -> other.volume() < section.volume()).map(Section::box).toList(), section.box())) {
                remove(world, section);
                player.sendMessage(StructureEditing.text("build_section.cut_up", section.template().getPath()), false);
            } else if(section != made && over == null) {
                over = section;
            }
        }
        // The section this was cut from still saves this part until the rest of it is cut up too
        if(over != null)
            player.sendMessage(StructureEditing.text("build_section.overlaps", over.template().getPath(), over.template()), false);
        return made;
    }

    // The section whose structure block is at the position, taken away if no name is typed, else given it
    public static void edit(ServerWorld world, ServerPlayerEntity player, BlockPos at, String typed) throws CommandSyntaxException {
        Section section = world.getBlockEntity(at) instanceof StructureBlockBlockEntity block ? BuildSections.of(block) : null;
        if(section == null)
            throw StructureEditing.refuse(StructureEditing.text("build_section.gone"));
        if(typed.isBlank()) {
            remove(world, section);
            StructureEditing.tell(player, StructureEditing.text("build_section.removed", section.template()));
            return;
        }
        Identifier id = named(typed);
        requireFree(world, BuildSections.near(world, at), id);
        rename(world, section, id);
        StructureEditing.tell(player, StructureEditing.text("build_section.renamed", section.template(), id.getPath()));
    }
}
