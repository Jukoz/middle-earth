package net.sevenstars.middleearth.features.storage.block.wood_pile;

import net.sevenstars.middleearth.features.storage.StorageBlockEntities;

import net.minecraft.block.Block;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.storage.gui.wood_pile.WoodPileScreenHandler;
import net.sevenstars.middleearth.utils.ImplementedInventory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import static net.sevenstars.middleearth.features.storage.block.wood_pile.WoodPileBlock.STAGE;

public class WoodPileBlockEntity extends LootableContainerBlockEntity implements NamedScreenHandlerFactory, ImplementedInventory {

    private static final String ID = "wood_pile";
    private DefaultedList<ItemStack> inventory = DefaultedList.ofSize(9, ItemStack.EMPTY);

    public WoodPileBlockEntity(BlockPos pos, BlockState state) {
        super(StorageBlockEntities.WOOD_PILE, pos, state);
    }

    @Override
    protected Text getContainerName() {
        return Text.translatable("screen." + MiddleEarth.MOD_ID + "." + ID);
    }

    @Override
    protected DefaultedList<ItemStack> getHeldStacks() {
        return this.inventory;
    }

    @Override
    protected void setHeldStacks(DefaultedList<ItemStack> inventory) {
        this.inventory = inventory;
    }

    @Nullable
    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new WoodPileScreenHandler(syncId, playerInventory, this);
    }

    @Override
    protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
        return null;
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.inventory = DefaultedList.ofSize(this.size(), ItemStack.EMPTY);
        if (!this.readLootTable(view)) {
            Inventories.readData(view, this.inventory);
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (!this.writeLootTable(view)) {
            Inventories.writeData(view, this.inventory);
        }
    }

    public void setInventory(DefaultedList<ItemStack> inventory) {
        for (int i = 0; i < inventory.size(); i++) {
            this.inventory.set(i, inventory.get(i));
        }
    }
    @Override
    public DefaultedList<ItemStack> getItems() {
        return inventory;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        inventory.set(slot, stack);
        if (stack.getCount() > getMaxCountPerStack()) {
            stack.setCount(getMaxCountPerStack());
        }
        markDirty();
        updateStage();
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return isWood(stack);
    }

    public static boolean isWood(ItemStack stack) {
        return stack.isIn(ItemTags.LOGS) || stack.isIn(ItemTags.PLANKS) || stack.isOf(Items.STICK);
    }

    // Keeps a blocked hopper from taking and returning the same item every tick, which would flicker the stage
    @Override
    public boolean canTransferTo(Inventory hopperInventory, int slot, ItemStack stack) {
        return hopperInventory.containsAny(other -> other.isEmpty()
                || ItemStack.areItemsAndComponentsEqual(stack, other) && other.getCount() < hopperInventory.getMaxCount(other));
    }

    @Override
    public ItemStack removeStack(int slot, int count) {
        ItemStack result = Inventories.splitStack(getItems(), slot, count);
        if (!result.isEmpty()) {
            markDirty();
            updateStage();
        }

        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        ItemStack result = super.removeStack(slot);
        updateStage();
        return result;
    }

    // Not part of markDirty, placing a structure calls that and many piles in structures only look filled
    private void updateStage() {
        if (world == null || world.isClient()) return;

        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof WoodPileBlock)) return;

        int stage = hasAmount(9) ? 3 : hasAmount(5) ? 2 : hasAmount(1) ? 1 : 0;
        if (state.get(STAGE) != stage) {
            world.setBlockState(pos, Block.pushEntitiesUpBeforeBlockChange(state, state.with(STAGE, stage), world, pos));
        }
    }

    public boolean hasAmount(int amount) {
        int result = 0;
        for (int i = 0; i < size(); i++) {
            ItemStack stack = getStack(i);
            if (!stack.isEmpty()) {
                result++;
            }
        }
        return result >= amount;
    }

    @Override
    public void markDirty() {
        super.markDirty();
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public void clear() {
        inventory.clear();
    }


    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return Inventory.canPlayerUse(this, player);
    }
}
