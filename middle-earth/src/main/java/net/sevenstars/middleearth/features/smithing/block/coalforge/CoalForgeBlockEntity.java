package net.sevenstars.middleearth.features.smithing.block.coalforge;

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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeStation;
import net.sevenstars.middleearth.features.smithing.block.forge.FuelBox;
import net.sevenstars.middleearth.features.smithing.block.forge.HeatBed;
import org.jetbrains.annotations.Nullable;

/**
 * A coal forge's fuelbox, the four pieces lying in its coals (a joined pair holds eight) and when its bellows last
 * blew. A joined pair shares the one bellows (either half counts as blown when the other was) and one fuelbox, kept
 * by the half at the lower position.
 */
public class CoalForgeBlockEntity extends BlockEntity implements ForgeStation {
    public static final int PIECES = 4;
    private static final int BOOST_TICKS = 40;
    private static final double[][] PLACES = {{5, 5}, {11, 5}, {5, 11}, {11, 11}};
    private static final float[] YAWS = {30, -20, -55, 10};
    // a hearth heats set-down pieces to 100 and a piece held in its coals to 110
    private final HeatBed bed = new HeatBed(PIECES, 100);
    private final FuelBox fuel = new FuelBox(this::changed);
    private long lastPump = Long.MIN_VALUE / 2;
    private @Nullable net.sevenstars.middleearth.features.smithing.item.CrucibleLoad crucible;

