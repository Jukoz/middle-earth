package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.BlockState;
import net.minecraft.client.render.chunk.ChunkRendererRegion;
import net.minecraft.client.render.chunk.RenderedChunk;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.sevenstars.middleearth.client.render.SectionSnapshot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// Meshing reads each block and light level of the section (and its one-block rim) many times over for culling and
// smooth lighting, so the first read of each spot is kept in flat arrays and the rest come from there.
// The arrays belong to the builder thread, not the region: a region waits in the rebuild queue long before it is
// built, and per-region arrays kept every queued region ~58 KB heavier. A thread builds one region at a time, so its
// arrays are wiped whenever it starts reading a different region (SectionSnapshot).
@Mixin(ChunkRendererRegion.class)
public abstract class SectionSnapshotMixin {
    @Shadow @Final private int baseX;
    @Shadow @Final private int baseY;
    @Shadow @Final private int baseZ;

    // the centre section's blocks plus one on every side; -1 outside it
    @Unique
    private int middleearth$index(BlockPos pos) {
        int x = pos.getX() - ((baseX + 1) << 4) + 1;
        int y = pos.getY() - ((baseY + 1) << 4) + 1;
        int z = pos.getZ() - ((baseZ + 1) << 4) + 1;
        if ((x | y | z) < 0 || x >= SectionSnapshot.SIDE || y >= SectionSnapshot.SIDE || z >= SectionSnapshot.SIDE) return -1;
        return (y * SectionSnapshot.SIDE + z) * SectionSnapshot.SIDE + x;
    }

    @Redirect(method = {"getBlockState", "getFluidState"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/chunk/RenderedChunk;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/BlockState;"))
    private BlockState middleearth$snapshotState(RenderedChunk chunk, BlockPos pos) {
        int i = middleearth$index(pos);
        if (i < 0) return chunk.getBlockState(pos);
        BlockState[] states = SectionSnapshot.of(this).states;
        BlockState state = states[i];
        if (state == null) states[i] = state = chunk.getBlockState(pos);
        return state;
    }

    // overrides BlockRenderView's default; stored as level + 1 so 0 means not read yet
    public int getLightLevel(LightType type, BlockPos pos) {
        int i = middleearth$index(pos);
        if (i < 0) return ((ChunkRendererRegion) (Object) this).getLightingProvider().get(type).getLightLevel(pos);
        SectionSnapshot snapshot = SectionSnapshot.of(this);
        byte[] levels = type == LightType.SKY ? snapshot.sky : snapshot.block;
        int level = levels[i];
        if (level == 0) {
            level = ((ChunkRendererRegion) (Object) this).getLightingProvider().get(type).getLightLevel(pos) + 1;
            levels[i] = (byte) level;
        }
        return level - 1;
    }
}
