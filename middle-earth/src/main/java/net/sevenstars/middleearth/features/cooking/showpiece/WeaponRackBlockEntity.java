package net.sevenstars.middleearth.features.cooking.showpiece;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/** The weapons standing in a rack, one per slot along its length (see {@link WeaponRackBlock#slots()}). */
public class WeaponRackBlockEntity extends BlockEntity {
    private ItemStack[] weapons;

    public WeaponRackBlockEntity(BlockPos pos, BlockState state) {
        super(Showpieces.WEAPON_RACK_ENTITY, pos, state);
        weapons = new ItemStack[state.getBlock() instanceof WeaponRackBlock rack ? rack.slots().length : 0];
        Arrays.fill(weapons, ItemStack.EMPTY);
    }

    public int size() {
        return weapons.length;
    }

    public ItemStack weapon(int slot) {
        return weapons[slot];
    }

    /** Swords, axes, spears, maces, bows, crossbows, tridents and the like: anything you fight with. */
    public static boolean fits(ItemStack stack) {
        return stack.contains(DataComponentTypes.WEAPON) || stack.contains(DataComponentTypes.TOOL)
            || stack.contains(DataComponentTypes.PIERCING_WEAPON) || stack.contains(DataComponentTypes.KINETIC_WEAPON)
            || stack.isOf(Items.BOW) || stack.isOf(Items.CROSSBOW) || stack.isOf(Items.TRIDENT);
    }

    public boolean put(World world, PlayerEntity player, ItemStack stack) {
        if (!fits(stack)) return false;
        int slot = -1;
        for (int i = 0; i < weapons.length && slot < 0; i++) if (weapons[i].isEmpty()) slot = i;
        if (slot < 0) return false;
        if (!world.isClient()) {
            weapons[slot] = stack.copyWithCount(1);
            if (!player.isCreative()) stack.decrement(1);
            world.playSound(null, pos, SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), SoundCategory.BLOCKS, 0.6F, 1.1F);
            changed();
        }
        return true;
    }

    /** Takes the weapon nearest where the rack was clicked. */
    public boolean take(World world, PlayerEntity player, Vec3d hit) {
        int slot = nearest(hit);
        if (slot < 0) return false;
        if (!world.isClient()) {
            player.getInventory().offerOrDrop(weapons[slot]);
            weapons[slot] = ItemStack.EMPTY;
            world.playSound(null, pos, SoundEvents.ITEM_ARMOR_EQUIP_GENERIC.value(), SoundCategory.BLOCKS, 0.6F, 1.0F);
            changed();
        }
        return true;
    }

    // slot positions run west to east as drawn facing north, in core-block pixels
    private int nearest(Vec3d hit) {
        if (!(getCachedState().getBlock() instanceof WeaponRackBlock rack)) return -1;
        Direction facing = getCachedState().get(HorizontalFacingBlock.FACING);
        double dx = hit.x - pos.getX() - 0.5, dz = hit.z - pos.getZ() - 0.5;
        double local = switch (facing) {
            case EAST -> dz;
            case SOUTH -> -dx;
            case WEST -> -dz;
            default -> dx;
        } * 16 + 8;
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < weapons.length; i++) {
            if (weapons[i].isEmpty()) continue;
            double d = Math.abs(rack.slots()[i] - local);
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    public void changed() {
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        for (int i = 0; i < weapons.length; i++) if (!weapons[i].isEmpty()) view.put("weapon" + i, ItemStack.CODEC, weapons[i]);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        for (int i = 0; i < weapons.length; i++) weapons[i] = view.read("weapon" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) for (ItemStack stack : weapons) if (!stack.isEmpty()) Block.dropStack(world, pos, stack);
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
