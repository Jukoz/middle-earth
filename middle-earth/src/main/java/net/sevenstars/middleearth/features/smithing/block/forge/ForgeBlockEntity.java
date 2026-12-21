package net.sevenstars.middleearth.features.smithing.block.forge;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import org.jetbrains.annotations.Nullable;

/**
 * The 2-tall forge (bottom half only): the fuelbox below and up to four pieces set down in the upper opening, two by
 * two behind where a held piece goes. A bellows pump on either half speeds it for BOOST_TICKS.
 */
public class ForgeBlockEntity extends BlockEntity implements ForgeStation {
    public static final int PIECES = 4;
    private static final int BOOST_TICKS = 40;
    private final SmithingStyle style;
    private final HeatBed bed = new HeatBed(PIECES);
    private final FuelBox fuel;
    private long lastPump = Long.MIN_VALUE / 2;

    public ForgeBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.FORGE, pos, state);
        style = state.getBlock() instanceof ForgeBlock forge ? forge.style : SmithingStyle.STANDARD;
        fuel = new FuelBox(this::changed, style.speed);
    }

    @Override
    public HeatBed bed() {
        return bed;
    }

    @Override
    public FuelBox fuel() {
        return fuel;
    }

    @Override
    public String fuelboxName() {
        return style == SmithingStyle.STANDARD ? "forge" : style.asString() + "_forge";
    }

    @Override
    public BlockEntity self() {
        return this;
    }

    @Override
    public float speed() {
        return style.speed;
    }

    @Override
    public void pumped() {
        if (world == null) return;
        lastPump = world.getTime();
        changed();
    }

    @Override
    public boolean bellowsBoosted() {
        return world != null && world.getTime() - lastPump < BOOST_TICKS;
    }

    private Direction facing() {
        return getCachedState().get(ForgeBlock.FACING);
    }

    @Override
    public Vec3d holdAnchor() {
        return Vec3d.of(pos).add(ForgeStation.turn(style.holdAnchor.x, style.holdAnchor.y, style.holdAnchor.z, facing()));
    }

    @Override
    public Vec3d piecePlace(int slot) {
        return ForgeStation.turn(style.placeX(slot), style.pieceY, style.placeZ(slot), facing());
    }

    @Override
    public float pieceYaw(int slot) {
        return style.yaw(slot) - facing().getPositiveHorizontalDegrees();
    }

    @Override
    public float pieceScale() {
        return style.pieceScale;
    }

    @Override
    public boolean standsSquare() {
        return true;
    }

    public static void tick(ServerWorld world, BlockPos pos, BlockState state, ForgeBlockEntity forge) {
        boolean lightChanged = forge.fuel.tick(world, pos, forge.hasWork(world));
        boolean changed = forge.burning() ? forge.bed.heat(ForgeStation.setDownRate(forge.bellowsBoosted()) * forge.speed())
            : world.getTime() % 20 == 0 && forge.bed.cool(world);
        if (changed || lightChanged) forge.changed();
        boolean lit = forge.fuel.hasFuel(world);
        if (state.get(ForgeBlock.LIT) != lit) {
            world.setBlockState(pos, state.with(ForgeBlock.LIT, lit), Block.NOTIFY_ALL);
            BlockState top = world.getBlockState(pos.up());
            if (top.getBlock() instanceof ForgeBlock) world.setBlockState(pos.up(), top.with(ForgeBlock.LIT, lit), Block.NOTIFY_ALL);
        }
    }

    @Override
    public void changed() {
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        bed.write(view);
        fuel.write(view);
        view.putLong("last_pump", lastPump);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        bed.read(view);
        fuel.read(view);
        lastPump = view.getLong("last_pump", Long.MIN_VALUE / 2);
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) {
            bed.pieces().forEach(stack -> Block.dropStack(world, pos, stack));
            fuel.getHeldStacks().forEach(stack -> Block.dropStack(world, pos, stack));
        }
        super.onBlockReplaced(pos, oldState);
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup) {
        return createNbt(registryLookup);
    }
}