    public CoalForgeBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.COAL_FORGE, pos, state);
    }

    @Override
    public HeatBed bed() {
        return bed;
    }

    @Override
    public float heldCap() {
        return 110;
    }

    @Override
    public FuelBox fuel() {
        return keeper().fuel;
    }

    /** The half whose fuelbox a joined pair burns from: the one at the lower position; a lone forge keeps its own. */
    private CoalForgeBlockEntity keeper() {
        CoalForgeBlockEntity partner = partner();
        return partner != null && partner.pos.compareTo(pos) < 0 ? partner : this;
    }

    private @Nullable CoalForgeBlockEntity partner() {
        BlockPos other = world == null ? null : CoalForgeBlock.partner(pos, getCachedState());
        return other != null && world.getBlockEntity(other) instanceof CoalForgeBlockEntity partner ? partner : null;
    }

    @Override
    public @Nullable net.sevenstars.middleearth.features.smithing.item.CrucibleLoad crucible() {
        return crucible;
    }

    @Override
    public boolean takesCrucible() {
        return true;
    }

    // sat a pixel down into the coals
    @Override
    public Vec3d crucibleAt() {
        return new Vec3d(0, (CoalForgeBlock.BED - 1) / 16.0, 0);
    }

    @Override
    public void setCrucible(@Nullable net.sevenstars.middleearth.features.smithing.item.CrucibleLoad load) {
        crucible = load;
        changed();
    }

    // a crucible in a burning hearth gains heat as a set-down piece does, up to the hearth's cap; out of the fire it
    // cools by its own clock. Stepped every 10 ticks so the load isn't resent each tick.
    private boolean heatCrucible(ServerWorld world) {
        if (crucible == null || crucible.isEmpty() || !burning() || world.getTime() % 10 != 0) return false;
        long now = world.getTime();
        float heat = crucible.heatAt(now);
        if (heat >= CRUCIBLE_CAP) return false;
        float step = 10F / (bellowsBoosted() ? SET_DOWN_BLOWN_TICKS : SET_DOWN_TICKS);
        crucible = new net.sevenstars.middleearth.features.smithing.item.CrucibleLoad(crucible.inputs(), crucible.storage(), crucible.metal(), Math.min(CRUCIBLE_CAP, heat + step), now);
        return true;
    }

    @Override
    public String fuelboxName() {
        return getCachedState().get(CoalForgeBlock.JOINED) == CoalForgeBlock.Side.NONE ? "coal_forge" : "large_coal_forge";
    }

    @Override
    public BlockEntity self() {
        return this;
    }

    @Override
    public Vec3d holdAnchor() {
        return Vec3d.of(pos).add(0.5, (CoalForgeBlock.BED + 1.5) / 16.0, 0.5);
    }

    @Override
    public Vec3d piecePlace(int slot) {
        return ForgeStation.turn(PLACES[slot][0], CoalForgeBlock.BED + 0.65, PLACES[slot][1], Direction.NORTH);
    }

    @Override
    public float pieceYaw(int slot) {
        return YAWS[slot];
    }

    @Override
    public float pieceScale() {
        return 0.35F;
    }

    @Override
    public boolean standsSquare() {
        return false;
    }

    // its own bellows, else its joined partner's
    @Override
    public @Nullable BlockPos workedBellows() {
        BlockPos own = bellowsOf(pos, getCachedState());
        if (own != null || world == null) return own;
        BlockPos other = CoalForgeBlock.partner(pos, getCachedState());
        return other == null ? null : bellowsOf(other, world.getBlockState(other));
    }

    private static @Nullable BlockPos bellowsOf(BlockPos at, BlockState state) {
        if (!(state.getBlock() instanceof CoalForgeBlock)) return null;
        Direction side = state.get(CoalForgeBlock.BELLOWS).side;
        return side == null ? null : at.offset(side);
    }

    /** Only the bellows on its tuyere's side helps. */
    @Override
    public boolean acceptsBellows(BlockPos bellows) {
        Direction side = getCachedState().get(CoalForgeBlock.BELLOWS).side;
        return side != null && pos.offset(side).equals(bellows);
    }

    @Override
    public void pumped() {
        if (world == null) return;
        lastPump = world.getTime();
        changed();
    }

    @Override
    public boolean bellowsBoosted() {
        if (blownRecently()) return true;
        CoalForgeBlockEntity partner = partner();
        return partner != null && partner.blownRecently();
    }

    private boolean blownRecently() {
        return world != null && world.getTime() - lastPump < BOOST_TICKS;
    }

    public void tick(ServerWorld world, BlockState state) {
        CoalForgeBlockEntity keeper = keeper(), partner = partner();
        boolean lightChanged = false;
        if (keeper == this) lightChanged = fuel.tick(world, pos, hasWork(world) || partner != null && partner.hasWork(world));
        else if (!fuel.isEmpty()) handOver(world, keeper.fuel);
        FuelBox fuel = keeper.fuel;
        boolean changed = burning() ? bed.heat(ForgeStation.setDownRate(bellowsBoosted()))
            : world.getTime() % 20 == 0 && bed.cool(world);
        if (heatCrucible(world)) changed = true;
        if (changed || lightChanged) changed();
        CoalForgeBlock.Fire fire = fuel.hasFuel(world) ? CoalForgeBlock.Fire.LIT
            : fuel.isEmpty() ? CoalForgeBlock.Fire.EMPTY : CoalForgeBlock.Fire.COAL;
        if (state.get(CoalForgeBlock.FIRE) != fire) world.setBlockState(pos, state.with(CoalForgeBlock.FIRE, fire), Block.NOTIFY_ALL);
    }

    // what this half held before joining goes into the shared box; anything that cannot burn is dropped
    private void handOver(ServerWorld world, FuelBox into) {
        for (int i = 0; i < FuelBox.SLOTS; i++) {
            ItemStack stack = fuel.getStack(i);
            if (stack.isEmpty()) continue;
            stack.decrement(into.add(world, stack, true));
            if (!stack.isEmpty() && !FuelBox.isFuel(world, stack)) {
                Block.dropStack(world, pos.up(), stack.copy());
                stack.setCount(0);
            }
        }
        fuel.markDirty();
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
        if (crucible != null) view.put("crucible", net.sevenstars.middleearth.features.smithing.item.CrucibleLoad.CODEC, crucible);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        bed.read(view);
        fuel.read(view);
        lastPump = view.getLong("last_pump", Long.MIN_VALUE / 2);
        crucible = view.read("crucible", net.sevenstars.middleearth.features.smithing.item.CrucibleLoad.CODEC).orElse(null);
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) {
            bed.pieces().forEach(stack -> Block.dropStack(world, pos, stack));
            fuel.getHeldStacks().forEach(stack -> Block.dropStack(world, pos, stack));
            if (crucible != null) {
                ItemStack pot = new ItemStack(net.sevenstars.middleearth.features.smithing.SmithingItems.CRUCIBLE);
                net.sevenstars.middleearth.features.smithing.item.CrucibleLoad kept = crucible.keptOnBreak(world, pos);
                if (!kept.isEmpty()) pot.set(net.sevenstars.middleearth.item.DataComponentTypesME.CRUCIBLE_LOAD, kept);
                Block.dropStack(world, pos, pot);
            }
        }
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
