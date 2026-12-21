package net.sevenstars.middleearth.features.cooking.cheese;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The cheese a placed wheel is, with its paste and rind colours kept for the block tint. */
public class CheeseWheelBlockEntity extends BlockEntity {
    private @Nullable BrewContents cheese;
    private int paste = 0xF0D890, rind = 0xC8A050;

    public CheeseWheelBlockEntity(BlockPos pos, BlockState state) {
        super(Cheese.WHEEL_ENTITY, pos, state);
    }

    public @Nullable BrewContents cheese() {
        return cheese;
    }

    /** 0 the cut paste, 1 the rind. */
    public int color(int tintIndex) {
        return tintIndex == 0 ? paste : rind;
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (cheese != null) view.put("cheese", BrewContents.CODEC, cheese);
        view.putInt("paste", paste);
        view.putInt("rind", rind);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        cheese = view.read("cheese", BrewContents.CODEC).orElse(null);
        paste = view.getInt("paste", paste);
        rind = view.getInt("rind", rind);
        // the tint comes from here, so a wheel whose data arrives after its block is drawn again
        if (world != null && world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), net.minecraft.block.Block.REDRAW_ON_MAIN_THREAD);
    }

    @Override
    protected void readComponents(ComponentsAccess components) {
        super.readComponents(components);
        BrewContents contents = components.get(DataComponentTypesME.BREW);
        if (contents != null) cheese = contents;
        DyedColorComponent dye = components.get(DataComponentTypes.DYED_COLOR);
        if (dye != null) paste = dye.rgb();
        CustomModelDataComponent data = components.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (data != null && !data.colors().isEmpty()) rind = data.colors().getFirst();
    }

    @Override
    protected void addComponents(ComponentMap.Builder builder) {
        super.addComponents(builder);
        if (cheese != null) builder.add(DataComponentTypesME.BREW, cheese);
        builder.add(DataComponentTypes.DYED_COLOR, new DyedColorComponent(paste));
        builder.add(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of(), List.of(), List.of(), List.of(rind)));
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
