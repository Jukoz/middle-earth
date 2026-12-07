package net.sevenstars.middleearth.features.smithing.block.forge;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.Direction;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.heat.BellowsFed;
import net.sevenstars.middleearth.features.smithing.heat.HeatSource;
import org.jetbrains.annotations.Nullable;

/**
 * A forge a smith heats pieces in: the 2-tall forge or a coal forge. Pieces set down in it heat slowly on their own
 * (its HeatBed); a piece held in it with tongs (ForgeHold) heats fast. Its fuelbox burns only while there is such work,
 * and a bellows pump speeds both for a while.
 */
public interface ForgeStation extends BellowsFed {
    /** Ticks to full heat: set down, set down with the bellows, held, held with the bellows. */
    float SET_DOWN_TICKS = 480, SET_DOWN_BLOWN_TICKS = 200, HELD_TICKS = 200, HELD_BLOWN_TICKS = 80;

    static float setDownRate(boolean blown) {
        return HeatSource.KEPT_MAX / (blown ? SET_DOWN_BLOWN_TICKS : SET_DOWN_TICKS);
    }

    static float heldRate(boolean blown) {
        return HeatSource.KEPT_MAX / (blown ? HELD_BLOWN_TICKS : HELD_TICKS);
    }

    HeatBed bed();

    /** How hot a piece held in it with tongs gets (a coal hearth stops short of the big forges' 120). */
    default float heldCap() {
        return HeatSource.KEPT_MAX;
    }

    /** How much faster than a standard forge it heats (a racial build is a little better). */
    default float speed() {
        return 1F;
    }

    void pumped();

    /** The bellows a smith holding a piece here works as they hold, or null. */
    default @Nullable BlockPos workedBellows() {
        return null;
    }

    /** Whether the bellows at {@code bellows} blows into it. */
    default boolean acceptsBellows(BlockPos bellows) {
        return true;
    }

    FuelBox fuel();

    /** The fuelbox screen's title key, under container.middle-earth. */
    String fuelboxName();

    default boolean burning() {
        return fuel().burning();
    }

    /** Pieces short of full heat, one held in it, or a crucible in it to keep hot. */
    default boolean hasWork(World world) {
        return bed().wantsHeat() || ForgeHold.heldAt(world, self().getPos()) || crucibleWantsHeat(world);
    }

    /** A crucible set in a hearth heats to here (its 0..1 scale against KEPT_MAX): the hearth's 100. */
    float CRUCIBLE_CAP = 100F / HeatSource.KEPT_MAX;

    /** The crucible set in it to keep hot (an empty pot is the empty load), or null; only coal forge hearths take one. */
    default @Nullable net.sevenstars.middleearth.features.smithing.item.CrucibleLoad crucible() {
        return null;
    }

    default boolean takesCrucible() {
        return false;
    }

    /** A hearth's crucible takes the whole bed; the Large Forge keeps one beside its pieces. */
    default boolean crucibleAlone() {
        return true;
    }

    /** How hot its crucible gets, on the crucible's 0..1 scale. */
    default float crucibleCap() {
        return CRUCIBLE_CAP;
    }

    /** Where its crucible's model sits, its corner in block units from this block, and at what scale. */
    default Vec3d crucibleAt() {
        return Vec3d.ZERO;
    }

    default float crucibleScale() {
        return 1F;
    }

    /** Whether a click at {@code at} is on its crucible rather than its bed (where the two share it). */
    default boolean onCrucible(Vec3d at) {
        return false;
    }

    default void setCrucible(@Nullable net.sevenstars.middleearth.features.smithing.item.CrucibleLoad load) {}

    default boolean crucibleWantsHeat(World world) {
        net.sevenstars.middleearth.features.smithing.item.CrucibleLoad pot = crucible();
        return pot != null && !pot.isEmpty() && pot.heatAt(world.getTime()) < crucibleCap();
    }

    /** Where a held piece's jaws close, in the world. */
    Vec3d holdAnchor();

    /** Where set-down piece {@code slot} lies, in this block's space, and its turn about up (degrees). */
    Vec3d piecePlace(int slot);

    float pieceYaw(int slot);

    float pieceScale();

    /** True for the 2-tall forge, which the smith steps up to square as at an anvil. */
    boolean standsSquare();

    void changed();

    BlockEntity self();

    /** A point given in pixels for a forge facing north, turned to face {@code facing}, in block units. */
    static Vec3d turn(double x, double y, double z, Direction facing) {
        double tx = x, tz = z;
        switch (facing) {
            case EAST -> { tx = 16 - z; tz = x; }
            case SOUTH -> { tx = 16 - x; tz = 16 - z; }
            case WEST -> { tx = z; tz = 16 - x; }
            default -> { }
        }
        return new Vec3d(tx / 16, y / 16, tz / 16);
    }

    /** The forge at this block (the 2-tall forge from either half), or null. */
    static @Nullable ForgeStation at(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof ForgeBlock && state.get(ForgeBlock.PART) == ForgePart.TOP) pos = pos.down();
        if (state.getBlock() instanceof net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeBlock) pos = net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeBlock.anchor(pos, state);
        return world.getBlockEntity(pos) instanceof ForgeStation station ? station : null;
    }
}
