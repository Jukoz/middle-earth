package net.sevenstars.middleearth.block.special.ringlore;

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
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import org.jetbrains.annotations.Nullable;

/** Holds the Ring Lore Tome set down as a ground tome, synced to clients so they can read it; dropped when the block goes. */
public class RingLoreGroundTomeBlockEntity extends BlockEntity {
    private ItemStack tome = ItemStack.EMPTY;

    public RingLoreGroundTomeBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistryME.RING_LORE_GROUND_TOME, pos, state);
    }

    public ItemStack getStack() {
        return tome;
    }

    public void setStack(ItemStack stack) {
        tome = stack;
        update();
    }

    public void update() {
        markDirty();
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_ALL);
        }
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null && !tome.isEmpty()) {
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), tome);
            tome = ItemStack.EMPTY;
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (!tome.isEmpty()) {
            view.put("tome", ItemStack.CODEC, tome);
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        tome = view.read("tome", ItemStack.CODEC).orElse(ItemStack.EMPTY);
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
