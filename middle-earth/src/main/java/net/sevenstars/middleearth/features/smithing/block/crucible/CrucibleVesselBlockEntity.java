package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A standing Crucible's contents: what Locking Crucible Tongs set down in it, cooling by the clock it left the fire on. */
public class CrucibleVesselBlockEntity extends BlockEntity {
    private CrucibleLoad load = CrucibleLoad.EMPTY;

    public CrucibleVesselBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.CRUCIBLE, pos, state);
    }

    public CrucibleLoad load() {
        return load;
    }

    public void setLoad(@Nullable CrucibleLoad next) {
        load = next == null ? CrucibleLoad.EMPTY : next;
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    public void emptyInputs(PlayerEntity player) {
        for (ItemStack in : load.inputs()) player.getInventory().offerOrDrop(in.copy());
        setLoad(load.withoutInputs());
    }

    @Override
    protected void addComponents(ComponentMap.Builder builder) {
        super.addComponents(builder);
        if (load.isEmpty()) return;
        builder.add(DataComponentTypesME.CRUCIBLE_LOAD, load);
        var slow = net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem.carrySlow(load);
        if (slow != null) builder.add(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, slow);
    }

    @Override
    protected void readComponents(ComponentsAccess components) {
        super.readComponents(components);
        load = components.getOrDefault(DataComponentTypesME.CRUCIBLE_LOAD, CrucibleLoad.EMPTY);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (!load.isEmpty()) view.put("load", CrucibleLoad.CODEC, load);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        load = view.read("load", CrucibleLoad.CODEC).orElse(CrucibleLoad.EMPTY);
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
