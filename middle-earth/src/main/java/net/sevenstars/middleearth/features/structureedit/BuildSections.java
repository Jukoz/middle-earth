package net.sevenstars.middleearth.features.structureedit;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.StructureBlockBlockEntity;
import net.minecraft.block.enums.StructureBlockMode;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

// Each section is the box a structure block saves; rebuilt from the world, never stored
public class BuildSections {
    public static final int MAXIMUM_NAME_LENGTH = 128;
    // A structure block sits next to its box, which is never longer than this
    private static final int SEARCH_CHUNKS = (StructureEditing.MAXIMUM_SIZE >> 4) + 2;

    public record Section(BlockPos block, Identifier template, BlockBox box) implements EditTarget {
        boolean touches(Section other) {
            return box.expand(1).intersects(other.box);
        }
    }

    public static String normalised(String typed) {
        return typed.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    // Null if it can't name a template. No namespace means the mod's
    public static @Nullable Identifier named(String typed) {
        String name = normalised(typed);
        if(name.isEmpty() || name.endsWith("/") || name.endsWith(":") || name.contains("//") || Arrays.asList(name.split("[/:]")).contains(".."))
            return null;
        return Identifier.tryParse(name.contains(":") ? name : MiddleEarth.MOD_ID + ":" + name);
    }

    public static String shortName(Identifier id) {
        return id.getNamespace().equals(MiddleEarth.MOD_ID) ? id.getPath() : id.toString();
    }

    // Null if the structure block saves nothing
    public static @Nullable Section of(StructureBlockBlockEntity block) {
        Vec3i size = block.getSize();
        if(block.getMode() != StructureBlockMode.SAVE || !block.hasStructureName() || size.getX() < 1 || size.getY() < 1 || size.getZ() < 1)
            return null;
        BlockPos from = block.getPos().add(block.getOffset());
        return new Section(block.getPos().toImmutable(), Identifier.of(block.getTemplateName()), BlockBox.create(from, from.add(size).add(-1, -1, -1)));
    }

    // Block entities of the chunk, none if it isn't loaded
    public static <T extends BlockEntity> List<T> blockEntities(World world, ChunkPos chunk, Class<T> type) {
        WorldChunk loaded = world.getChunkManager().getWorldChunk(chunk.x, chunk.z);
        return loaded == null ? List.of() : loaded.getBlockEntities().values().stream().filter(type::isInstance).map(type::cast).toList();
    }

    public static List<Section> near(World world, BlockPos pos) {
        return ChunkPos.stream(new ChunkPos(pos), SEARCH_CHUNKS)
                .flatMap(chunk -> blockEntities(world, chunk, StructureBlockBlockEntity.class).stream())
                .map(BuildSections::of).filter(Objects::nonNull).sorted(Comparator.comparing(Section::block)).toList();
    }

    // When one section lies inside another (a room in a house), the block goes to the smaller
    public static @Nullable Section at(List<Section> sections, BlockPos pos) {
        return sections.stream().filter(section -> section.box().contains(pos)).min(Comparator.comparingLong(Section::volume)).orElse(null);
    }

    public static @Nullable Section at(World world, BlockPos pos) {
        return at(near(world, pos), pos);
    }

    public static @Nullable Section nearest(List<Section> sections, BlockPos pos) {
        return sections.stream().min(Comparator.comparingDouble(section -> section.box().getCenter().getSquaredDistance(pos))).orElse(null);
    }

    public static @Nullable Section atOrNearest(List<Section> sections, BlockPos pos) {
        Section own = at(sections, pos);
        return own != null ? own : nearest(sections, pos);
    }

    // Every section joined to the one at or nearest the position
    public static List<Section> buildAround(World world, BlockPos pos) {
        List<Section> near = near(world, pos);
        Section own = atOrNearest(near, pos);
        return own == null ? List.of() : buildOf(near, own);
    }

    public static List<Section> buildOf(List<Section> sections, Section of) {
        List<Section> build = new ArrayList<>();
        List<Section> open = new ArrayList<>();
        build.add(of);
        open.add(of);
        while(!open.isEmpty()) {
            Section next = open.removeLast();
            for(Section other : sections) {
                if(!build.contains(other) && next.touches(other)) {
                    build.add(other);
                    open.add(other);
                }
            }
        }
        build.sort(Comparator.comparing(Section::block));
        return build;
    }
}
