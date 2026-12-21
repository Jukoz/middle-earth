package net.sevenstars.middleearth.mixin.perf;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.PlayerChunkWatchingManager;
import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Choosing the chunks mobs may spawn in tested every ticking chunk against every player (within 128 blocks of its
 * centre). The players are now dropped into 128-block cells once per tick, and a chunk tests only the players in the
 * cells around it, with the same distance test. -Dmiddleearth.spawnGrid=false keeps vanilla's loop.
 */
@Mixin(ServerChunkLoadingManager.class)
public abstract class SpawnChunkPlayerGridMixin {
    @Unique private static final boolean ON = net.sevenstars.middleearth.perf.PerfSettings.flag("spawnGrid", true);
    @Unique private static final double CELL = 128.0;

    @Shadow @Final private PlayerChunkWatchingManager playerChunkWatchingManager;

    @Unique private final Long2ObjectOpenHashMap<List<ServerPlayerEntity>> middleearth$cells = new Long2ObjectOpenHashMap<>();

    @Inject(method = "collectSpawningChunks", at = @At("HEAD"))
    private void middleearth$bucketPlayers(List<WorldChunk> chunks, CallbackInfo ci) {
        middleearth$cells.clear();
        if (!ON) return;
        for (ServerPlayerEntity player : playerChunkWatchingManager.getPlayersWatchingChunk()) {
            if (player.isSpectator()) continue;
            long key = ChunkPos.toLong((int) Math.floor(player.getX() / CELL), (int) Math.floor(player.getZ() / CELL));
            middleearth$cells.computeIfAbsent(key, k -> new ArrayList<>(4)).add(player);
        }
    }

    @WrapOperation(method = "collectSpawningChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/world/ServerChunkLoadingManager;isAnyPlayerTicking(Lnet/minecraft/util/math/ChunkPos;)Z"))
    private boolean middleearth$anyPlayerNear(ServerChunkLoadingManager self, ChunkPos pos, Operation<Boolean> original) {
        if (!ON) return original.call(self, pos);
        double cx = ChunkSectionPos.getOffsetPos(pos.x, 8), cz = ChunkSectionPos.getOffsetPos(pos.z, 8);
        int cellX = (int) Math.floor(cx / CELL), cellZ = (int) Math.floor(cz / CELL);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                List<ServerPlayerEntity> players = middleearth$cells.get(ChunkPos.toLong(cellX + dx, cellZ + dz));
                if (players == null) continue;
                for (ServerPlayerEntity player : players) {
                    double ox = cx - player.getX(), oz = cz - player.getZ();
                    if (ox * ox + oz * oz < 16384.0) return true;
                }
            }
        }
        return false;
    }
}
