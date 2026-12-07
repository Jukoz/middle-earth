package net.sevenstars.middleearth.features.smithing.block.castingbench;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleMould;
import net.sevenstars.middleearth.features.smithing.heat.Cooling;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * One bench's share of a pour: the cast lying in its mould, the metal and mould it was poured as, when the pour began
 * and how far this bench lies from the one poured on, which sets when the spreading metal reaches it (BenchFlow). The
 * cast stays liquid until its last cell is reached and LIQUID_TICKS more; then it is a hot item that cools as any does.
 */
public class CastingBenchBlockEntity extends BlockEntity {
    /** How long the metal stays liquid once it has filled the bench. */
    public static final int LIQUID_TICKS = 40;
    private ItemStack cast = ItemStack.EMPTY;
    private CrucibleMould mould = CrucibleMould.INGOT;
    private MetalTypes metal = MetalTypes.EMPTY;
    private long landed;
    private BlockPos fromSource = BlockPos.ORIGIN;

    public CastingBenchBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.CASTING_BENCH, pos, state);
    }

    public boolean hasCast() {
        return !cast.isEmpty();
    }

    public ItemStack cast() {
        return cast;
    }

    public CrucibleMould castMould() {
        return mould;
    }

    public MetalTypes metal() {
        return metal;
    }

    public long landed() {
        return landed;
    }

    /** This bench's offset from the one poured on. */
    public BlockPos fromSource() {
        return fromSource;
    }

    /** The shape of the bench poured on, as this bench's group stands. */
    public BenchShape sourceShape() {
        BlockState state = getCachedState();
        if (!(state.getBlock() instanceof CastingBenchBlock)) return BenchShape.SINGLE;
        return state.get(CastingBenchBlock.SHAPE).at(pos, pos.subtract(fromSource));
    }

    /** Ticks from the pour until this bench's metal sets. */
    public int setTicks() {
        return BenchFlow.fillTicks(mould, sourceShape(), fromSource) + LIQUID_TICKS;
    }

    public boolean liquid(long now) {
        return hasCast() && now - landed < setTicks();
    }

    public int heat() {
        TemperatureDataComponent temperature = cast.get(DataComponentTypesME.TEMPERATURE_DATA);
        return temperature == null ? 0 : temperature.temperature();
    }

    public void land(ItemStack piece, CrucibleMould into, MetalTypes of, long now, BlockPos offset) {
        cast = piece;
        fromSource = offset;
        mould = into;
        metal = of;
        landed = now;
        sync();
    }

    /** One piece off the cast, or all of it. */
    public ItemStack take() {
        return take(1);
    }

    public ItemStack take(int count) {
        ItemStack one = cast.split(count);
        if (cast.isEmpty()) metal = MetalTypes.EMPTY;
        sync();
        return one;
    }

    void tick(ServerWorld world) {
        if (cast.isEmpty() || world.getTime() % 20 != 0 || liquid(world.getTime())) return;
        if (Cooling.cool(world, cast)) sync();
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null && !cast.isEmpty()) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, cast);
        cast = ItemStack.EMPTY;
        super.onBlockReplaced(pos, oldState);
    }

    private void sync() {
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (cast.isEmpty()) return;
        view.put("cast", ItemStack.CODEC, cast);
        view.putString("mould", mould.asString());
        view.putString("metal", metal.getName());
        view.putLong("landed", landed);
        view.putInt("from_x", fromSource.getX());
        view.putInt("from_z", fromSource.getZ());
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        cast = view.read("cast", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        mould = CrucibleMould.byName(view.getString("mould", "ingot"));
        metal = Objects.requireNonNullElse(MetalTypes.fromValue(view.getString("metal", "empty")), MetalTypes.EMPTY);
        landed = view.getLong("landed", 0L);
        fromSource = new BlockPos(view.getInt("from_x", 0), 0, view.getInt("from_z", 0));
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
