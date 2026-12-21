package net.sevenstars.middleearth.features.cooking.herb;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.GameplayConfigME;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock;
import org.jetbrains.annotations.Nullable;

/**
 * Up to four bunches drying on a rack (fresh herbs, sprouted barley; see {@link Drying}). A bunch dries in a set time in open air
 * (see {@link GameplayConfigME#DRYING_SECONDS}), four times as fast over a lit fire up to four blocks below (with only air between), and not at all
 * while rain falls on it; then it turns into its dried item, or its smoked one if most of the drying was in smoke.
 * The client is told only when a bunch's look steps on (four stages, fresh to dry).
 */
public class DryingRackBlockEntity extends BlockEntity {
    public static final int SLOTS = 4, STEP = 20, STAGES = 4, SMOKE_REACH = 4;
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".drying_rack.";
    private final ItemStack[] bunches = new ItemStack[SLOTS];
    private final int[] dried = new int[SLOTS];
    private final int[] smoke = new int[SLOTS];   // the part of dried[] done in smoke

    public DryingRackBlockEntity(BlockPos pos, BlockState state) {
        super(HerbBlocks.DRYING_RACK_ENTITY, pos, state);
        java.util.Arrays.fill(bunches, ItemStack.EMPTY);
    }

    private static int dryTicks() {
        return GameplayConfigME.DRYING_SECONDS * 20;
    }

    public ItemStack bunch(int slot) {
        return bunches[slot];
    }

    /** How dry the bunch in {@code slot} looks: 0 fresh .. STAGES - 1 dry. */
    public int stage(int slot) {
        ItemStack stack = bunches[slot];
        if (stack.isEmpty()) return 0;
        if (Drying.isDried(stack.getItem())) return STAGES - 1;
        return Math.min(STAGES - 2, dried[slot] * (STAGES - 1) / dryTicks());
    }

    public boolean hang(World world, PlayerEntity player, ItemStack stack) {
        if (Drying.of(stack.getItem()) == null) return false;
        int slot = -1;
        for (int i = 0; i < SLOTS && slot < 0; i++) if (bunches[i].isEmpty()) slot = i;
        if (slot < 0) {
            if (!world.isClient()) player.sendMessage(Text.translatable(LANG + "full"), true);
            return false;
        }
        if (!world.isClient()) {
            bunches[slot] = stack.copyWithCount(1);
            dried[slot] = 0;
            smoke[slot] = 0;
            if (!player.isCreative()) stack.decrement(1);
            world.playSound(null, pos, SoundEvents.BLOCK_AZALEA_LEAVES_PLACE, SoundCategory.BLOCKS, 0.7F, 1.2F);
            changed();
        }
        return true;
    }

    /** Takes the bunch nearest where the rack was clicked. */
    public boolean take(World world, PlayerEntity player, Vec3d hit) {
        int slot = nearest(hit);
        if (slot < 0) return false;
        if (!world.isClient()) {
            player.getInventory().offerOrDrop(bunches[slot]);
            bunches[slot] = ItemStack.EMPTY;
            dried[slot] = 0;
            smoke[slot] = 0;
            world.playSound(null, pos, SoundEvents.BLOCK_AZALEA_LEAVES_BREAK, SoundCategory.BLOCKS, 0.7F, 1.2F);
            changed();
        }
        return true;
    }

    // slots run west to east along the pole as drawn facing north (x = 3, 6.4, 9.8, 13.2 px)
    private int nearest(Vec3d hit) {
        Direction facing = getCachedState().get(DryingRackBlock.FACING);
        double local = facing.getAxis() == Direction.Axis.Z ? hit.x - pos.getX() : hit.z - pos.getZ();
        if (facing == Direction.SOUTH || facing == Direction.WEST) local = 1 - local;
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < SLOTS; i++) {
            if (bunches[i].isEmpty()) continue;
            double d = Math.abs(slotX(i) - local);
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    public static float slotX(int slot) {
        return (3F + slot * 3.4F) / 16F;
    }

    void tick(ServerWorld world) {
        if (world.getTime() % STEP != 0) return;
        boolean any = false;
        for (ItemStack stack : bunches) any |= !stack.isEmpty() && Drying.of(stack.getItem()) != null;
        if (!any || wet(world)) return;
        boolean smoky = smoked(world);
        int rate = smoky ? 4 : 1;
        boolean show = false;
        for (int i = 0; i < SLOTS; i++) {
            Drying drying = bunches[i].isEmpty() ? null : Drying.of(bunches[i].getItem());
            if (drying == null) continue;
            int before = stage(i);
            dried[i] += STEP * rate;
            if (smoky) smoke[i] += STEP * rate;
            if (dried[i] >= dryTicks()) {
                bunches[i] = new ItemStack(smoke[i] * 2 >= dryTicks() ? drying.smoked() : drying.dried());
                dried[i] = 0;
                smoke[i] = 0;
            }
            show |= stage(i) != before || Drying.isDried(bunches[i].getItem());
        }
        if (show) changed();
        else markDirty();
    }

    // rain or snow falling on the rack
    private boolean wet(World world) {
        return world.isRaining() && world.isSkyVisible(pos)
                && world.getBiome(pos).value().getPrecipitation(pos, world.getSeaLevel()) != net.minecraft.world.biome.Biome.Precipitation.NONE;
    }

    // a lit fire below, with nothing but air between it and the rack
    private boolean smoked(World world) {
        for (int down = 1; down <= SMOKE_REACH; down++) {
            BlockPos at = pos.down(down);
            BlockState state = world.getBlockState(at);
            if (isLitFire(state)) return true;
            if (!state.isAir()) return false;
        }
        return false;
    }

    // fires, campfires, coal forges and spits, and ME's braziers, bonfires and fire bowls; not candles, lamps or redstone
    private static boolean isLitFire(BlockState state) {
        if (state.isIn(BlockTags.FIRE)) return true;
        if (state.contains(CoalForgeBlock.FIRE)) return state.get(CoalForgeBlock.FIRE) == CoalForgeBlock.Fire.LIT;
        boolean fire = state.isIn(BlockTags.CAMPFIRES) || state.getBlock() instanceof net.sevenstars.middleearth.block.special.fireBlocks.AbstractToggleableFireBlock;
        return fire && state.contains(Properties.LIT) && state.get(Properties.LIT);
    }

    public void changed() {
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        for (int i = 0; i < SLOTS; i++) {
            if (!bunches[i].isEmpty()) view.put("bunch" + i, ItemStack.CODEC, bunches[i]);
            view.putInt("dried" + i, dried[i]);
            view.putInt("smoke" + i, smoke[i]);
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        for (int i = 0; i < SLOTS; i++) {
            bunches[i] = view.read("bunch" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
            dried[i] = view.getInt("dried" + i, 0);
            smoke[i] = view.getInt("smoke" + i, 0);
        }
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) for (ItemStack stack : bunches) if (!stack.isEmpty()) Block.dropStack(world, pos, stack);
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
