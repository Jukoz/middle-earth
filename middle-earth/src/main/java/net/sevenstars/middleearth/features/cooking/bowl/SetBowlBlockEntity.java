package net.sevenstars.middleearth.features.cooking.bowl;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/** What a set-down bowl holds: the empty bowl or the dish in it. */
public class SetBowlBlockEntity extends BlockEntity {
    private ItemStack stack = ItemStack.EMPTY;

    public SetBowlBlockEntity(BlockPos pos, BlockState state) {
        super(Bowls.SET_BOWL_ENTITY, pos, state);
    }

    public ItemStack getStack() {
        return stack;
    }

    public void setStack(ItemStack stack) {
        this.stack = stack;
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (!stack.isEmpty()) view.put("dish", ItemStack.CODEC, stack);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        stack = view.read("dish", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null && !stack.isEmpty()) Block.dropStack(world, pos, stack);
        super.onBlockReplaced(pos, oldState);
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
