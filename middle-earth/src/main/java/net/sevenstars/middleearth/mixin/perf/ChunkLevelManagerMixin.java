package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.server.world.ChunkLevelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Vanilla lets 4 player-requested chunks be in flight at once for the whole server; a slot frees only when its chunk
 * and neighbours are fully ready. With many players exploring, that cap, not the generator, sets how fast the world
 * appears. Order is unchanged (nearest first); only more chunks run side by side. -Dmiddleearth.chunkLoadSlots=N.
 */
@Mixin(ChunkLevelManager.class)
public abstract class ChunkLevelManagerMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 4))
    private int middleearth$loadSlots(int vanilla) {
        // capped at 16 by default: on many-core servers more slots only hold more half-built chunks in memory
        int slots = Math.min(16, 2 * Runtime.getRuntime().availableProcessors());
        return Math.max(vanilla, net.sevenstars.middleearth.perf.PerfSettings.number("chunkLoadSlots", slots));
    }
}
