package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.block.Block;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.structure.StructureTemplate.StructureBlockInfo;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Marks on blocks, kept by their chunk. In a template a mark is in the block's own nbt, which vanilla keeps for any block and reads only for block entities
public class Marks {
    public static final String KEY = MiddleEarth.id("mark").toString();

    // Good only while the block it was put on is there
    public record Marked(BlockPos pos, Mark mark, Block block) {
        static final Codec<Marked> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Marked::pos),
                Mark.CODEC.fieldOf("mark").forGetter(Marked::mark),
                Registries.BLOCK.getCodec().fieldOf("block").forGetter(Marked::block)
        ).apply(instance, Marked::new));
    }

    private static final AttachmentType<Map<BlockPos, Marked>> MARKS = AttachmentRegistry.createPersistent(MiddleEarth.id("marks"), Marked.CODEC.listOf().xmap(rows -> {
        Map<BlockPos, Marked> marks = new HashMap<>();
        rows.forEach(row -> marks.put(row.pos(), row));
        return marks;
    }, marks -> List.copyOf(marks.values())));

    public static Optional<Mark> at(World world, BlockPos pos) {
        if(!world.isPosLoaded(pos))
            return Optional.empty();
        Map<BlockPos, Marked> marks = world.getWorldChunk(pos).getAttached(MARKS);
        return marks == null ? Optional.empty() : Optional.ofNullable(marks.get(pos)).filter(marked -> world.getBlockState(pos).isOf(marked.block())).map(Marked::mark);
    }

    // Null takes the mark away
    public static void set(World world, BlockPos pos, @Nullable Mark mark) {
        put(world.getWorldChunk(pos), pos, mark, world.getBlockState(pos).getBlock());
    }

    private static void put(Chunk chunk, BlockPos pos, @Nullable Mark mark, Block block) {
        Map<BlockPos, Marked> marks = new HashMap<>(chunk.getAttachedOrElse(MARKS, Map.of()));
        if(mark == null)
            marks.remove(pos);
        else
            marks.put(pos.toImmutable(), new Marked(pos.toImmutable(), mark, block));
        if(marks.isEmpty())
            chunk.removeAttached(MARKS);
        else
            chunk.setAttached(MARKS, marks);
    }

    // In the loaded chunks within the radius
    public static List<Marked> near(World world, BlockPos center, int radius) {
        List<Marked> found = new ArrayList<>();
        for(int cx = (center.getX() - radius) >> 4; cx <= (center.getX() + radius) >> 4; cx++)
            for(int cz = (center.getZ() - radius) >> 4; cz <= (center.getZ() + radius) >> 4; cz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
                Map<BlockPos, Marked> marks = chunk == null ? null : chunk.getAttached(MARKS);
                if(marks != null)
                    marks.values().stream().filter(marked -> marked.pos().isWithinDistance(center, radius) && chunk.getBlockState(marked.pos()).isOf(marked.block())).forEach(found::add);
            }
        return found;
    }

    // Where one stands at a mark: on a floor, or in the cell of a plant
    public static BlockPos standing(World world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty() ? pos : pos.up();
    }

    // From a template to the chunks it is placed in. A generating structure is placed one chunk at a time, in the box
    public static void place(ServerWorldAccess world, List<StructureBlockInfo> blocks, @Nullable BlockBox box) {
        for(StructureBlockInfo info : blocks)
            if(info.nbt() != null && info.nbt().contains(KEY) && (box == null || box.contains(info.pos())))
                info.nbt().get(KEY, Mark.CODEC).ifPresent(mark -> put(world.getChunk(info.pos()), info.pos(), mark, info.state().getBlock()));
    }

    // And back, for a block saved into a template
    public static StructureBlockInfo save(World world, BlockPos pos, StructureBlockInfo info) {
        Optional<Mark> mark = at(world, pos);
        if(mark.isEmpty())
            return info;
        NbtCompound nbt = info.nbt() == null ? new NbtCompound() : info.nbt().copy();
        nbt.put(KEY, Mark.CODEC, mark.get());
        return new StructureBlockInfo(info.pos(), info.state(), nbt);
    }
}
