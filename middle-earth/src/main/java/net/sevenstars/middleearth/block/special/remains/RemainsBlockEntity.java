package net.sevenstars.middleearth.block.special.remains;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Gear on skeleton and skull blocks: a helm per skull, one chest piece on ribcage poses, two props among the bones
 * that together make one fighter's kit, and a pouch (coins and the like) that is never drawn and comes out last.
 * Worldgen leaves only a remains site and a seed; the gear is rolled from the site's loot tables ({@code <site>/head},
 * {@code /chest}, {@code /prop}, {@code /pouch}), once per slot, with a prop rolled again a few times over if it would
 * break the kit, the first time the server sends, touches or breaks the block.
 */
public class RemainsBlockEntity extends BlockEntity {
    public static final int MAX_HELMS = 5;
    public static final int CHEST = MAX_HELMS;
    public static final int FIRST_PROP = CHEST + 1;
    public static final int SLOTS = FIRST_PROP + 2;

    private static final Codec<List<ItemStack>> STACKS = ItemStack.OPTIONAL_CODEC.listOf();

    private final ItemStack[] gear = new ItemStack[SLOTS];
    private final List<ItemStack> pouch = new ArrayList<>();
    // slots in the order they were filled, newest last, so an empty hand takes the last thing put on
    private final IntArrayList order = new IntArrayList();
    private @Nullable Identifier site;
    private long siteSeed;
    // the client is only told whether the pouch holds anything
    private boolean pouchSeen;

