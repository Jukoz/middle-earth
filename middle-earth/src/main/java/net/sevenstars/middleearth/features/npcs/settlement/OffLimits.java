package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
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
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The doors, gates and hatches no npc opens, tagged at their anchor and kept by their chunk.
// In a template the tag is in the block's own nbt, which vanilla keeps for any block and reads only for block entities
public class OffLimits {
    public static final String KEY = MiddleEarth.id("off_limits").toString();

    // With the block that was tagged: another one put in its place is not off limits
    private static final AttachmentType<Map<BlockPos, Block>> TAGGED = AttachmentRegistry.createPersistent(MiddleEarth.id("off_limits"),
            Codec.mapPair(BlockPos.CODEC.fieldOf("pos"), Registries.BLOCK.getCodec().fieldOf("block")).codec().listOf().xmap(
                    rows -> rows.stream().collect(Pair.toMap()),
                    tagged -> tagged.entrySet().stream().map(entry -> Pair.of(entry.getKey(), entry.getValue())).toList()));

    public static boolean isTagged(World world, BlockPos pos) {
        if(!world.isPosLoaded(pos))
            return false;
        Block block = world.getWorldChunk(pos).getAttachedOrElse(TAGGED, Map.of()).get(pos);
        return block != null && world.getBlockState(pos).isOf(block);
    }

    public static void tag(Chunk chunk, BlockPos pos, Block block) {
        Map<BlockPos, Block> tagged = new HashMap<>(chunk.getAttachedOrElse(TAGGED, Map.of()));
        tagged.put(pos.toImmutable(), block);
        chunk.setAttached(TAGGED, tagged);
    }

    // From a template to the chunks it is placed in. A generating structure is placed one chunk at a time, in the box
    public static void place(ServerWorldAccess world, List<StructureBlockInfo> blocks, @Nullable BlockBox box) {
        for(StructureBlockInfo info : blocks)
            if(info.nbt() != null && info.nbt().contains(KEY) && (box == null || box.contains(info.pos())))
                tag(world.getChunk(info.pos()), info.pos(), info.state().getBlock());
    }

    // And back, for a block saved into a template
    public static StructureBlockInfo save(World world, BlockPos pos, StructureBlockInfo info) {
        if(!isTagged(world, pos))
            return info;
        NbtCompound nbt = info.nbt() == null ? new NbtCompound() : info.nbt().copy();
        nbt.putBoolean(KEY, true);
        return new StructureBlockInfo(info.pos(), info.state(), nbt);
    }
}
