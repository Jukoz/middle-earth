package net.sevenstars.middleearth.entity.seat;

import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.sevenstars.middleearth.block.special.SeatBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Dismounting;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.vehicle.VehicleEntity;
import net.minecraft.item.Item;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

public class SeatEntity extends VehicleEntity {
    public SeatEntity(EntityType<?> type, World world) {
        super(type, world);
        setNoGravity(true);
        setSilent(true);
        setInvisible(true);
        setInvulnerable(true);
    }

    @Override
    protected Item asItem() {
        return null;
    }

    @Override
    public void tick() {
        World world = this.getEntityWorld();
        if(!world.isClient() && (!this.hasPassengers() || !(world.getBlockState(this.getBlockPos()).getBlock() instanceof SeatBlock)))
            this.discard();
    }

    @Override
    protected void readCustomData(ReadView view) {

    }

    @Override
    protected void writeCustomData(WriteView view) {

    }

    @Override
    public Vec3d updatePassengerForDismount(LivingEntity passenger) {
        World world = this.getEntityWorld();
        BlockPos pos = this.getBlockPos();
        BlockState state = world.getBlockState(pos);
        Direction front = state.contains(Properties.HORIZONTAL_FACING) ? state.get(Properties.HORIZONTAL_FACING) : passenger.getHorizontalFacing();
        for(Direction direction : List.of(front, front.rotateYClockwise(), front.rotateYCounterclockwise(), front.getOpposite())) {
            Vec3d spot = Dismounting.findRespawnPos(passenger.getType(), world, pos.offset(direction), true);
            if(spot != null && isPathClear(world, passenger, spot, direction)) return spot;
        }
        return super.updatePassengerForDismount(passenger);
    }

    // The rider lands mid-block, so a closed door or trapdoor on the near edge of that block would be skipped past
    private static boolean isPathClear(World world, LivingEntity passenger, Vec3d spot, Direction direction) {
        Box body = passenger.getType().getDimensions().getBoxAt(spot);
        // 0.19 reaches back to just short of the seat block's face
        Box gap = body.stretch(-direction.getOffsetX() * 0.19, 0, -direction.getOffsetZ() * 0.19);
        return world.isSpaceEmpty(passenger, gap);
    }
}