    public RemainsBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        java.util.Arrays.fill(gear, ItemStack.EMPTY);
    }

    public ItemStack get(int slot) {
        return gear[slot];
    }

    public void setSite(Identifier site, long seed) {
        this.site = site;
        this.siteSeed = seed;
        markDirty();
    }

    // INTERACTION

    /** Right-click with an item: put it on if it is gear with a free spot. */
    public static ActionResult useWithItem(ItemStack stack, World world, BlockPos pos, PlayerEntity player) {
        if (!(world.getBlockEntity(pos) instanceof RemainsBlockEntity remains)) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        remains.roll();
        int slot = remains.freeSlot(RemainsLayout.kindOf(stack), remains.getCachedState());
        if (slot < 0) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        if (!world.isClient()) {
            remains.gear[slot] = stack.copyWithCount(1);
            remains.order.rem(slot);
            remains.order.add(slot);
            stack.decrementUnlessCreative(1, player);
            world.playSound(null, pos, SoundEvents.ITEM_ARMOR_EQUIP_GENERIC.value(), SoundCategory.BLOCKS, 1F, 1F);
            remains.changed();
        }
        return ActionResult.SUCCESS;
    }

    /** Right-click with an empty main hand: take off the last thing put on. */
    public static ActionResult useEmpty(World world, BlockPos pos, PlayerEntity player) {
        if (!player.getMainHandStack().isEmpty() || !(world.getBlockEntity(pos) instanceof RemainsBlockEntity remains)) return ActionResult.PASS;
        remains.roll();
        if (!remains.hasAnything()) return ActionResult.PASS;
        if (!world.isClient()) {
            ItemStack taken = remains.takeLast();
            player.setStackInHand(Hand.MAIN_HAND, taken);
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.4F, 0.9F);
            remains.changed();
        }
        return ActionResult.SUCCESS;
    }

    /** Before the block changes to {@code next} (a new pose): drops gear that no longer has a place on it. */
    public void shed(World world, BlockState next) {
        roll();
        boolean any = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (gear[slot].isEmpty() || fits(slot, next)) continue;
            ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, gear[slot]);
            gear[slot] = ItemStack.EMPTY;
            order.rem(slot);
            any = true;
        }
        if (any) changed();
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        roll();
        if (world == null) return;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!gear[slot].isEmpty()) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, gear[slot]);
            gear[slot] = ItemStack.EMPTY;
        }
        for (ItemStack stack : pouch) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, stack);
        pouch.clear();
        order.clear();
    }

    private boolean hasAnything() {
        if (!pouch.isEmpty() || pouchSeen) return true;
        for (ItemStack stack : gear) if (!stack.isEmpty()) return true;
        return false;
    }

    private ItemStack takeLast() {
        while (!order.isEmpty()) {
            int slot = order.removeInt(order.size() - 1);
            ItemStack stack = gear[slot];
            gear[slot] = ItemStack.EMPTY;
            if (!stack.isEmpty()) return stack;
        }
        return pouch.isEmpty() ? ItemStack.EMPTY : pouch.removeLast();
    }

    private int freeSlot(RemainsLayout.Kind kind, BlockState state) {
        switch (kind) {
            case HELM -> {
                for (int i = 0; i < RemainsLayout.skulls(state); i++) if (gear[i].isEmpty()) return i;
            }
            case CHEST -> {
                if (RemainsLayout.ribcage(state) && gear[CHEST].isEmpty()) return CHEST;
            }
            case PROP -> {
                for (int i = 0; i < RemainsLayout.props(state); i++) if (gear[FIRST_PROP + i].isEmpty()) return FIRST_PROP + i;
            }
            default -> {}
        }
        return -1;
    }

    private static boolean fits(int slot, BlockState state) {
        if (slot < CHEST) return slot < RemainsLayout.skulls(state);
        if (slot == CHEST) return RemainsLayout.ribcage(state);
        return slot - FIRST_PROP < RemainsLayout.props(state);
    }

    private void changed() {
        markDirty();
        if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_ALL);
    }

    // WORLDGEN LOOT

    private void roll() {
        if (site == null || !(world instanceof ServerWorld server)) return;
        Identifier from = site;
        site = null;
        BlockState state = getCachedState();
        Random random = Random.create(siteSeed);
        LootWorldContext context = new LootWorldContext.Builder(server).build(LootContextTypes.EMPTY);
        for (int i = 0; i < RemainsLayout.skulls(state); i++) fill(i, first(table(server, from, "head"), context, random, RemainsLayout.Kind.HELM));
        if (RemainsLayout.ribcage(state)) fill(CHEST, first(table(server, from, "chest"), context, random, RemainsLayout.Kind.CHEST));
        rollProps(state, table(server, from, "prop"), context, random);
        pouch.addAll(table(server, from, "pouch").generateLoot(context, random.nextLong()));
        markDirty();
    }

    // a fighter's kit: one weapon and one shield at most, no shield beside a bow, and no item twice
    private static final int PROP_TRIES = 6;

    private void rollProps(BlockState state, LootTable table, LootWorldContext context, Random random) {
        List<ItemStack> kit = new ArrayList<>();
        for (int i = 0; i < RemainsLayout.props(state); i++) {
            for (int attempt = 0; attempt < PROP_TRIES; attempt++) {
                ItemStack stack = first(table, context, random, RemainsLayout.Kind.PROP);
                if (stack.isEmpty()) break;
                if (RemainsLayout.goesWith(kit, stack)) {
                    kit.add(stack);
                    fill(FIRST_PROP + i, stack);
                    break;
                }
            }
        }
    }

    private void fill(int slot, ItemStack stack) {
        if (stack.isEmpty() || !gear[slot].isEmpty()) return;
        gear[slot] = stack;
        order.add(slot);
    }

    private static LootTable table(ServerWorld server, Identifier site, String part) {
        return server.getServer().getReloadableRegistries().getLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, site.withSuffixedPath("/" + part)));
    }

    // the first rolled item that belongs in the slot, one item of it
    private static ItemStack first(LootTable table, LootWorldContext context, Random random, RemainsLayout.Kind kind) {
        for (ItemStack stack : table.generateLoot(context, random.nextLong())) {
            if (RemainsLayout.kindOf(stack) == kind) return stack.copyWithCount(1);
        }
        return ItemStack.EMPTY;
    }

    // SAVE AND SYNC

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.put("Gear", STACKS, List.of(gear));
        if (!pouch.isEmpty()) view.put("Pouch", STACKS, pouch);
        view.putIntArray("Order", order.toIntArray());
        if (site != null) {
            view.put("RemainsSite", Identifier.CODEC, site);
            view.putLong("RemainsSeed", siteSeed);
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        java.util.Arrays.fill(gear, ItemStack.EMPTY);
        List<ItemStack> read = view.read("Gear", STACKS).orElse(List.of());
        for (int i = 0; i < Math.min(SLOTS, read.size()); i++) gear[i] = read.get(i);
        pouch.clear();
        pouch.addAll(view.read("Pouch", STACKS).orElse(List.of()));
        pouchSeen = view.getBoolean("HasPouch", false);
        order.clear();
        for (int slot : view.getOptionalIntArray("Order").orElse(new int[0])) {
            if (slot >= 0 && slot < SLOTS && !gear[slot].isEmpty() && !order.contains(slot)) order.add(slot);
        }
        // anything filled but missing from the order counts as put on first
        for (int slot = SLOTS - 1; slot >= 0; slot--) if (!gear[slot].isEmpty() && !order.contains(slot)) order.add(0, slot);
        site = view.read("RemainsSite", Identifier.CODEC).orElse(null);
        siteSeed = view.getLong("RemainsSeed", 0L);
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        roll();
        NbtCompound nbt = new NbtCompound();
        // the client only draws gear, so the pouch stays on the server
        nbt.put("Gear", STACKS.encodeStart(registries.getOps(net.minecraft.nbt.NbtOps.INSTANCE), List.of(gear)).getOrThrow());
        nbt.putBoolean("HasPouch", !pouch.isEmpty());
        return nbt;
    }
}
