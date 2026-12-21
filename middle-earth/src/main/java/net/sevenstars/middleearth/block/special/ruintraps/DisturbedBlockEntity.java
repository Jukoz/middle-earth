package net.sevenstars.middleearth.block.special.ruintraps;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BrushableBlockEntity;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

// Remembers which finds table the spot was brushed from and when. After REFILL ticks, at a moment no player is near, the
// spot turns back into buried gravel or sand. A refill rolls the table's "_silt" sibling when there is one (lesser finds),
// so only the first brushing of a spot can give the rare pieces. A spot with no known table never refills
public class DisturbedBlockEntity extends BlockEntity {
    public static final long REFILL = 3L * 24000L;
    private static final int LOOK_EVERY = 100;
    private static final double AWAY = 16.0;
    private static final String SILT = "_silt";

    private @Nullable Identifier source;
    private long brushedAt;

    public DisturbedBlockEntity(BlockPos pos, BlockState state) {
        super(RuinTrapBlocks.DISTURBED_ENTITY, pos, state);
    }

    public void brushedFrom(Identifier table, long time) {
        source = table;
        brushedAt = time;
        markDirty();
    }

    public static void tick(World world, BlockPos pos, BlockState state, DisturbedBlockEntity entity) {
        if (entity.source == null || !(world instanceof ServerWorld server)) return;
        if (world.getTime() % LOOK_EVERY != Math.floorMod(pos.asLong(), LOOK_EVERY)) return;
        if (world.getTimeOfDay() - entity.brushedAt < REFILL) return;   // day time, so sleeping counts
        if (world.isPlayerInRange(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, AWAY)) return;
        RegistryKey<LootTable> refill = refillTable(server, entity.source);
        world.setBlockState(pos, ((DisturbedBlock) state.getBlock()).buried().getDefaultState(), Block.NOTIFY_ALL);
        if (world.getBlockEntity(pos) instanceof BrushableBlockEntity buried) buried.setLootTable(refill, world.getRandom().nextLong());
    }

    private static RegistryKey<LootTable> refillTable(ServerWorld world, Identifier source) {
        if (!source.getPath().endsWith(SILT)) {
            RegistryKey<LootTable> silt = RegistryKey.of(RegistryKeys.LOOT_TABLE, source.withSuffixedPath(SILT));
            if (world.getServer().getReloadableRegistries().getLootTable(silt) != LootTable.EMPTY) return silt;
        }
        return RegistryKey.of(RegistryKeys.LOOT_TABLE, source);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        source = view.read("Source", Identifier.CODEC).orElse(null);
        brushedAt = view.getLong("BrushedAt", 0L);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (source != null) view.put("Source", Identifier.CODEC, source);
        view.putLong("BrushedAt", brushedAt);
    }
}
