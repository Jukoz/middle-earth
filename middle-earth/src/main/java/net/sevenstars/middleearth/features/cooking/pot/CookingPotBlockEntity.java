package net.sevenstars.middleearth.features.cooking.pot;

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
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.cooking.CookingBlockEntities;
import org.jetbrains.annotations.Nullable;

/** A placed crockpot's contents; heated only while hanging over a lit campfire. */
public class CookingPotBlockEntity extends BlockEntity implements PotHolder {
    private final CookPot pot = new CookPot();

    public CookingPotBlockEntity(BlockPos pos, BlockState state) {
        super(CookingBlockEntities.COOKING_POT, pos, state);
    }

    @Override
    public CookPot pot() {
        return pot;
    }

    @Override
    public PotKind potKind() {
        return getCachedState().getBlock() instanceof CookingPotBlock block ? block.kind : PotKind.CROCKPOT;
    }

    @Override
    public boolean potHeated() {
        return world != null && getCachedState().get(CookingPotBlock.PLACE) == CookingPotBlock.Place.HANGING
            && CookingPotBlock.isLitFire(world.getBlockState(pos.down()));
    }

    /** The liquid's height in this block's model pixels. */
    public static float liquidY(PotKind kind, float fill) {
        return kind.floor + (kind.rim - kind.floor) * Math.max(0.15F, fill);
    }

    @Override
    public Vec3d potSurface() {
        return Vec3d.of(pos).add(0.5, liquidY(potKind(), pot.fill()) / 16, 0.5);
    }

    @Override
    public void potChanged() {
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    void tick(ServerWorld world) {
        if (pot.tick(world, potSurface(), potHeated(), potKind().speed)) potChanged();
        else if (pot.cooking()) markDirty();
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        pot.write(view);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        pot.read(view);
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) pot.empty().forEach(stack -> Block.dropStack(world, pos, stack));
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
