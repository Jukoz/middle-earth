package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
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

import java.util.ArrayList;
import java.util.List;

public class BuildSectionEditing {
    // A template or another section already has the name
    public static boolean isTaken(ServerWorld world, List<Section> sections, Identifier id) {
        return world.getStructureTemplateManager().getTemplate(id).isPresent() || sections.stream().anyMatch(section -> section.template().equals(id));
    }

    // Not too large, and inside the world
    public static boolean fits(ServerWorld world, BlockBox box) {
        int limit = StructureEditing.MAXIMUM_SIZE;
        return box.getBlockCountX() <= limit && box.getBlockCountY() <= limit && box.getBlockCountZ() <= limit
                && world.isInBuildLimit(cornerOf(box)) && world.isInBuildLimit(new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()));
    }

    private static BlockPos cornerOf(BlockBox box) {
        return new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ());
    }

    private static Vec3i sizeOf(BlockBox box) {
        return new Vec3i(box.getBlockCountX(), box.getBlockCountY(), box.getBlockCountZ());
    }

    private static String shownSize(BlockBox box) {
        return "%dx%dx%d".formatted(box.getBlockCountX(), box.getBlockCountY(), box.getBlockCountZ());
    }

    // Empty block by the box nearest the first corner, in no section. Buried boxes use the block below the first corner if it is free, else none
    private static @Nullable BlockPos blockFor(ServerWorld world, BlockBox box, List<Section> sections) {
        BlockPos corner = new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ());
        BlockPos nearest = null;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        // Same order as walking the whole cube, so ties go to the same block
        for(int z = box.getMinZ() - 1; z <= box.getMaxZ() + 1; z++) {
            int zOut = z < box.getMinZ() || z > box.getMaxZ() ? 1 : 0;
            for(int y = box.getMinY() - 1; y <= box.getMaxY() + 1; y++) {
                int rowOut = zOut + (y < box.getMinY() || y > box.getMaxY() ? 1 : 0);
                if(rowOut > 1)
                    continue;
                // Inside the box's rows only the two blocks beside it count
                int step = rowOut == 1 ? 1 : box.getBlockCountX() + 1;
                int from = rowOut == 1 ? box.getMinX() : box.getMinX() - 1;
                for(int x = from; x <= box.getMaxX() + (rowOut == 1 ? 0 : 1); x += step) {
                    pos.set(x, y, z);
                    if(nearest != null && nearest.getSquaredDistance(corner) <= pos.getSquaredDistance(corner))
                        continue;
                    if(!world.isInBuildLimit(pos) || !world.getBlockState(pos).isAir() || inAny(sections, pos))
                        continue;
                    nearest = pos.toImmutable();
                }
            }
        }
        if(nearest != null)
            return nearest;
        // Boxed in: the block below the corner, if nothing is lost by a structure block there
        BlockPos below = corner.down();
        return world.isInBuildLimit(below) && world.getBlockState(below).isReplaceable() && world.getBlockEntity(below) == null && !inAny(sections, below) ? below : null;
    }

    private static boolean inAny(List<Section> sections, BlockPos pos) {
        for(Section section : sections) {
            if(section.box().contains(pos))
                return true;
        }
        return false;
    }

    private static void place(ServerWorld world, ServerPlayerEntity player, Identifier id, BlockBox box, BlockPos at) {
        world.setBlockState(at, Blocks.STRUCTURE_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
        StructureBlockBlockEntity block = blockOf(world, at);
        block.setMode(StructureBlockMode.SAVE);
        block.setTemplateName(id);
        block.setIgnoreEntities(true);
        block.setAuthor(player);
        setBox(world, block, box);
    }

    private static StructureBlockBlockEntity blockOf(ServerWorld world, BlockPos at) {
        return (StructureBlockBlockEntity) world.getBlockEntity(at);
    }

    private static void setBox(ServerWorld world, StructureBlockBlockEntity block, BlockBox box) {
        block.setOffset(cornerOf(box).subtract(block.getPos()));
        block.setSize(sizeOf(box));
        changed(world, block);
    }

    private static void changed(ServerWorld world, StructureBlockBlockEntity block) {
        block.markDirty();
        world.updateListeners(block.getPos(), block.getCachedState(), block.getCachedState(), Block.NOTIFY_ALL);
    }

    // The structure block moves if the box would hold it, which leaves its cell out of the save, or if it is too far for its offset
    public static void resize(ServerWorld world, ServerPlayerEntity player, Section section, BlockBox box) throws CommandSyntaxException {
        BlockPos at = section.block();
        if(!box.contains(at) && cornerOf(box).getChebyshevDistance(at) <= StructureEditing.MAXIMUM_SIZE) {
            setBox(world, blockOf(world, at), box);
        } else {
            List<Section> others = BuildSections.near(world, at).stream().filter(other -> !other.equals(section)).toList();
            at = blockFor(world, box, others);
            if(at == null)
                throw StructureEditing.refuse(StructureEditing.text("build_section.no_room"));
            place(world, player, section.template(), box, at);
            world.setBlockState(section.block(), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
        StructureEditing.log("%s given the bounds %s where it had %s, by its structure block at %s".formatted(section.template(), box, section.box(), at.toShortString()));
    }

    public static void rename(ServerWorld world, Section section, Identifier name) {
        StructureBlockBlockEntity block = blockOf(world, section.block());
        block.setTemplateName(name);
        changed(world, block);
        StructureEditing.log("%s is now named %s".formatted(section.template(), name));
    }

    public static void remove(ServerWorld world, Section section) {
        world.setBlockState(section.block(), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        StructureEditing.log("%s is no section any more, its structure block at %s taken away".formatted(section.template(), section.block().toShortString()));
    }

    // Skips other sections' blocks inside the box, like a build's open blocks
    public static boolean save(ServerWorld world, Section section) {
        String author = world.getBlockEntity(section.block()) instanceof StructureBlockBlockEntity block
                ? block.createNbt(world.getRegistryManager()).getString(StructureBlockBlockEntity.AUTHOR_KEY, "") : "";
        if(!StructureBlockBlockEntity.saveStructure(world, section.template(), cornerOf(section.box()), sizeOf(section.box()), true, author, true, List.of(Blocks.STRUCTURE_BLOCK))) {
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
        requireFits(world, box);
        EditTarget target = EditTargets.at(world, player, anchor);
        switch(target) {
            case StructureEditSession.Piece piece -> StructureEditSession.ofIn(world, player.getUuid()).resize(world, piece, box);
            case Section section -> resize(world, player, section, box);
            case null, default -> throw StructureEditing.refuse(StructureEditing.text("structure_bounds.no_build"));
        }
        StructureEditing.tell(player, StructureEditing.text("structure_bounds.set", target.template().getPath(), shownSize(box)));
    }

    private static void requireFits(ServerWorld world, BlockBox box) throws CommandSyntaxException {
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
        if(isTaken(world, sections, id))
            throw StructureEditing.refuse(StructureEditing.text("build_section.taken", id.getPath()));
    }

    // Its structure block goes below the first corner, out of the way, unless that would replace a chest or another section's block
    public static Section createInFront(ServerPlayerEntity player, Identifier id, Vec3i size) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        BlockPos corner = StructureEditSession.originInFront(player, size);
        BlockPos below = corner.down();
        boolean free = world.isInBuildLimit(below) && world.getBlockEntity(below) == null;
        return create(player, id, BlockBox.create(corner, corner.add(size).add(-1, -1, -1)), free ? below : null);
    }

    // A new section for the box, which cuts up or overlaps the sections it lies in. Without a place for the structure block it gets a free one
    public static Section create(ServerPlayerEntity player, Identifier id, BlockBox box, @Nullable BlockPos structureBlockAt) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        List<Section> sections = BuildSections.near(world, box.getCenter());
        requireFits(world, box);
        requireFree(world, sections, id);
        BlockPos at = structureBlockAt == null ? blockFor(world, box, sections) : structureBlockAt;
        if(at == null || !world.isInBuildLimit(at))
            throw StructureEditing.refuse(StructureEditing.text("build_section.no_room"));
        place(world, player, id, box, at);
        SessionStore.of(world.getServer()).beginSingle(world.getServer(), player.getUuid());
        StructureEditing.log("new section %s, %s, structure block at %s".formatted(id, box, at.toShortString()));
        StructureEditing.tell(player, StructureEditing.text("build_section.made", id.getPath(), shownSize(box)));
        List<Section> cutUp = cutUp(BuildSections.near(world, box.getCenter()));
        for(Section whole : cutUp) {
            remove(world, whole);
            player.sendMessage(StructureEditing.text("build_section.cut_up", whole.template().getPath()), false);
        }
        // The section this was cut from still saves this part until the rest of it is cut up too
        sections.stream().filter(section -> section.box().intersects(box) && !cutUp.contains(section)).findFirst().ifPresent(over ->
                player.sendMessage(StructureEditing.text("build_section.overlaps", over.template().getPath(), over.template()), false));
        return new Section(at, id, box);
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

    // A section fully covered by smaller ones saves nothing extra
    public static List<Section> cutUp(List<Section> sections) {
        List<Section> covered = new ArrayList<>();
        for(Section section : sections) {
            List<BlockBox> others = sections.stream().filter(other -> other.volume() < section.volume() && other.box().intersects(section.box())).map(Section::box).toList();
            if(!others.isEmpty() && BoxParts.covers(others, section.box()))
                covered.add(section);
        }
        return covered;
    }
}
