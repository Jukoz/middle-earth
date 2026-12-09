package net.sevenstars.middleearth.features.smithing.block.forge;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.gui.fuelbox.FuelboxScreenHandler;

/**
 * A forge's fuelbox: five slots of fuel and the fire's burn. Each fuel item burns an eighth of its furnace time (coal
 * 10 s), and only while the forge has work: idle, the burn pauses and no new fuel is taken. Fed by hand (one, or crouching as many as fit) or through its screen,
 * which shows the burn as a furnace's flame.
 */
public final class FuelBox extends SimpleInventory {
    public static final int SLOTS = 5;
    private static final int DIVISOR = 8;
    private final Runnable changed;
    private int burnTime, burnTotal;
    private final float thrift;

    public final PropertyDelegate burn = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return index == 0 ? burnTime : burnTotal;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) burnTime = value;
            else burnTotal = value;
        }

        @Override
        public int size() {
            return 2;
        }
    };

    public FuelBox(Runnable changed) {
        this(changed, 1F);
    }

    /** {@code thrift}: how many times longer each fuel burns here. */
    public FuelBox(Runnable changed, float thrift) {
        super(SLOTS);
        this.changed = changed;
        this.thrift = thrift;
    }

    public static boolean isFuel(World world, ItemStack stack) {
        return world.getFuelRegistry().getFuelTicks(stack) > 0;
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return true; // the screen's slots check fuel
    }

    @Override
    public void markDirty() {
        super.markDirty();
        changed.run();
    }

    public boolean burning() {
        return burnTime > 0;
    }

    public float burnLeft() {
        return burnTotal <= 0 ? 0F : (float) burnTime / burnTotal;
    }

    /** Any fuel left to burn, in the fire or the slots. */
    public boolean hasFuel(World world) {
        if (burnTime > 0) return true;
        for (int i = 0; i < SLOTS; i++) if (isFuel(world, getStack(i))) return true;
        return false;
    }

    /** One tick of {@code work}: burns down, then lights the next fuel. True when lit or out changed. */
    public boolean tick(ServerWorld world, BlockPos pos, boolean work) {
        boolean was = burnTime > 0;
        if (burnTime > 0 && work) burnTime--;
        if (burnTime <= 0 && work) {
            for (int i = 0; i < SLOTS; i++) {
                ItemStack fuel = getStack(i);
                if (fuel.isEmpty() || !isFuel(world, fuel)) continue;
                burnTotal = burnTime = Math.max(1, Math.round(world.getFuelRegistry().getFuelTicks(fuel) * thrift / DIVISOR));
                boolean lava = fuel.isOf(Items.LAVA_BUCKET);
                fuel.decrement(1);
                if (lava) {
                    if (fuel.isEmpty()) setStack(i, Items.BUCKET.getDefaultStack());
                    else Block.dropStack(world, pos.up(), Items.BUCKET.getDefaultStack());
                }
                markDirty();
                break;
            }
        }
        return was != burnTime > 0;
    }

    /** Room for at least one of {@code stack}. */
    public boolean fits(World world, ItemStack stack) {
        if (!isFuel(world, stack)) return false;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack in = getStack(i);
            if (in.isEmpty() || ItemStack.areItemsAndComponentsEqual(in, stack) && in.getCount() < in.getMaxCount()) return true;
        }
        return false;
    }

    /** Puts one of {@code stack} in, or with {@code all} as many as fit up to a stack; how many went in. */
    public int add(World world, ItemStack stack, boolean all) {
        if (!isFuel(world, stack)) return 0;
        int want = all ? Math.min(stack.getCount(), stack.getMaxCount()) : 1, added = 0;
        for (int pass = 0; pass < 2 && added < want; pass++) {
            for (int i = 0; i < SLOTS && added < want; i++) {
                ItemStack in = getStack(i);
                if (pass == 0 && !in.isEmpty() && ItemStack.areItemsAndComponentsEqual(in, stack)) {
                    int n = Math.min(want - added, in.getMaxCount() - in.getCount());
                    in.increment(n);
                    added += n;
                } else if (pass == 1 && in.isEmpty()) {
                    int n = Math.min(want - added, stack.getMaxCount());
                    setStack(i, stack.copyWithCount(n));
                    added += n;
                }
            }
        }
        if (added > 0) markDirty();
        return added;
    }

    public void open(PlayerEntity player, String name) {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, inventory, p) -> new FuelboxScreenHandler(id, inventory, this, burn),
            Text.translatable("container." + MiddleEarth.MOD_ID + "." + name)));
    }

    public void write(WriteView view) {
        WriteView.ListAppender<ItemStack> list = view.getListAppender("fuel", ItemStack.OPTIONAL_CODEC);
        for (int i = 0; i < SLOTS; i++) list.add(getStack(i));
        view.putInt("burn_time", burnTime);
        view.putInt("burn_total", burnTotal);
    }

    public void read(ReadView view) {
        for (int i = 0; i < SLOTS; i++) getHeldStacks().set(i, ItemStack.EMPTY);
        int i = 0;
        for (ItemStack stack : view.getTypedListView("fuel", ItemStack.OPTIONAL_CODEC)) {
            if (i < SLOTS) getHeldStacks().set(i++, stack);
        }
        burnTime = view.getInt("burn_time", 0);
        burnTotal = view.getInt("burn_total", 0);
    }
}
