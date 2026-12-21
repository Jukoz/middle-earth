package net.sevenstars.middleearth.features.smithing.block.largeforge;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleInputs;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeStation;
import net.sevenstars.middleearth.features.smithing.block.forge.FuelBox;
import net.sevenstars.middleearth.features.smithing.block.forge.HeatBed;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;

/**
 * The Large Forge (kept by its anchor cell): a fuelbox in its base and five pieces set down in its fire, or a crucible
 * filling it alone, all heating to 120. A crucible's load melts there as in the Foundry, a round a minute, faster while a bellows
 * on either side blows; nothing pours from it, the smith lifts the crucible out with Locking Crucible Tongs.
 */
public class LargeForgeBlockEntity extends BlockEntity implements ForgeStation {
    public static final int PIECES = 5;
    private static final int BOOST_TICKS = 40, MELT_BOOST = 4;
    /** Hot enough to melt: the crucible's heat on its 0..1 scale (60 of 120). */
    private static final float MELT_HEAT = 0.5F;
    // in px for a forge facing north: four corners of the coal bed (z 4..16 behind the front ledge) and its middle
    private static final double[][] PLACES = {{4, 7}, {12, 7}, {4, 13.5}, {12, 13.5}, {8, 10.25}};
    private static final float[] YAWS = {25, -30, -20, 35, 90};
    // the crucible full size (texels on the forge's own grid), its middle at whole pixels, sunk into the coals so its
    // rim clears the opening's lintel
    public static final double POT_X = 8, POT_Z = 10, POT_SINK = 4, POT_HALF = 5;
    private final HeatBed bed = new HeatBed(PIECES);
    private final FuelBox fuel = new FuelBox(this::changed);
    private long lastPump = Long.MIN_VALUE / 2;
    private @Nullable CrucibleLoad crucible;
    private int progress;

    public LargeForgeBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.LARGE_FORGE, pos, state);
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
        return "large_forge";
    }

    @Override
    public BlockEntity self() {
        return this;
    }

    private Direction facing() {
        return getCachedState().get(LargeForgeBlock.FACING);
    }

    @Override
    public Vec3d holdAnchor() {
        return Vec3d.of(pos).add(ForgeStation.turn(8, 3, 4, facing()));
    }

    @Override
    public Vec3d piecePlace(int slot) {
        return ForgeStation.turn(PLACES[slot][0], 0.65, PLACES[slot][1], facing());
    }

    @Override
    public float pieceYaw(int slot) {
        return YAWS[slot] - facing().getPositiveHorizontalDegrees();
    }

    @Override
    public float pieceScale() {
        return 0.35F;
    }

    @Override
    public boolean standsSquare() {
        return true;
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

    @Override
    public @Nullable CrucibleLoad crucible() {
        return crucible;
    }

    @Override
    public boolean takesCrucible() {
        return true;
    }

    @Override
    public float crucibleCap() {
        return 1F;
    }

    @Override
    public void setCrucible(@Nullable CrucibleLoad load) {
        crucible = load;
        progress = 0;
        changed();
    }

    @Override
    public Vec3d crucibleAt() {
        Vec3d centre = ForgeStation.turn(POT_X, 0, POT_Z, facing());
        return centre.add(-0.5, -POT_SINK / 16, -0.5);
    }

    /** Whether a point on the forge (a click) is on the crucible rather than the bed. */
    @Override
    public boolean onCrucible(Vec3d at) {
        if (crucible == null) return false;
        Vec3d centre = Vec3d.of(pos).add(ForgeStation.turn(POT_X, 0, POT_Z, facing()));
        double reach = (POT_HALF + 1) / 16.0;
        return Math.abs(at.x - centre.x) <= reach && Math.abs(at.z - centre.z) <= reach && at.y - pos.getY() < 10 / 16.0;
    }

    /** How far the round now melting has got, 0..1, or -1 when nothing melts. */
    public float meltProgress() {
        return progress <= 0 ? -1 : (float) progress / CrucibleBlockEntity.maxProgress();
    }

    @Override
    public boolean hasWork(World world) {
        return ForgeStation.super.hasWork(world) || world instanceof ServerWorld server && crucible != null
            && CrucibleInputs.meltable(server, crucible) != null;
    }

    public static void tick(ServerWorld world, BlockPos pos, BlockState state, LargeForgeBlockEntity forge) {
        boolean lightChanged = forge.fuel.tick(world, pos, forge.hasWork(world));
        boolean changed = forge.burning() ? forge.bed.heat(ForgeStation.setDownRate(forge.bellowsBoosted()))
            : world.getTime() % 20 == 0 && forge.bed.cool(world);
        if (forge.heatCrucible(world)) changed = true;
        if (forge.melt(world)) changed = true;
        if (changed || lightChanged) forge.changed();
        boolean lit = forge.fuel.hasFuel(world);
        if (state.get(LargeForgeBlock.LIT) != lit) LargeForgeBlock.setLit(world, pos, state, lit);
    }

    // the crucible heats while the fire burns, as a set-down piece does, to the full 120; stepped every 10 ticks
    private boolean heatCrucible(ServerWorld world) {
        if (crucible == null || !burning() || world.getTime() % 10 != 0) return false;
        long now = world.getTime();
        float heat = crucible.heatAt(now);
        if (heat >= crucibleCap()) return false;
        float step = 10F / (bellowsBoosted() ? SET_DOWN_BLOWN_TICKS : SET_DOWN_TICKS);
        crucible = new CrucibleLoad(crucible.inputs(), crucible.storage(), crucible.metal(), Math.min(crucibleCap(), heat + step), now);
        return true;
    }

    // a round of the crucible's recipe melts once it is hot and the fire burns; the bellows quicken it
    private boolean melt(ServerWorld world) {
        if (crucible == null || !burning() || crucible.heatAt(world.getTime()) < MELT_HEAT) return false;
        RecipeEntry<AlloyingRecipe> entry = CrucibleInputs.meltable(world, crucible);
        if (entry == null) {
            boolean had = progress > 0;
            progress = 0;
            return had;
        }
        progress += bellowsBoosted() ? MELT_BOOST : 1;
        if (progress < CrucibleBlockEntity.maxProgress()) return world.getTime() % 20 == 0;
        progress = 0;
        crucible = CrucibleInputs.meltRound(world, crucible, entry, Vec3d.of(pos).add(crucibleAt()).add(0.5, 0.6, 0.5));
        world.playSound(null, pos, SoundEvents.BLOCK_LAVA_POP, SoundCategory.BLOCKS, 0.6F, 0.9F);
        return true;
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
        view.putInt("progress", progress);
        if (crucible != null) view.put("crucible", CrucibleLoad.CODEC, crucible);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        bed.read(view);
        fuel.read(view);
        lastPump = view.getLong("last_pump", Long.MIN_VALUE / 2);
        progress = view.getInt("progress", 0);
        crucible = view.read("crucible", CrucibleLoad.CODEC).orElse(null);
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) {
            bed.pieces().forEach(stack -> Block.dropStack(world, pos, stack));
            fuel.getHeldStacks().forEach(stack -> Block.dropStack(world, pos, stack));
            if (crucible != null) {
                ItemStack pot = new ItemStack(SmithingItems.CRUCIBLE);
                CrucibleLoad kept = crucible.keptOnBreak(world, pos);
                if (!kept.isEmpty()) pot.set(DataComponentTypesME.CRUCIBLE_LOAD, kept);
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
