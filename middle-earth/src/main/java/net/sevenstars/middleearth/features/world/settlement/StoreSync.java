package net.sevenstars.middleearth.features.world.settlement;

import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.npcs.routine.RoutineStores;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Keeps a settlement's stores copy and its real store chests in step. While the chests are loaded they are the
 * truth: changes the daily tick made to the copy are carried into them, up to ITEMS_PER_STEP items a step, and once
 * none are left the copy is recounted from them. Removals the chests can no longer cover are dropped.
 */
public final class StoreSync {
    public static final int ITEMS_PER_STEP = 256;
    private static final int MIN_GAP_TICKS = 100;
    private static final Map<UUID, Integer> LAST_SYNC = new HashMap<>();

    private StoreSync() {}

    public static void clear() {
        LAST_SYNC.clear();
    }

    /** Syncs unless this settlement synced in the last 5 seconds. */
    public static void maybeSync(ServerWorld world, SettlementRecord record) {
        int now = world.getServer().getTicks();
        Integer last = LAST_SYNC.get(record.id());
        if (last != null && now - last < MIN_GAP_TICKS)
            return;
        LAST_SYNC.put(record.id(), now);
        if (sync(world, record))
            Settlements.markChanged(world, record);
    }

    /** Returns false, doing nothing, unless every store chest's chunk is loaded. */
    public static boolean sync(ServerWorld world, SettlementRecord record) {
        SettlementEconomy economy = record.economy();
        if (economy == null || record.storeChests().isEmpty())
            return false;
        for (BlockPos pos : record.storeChests())
            if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4))
                return false;
        List<Inventory> chests = chests(world, record.storeChests());
        int budget = ITEMS_PER_STEP;
        for (Identifier id : new ArrayList<>(economy.pending.keySet())) {
            if (budget <= 0)
                break;
            int delta = economy.pending.get(id);
            Item item = Registries.ITEM.containsId(id) ? Registries.ITEM.get(id) : null;
            int done = 0;
            if (item != null) {
                int wanted = Math.min(Math.abs(delta), budget);
                done = delta < 0 ? remove(chests, item, wanted) : insert(chests, item, wanted);
                budget -= done;
                if (done == wanted && wanted < Math.abs(delta)) {
                    economy.pending.put(id, delta < 0 ? delta + done : delta - done);
                    continue;
                }
            }
            economy.pending.remove(id);
        }
        if (economy.pending.isEmpty()) {
            economy.stores.clear();
            for (Inventory chest : chests)
                for (int slot = 0; slot < chest.size(); slot++) {
                    ItemStack stack = chest.getStack(slot);
                    if (!stack.isEmpty())
                        economy.stores.merge(Registries.ITEM.getId(stack.getItem()), stack.getCount(), Integer::sum);
                }
        }
        return true;
    }

    // Both halves of a double chest give the same inventory, so only the first half seen is kept
    private static List<Inventory> chests(ServerWorld world, List<BlockPos> places) {
        List<Inventory> chests = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos pos : places) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof ChestBlock && state.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE
                    && seen.contains(pos.offset(ChestBlock.getFacing(state))))
                continue;
            seen.add(pos);
            RoutineStores.rollLoot(world, pos);
            Inventory inventory = RoutineStores.inventoryAt(world, pos);
            if (inventory != null)
                chests.add(inventory);
        }
        return chests;
    }

    private static int remove(List<Inventory> chests, Item item, int count) {
        int removed = 0;
        for (Inventory chest : chests)
            for (int slot = 0; slot < chest.size() && removed < count; slot++) {
                ItemStack stack = chest.getStack(slot);
                if (stack.isOf(item)) {
                    int take = Math.min(stack.getCount(), count - removed);
                    stack.decrement(take);
                    removed += take;
                    chest.markDirty();
                }
            }
        return removed;
    }

    private static int insert(List<Inventory> chests, Item item, int count) {
        int added = 0;
        int max = new ItemStack(item).getMaxCount();
        for (Inventory chest : chests)
            for (int slot = 0; slot < chest.size() && added < count; slot++) {
                ItemStack stack = chest.getStack(slot);
                if (stack.isEmpty()) {
                    int put = Math.min(max, count - added);
                    chest.setStack(slot, new ItemStack(item, put));
                    added += put;
                    chest.markDirty();
                } else if (stack.isOf(item) && stack.getCount() < max) {
                    int put = Math.min(max - stack.getCount(), count - added);
                    stack.increment(put);
                    added += put;
                    chest.markDirty();
                }
            }
        return added;
    }
}
