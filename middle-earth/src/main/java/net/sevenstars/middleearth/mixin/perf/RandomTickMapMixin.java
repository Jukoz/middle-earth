package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.perf.RandomTickables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

/**
 * Random ticks pick from each section's map of ticking positions (see RandomTickables). The whole section loop runs
 * here and vanilla's loop gets an empty array, so the 60 sections of a 960-block chunk cost one tight pass.
 */
@Mixin(ServerWorld.class)
public abstract class RandomTickMapMixin {
    @Unique
    private static final ChunkSection[] NONE = new ChunkSection[0];

    @WrapOperation(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/WorldChunk;getSectionArray()[Lnet/minecraft/world/chunk/ChunkSection;"))
    private ChunkSection[] middleearth$tickFromMaps(WorldChunk chunk, Operation<ChunkSection[]> original, @Local(argsOnly = true) int randomTickSpeed) {
        ChunkSection[] sections = original.call(chunk);
        if (!RandomTickables.ENABLED) return sections;
        ServerWorld world = (ServerWorld) (Object) this;
        int baseX = chunk.getPos().getStartX(), baseZ = chunk.getPos().getStartZ();
        for (int index = 0; index < sections.length; index++) {
            ChunkSection section = sections[index];
            if (!section.hasRandomTicks()) continue;
            long[] bits = RandomTickables.of(section);
            int count = ((RandomTickables.Holder) section).middleearth$tickableCount();
            int baseY = ChunkSectionPos.getBlockCoord(chunk.sectionIndexToCoord(index));
            for (int o = 0; o < randomTickSpeed; o++) {
                // same spot stream as vanilla; the spot ticks if its bit is set, exactly vanilla's odds in one test
                // (the old count-then-nth-position walk was a fifth of the server thread in forests)
                BlockPos spot = world.getRandomPosInChunk(baseX, baseY, baseZ, 15);
                int at = (spot.getY() - baseY) << 8 | (spot.getZ() - baseZ) << 4 | (spot.getX() - baseX);
                if (count == 0 || (bits[at >> 6] & 1L << (at & 63)) == 0) continue;
                BlockPos pos = new BlockPos(baseX + (at & 15), baseY + (at >> 8), baseZ + ((at >> 4) & 15));
                BlockState state = section.getBlockState(at & 15, at >> 8, (at >> 4) & 15);
                if (state.hasRandomTicks()) state.randomTick(world, pos, world.random);
                FluidState fluid = state.getFluidState();
                if (fluid.hasRandomTicks()) fluid.onRandomTick(world, pos, world.random);
            }
        }
        return NONE;
    }
}
