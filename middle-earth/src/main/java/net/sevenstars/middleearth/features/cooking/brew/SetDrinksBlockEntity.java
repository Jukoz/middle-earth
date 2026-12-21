package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.cooking.CookingBlockEntities;
import org.jetbrains.annotations.Nullable;

/** The four vessels of a {@link SetDrinksBlock}, kept in step with its slot flags. */
public class SetDrinksBlockEntity extends BlockEntity {
    private final DefaultedList<ItemStack> vessels = DefaultedList.ofSize(4, ItemStack.EMPTY);

    public SetDrinksBlockEntity(BlockPos pos, BlockState state) {
        super(CookingBlockEntities.SET_DRINKS, pos, state);
    }

    public ItemStack get(int slot) {
        return vessels.get(slot);
    }

    public DefaultedList<ItemStack> vessels() {
        return vessels;
    }

    /** Puts or clears one vessel; the block goes once the last is taken. */
    public void put(int slot, ItemStack vessel) {
        vessels.set(slot, vessel);
        if (world == null) return;
        markDirty();
        BlockState state = getCachedState();
        boolean any = false;
        for (int i = 0; i < 4; i++) {
            state = state.with(SetDrinksBlock.SLOTS[i], !vessels.get(i).isEmpty());
            any |= !vessels.get(i).isEmpty();
        }
        if (!any) world.removeBlock(pos, false);
        else {
            world.setBlockState(pos, state, Block.NOTIFY_ALL);
            world.updateListeners(pos, state, state, Block.NOTIFY_ALL);
        }
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) ItemScatterer.spawn(world, pos, vessels);
        vessels.clear();
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, vessels);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        vessels.clear();
        Inventories.readData(view, vessels);
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
