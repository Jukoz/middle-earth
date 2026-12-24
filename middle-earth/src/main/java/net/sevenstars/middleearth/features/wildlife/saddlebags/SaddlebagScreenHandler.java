package net.sevenstars.middleearth.features.wildlife.saddlebags;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.collection.DefaultedList;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.IdentityHashMap;

/**
 * Three rows of five over the player's inventory, laid out like a donkey's chest. On the server every change is
 * written straight back onto the fitted bag item, so whatever happens to the bags afterwards they carry their load.
 */
public class SaddlebagScreenHandler extends ScreenHandler {
    // each fitted stack open on the server, with its one shared inventory and how many screens show it
    private static final Map<ItemStack, Shared> OPEN = new IdentityHashMap<>();

    private final SimpleInventory bags;
    private final @Nullable AbstractHorseEntity mount;
    private final @Nullable ItemStack bagStack;

    /** Client side: the contents arrive through slot sync. */
    public SaddlebagScreenHandler(int syncId, PlayerInventory playerInventory, Integer mountId) {
        this(syncId, playerInventory, new SimpleInventory(Saddlebags.SLOTS),
                playerInventory.player.getEntityWorld().getEntityById(mountId) instanceof AbstractHorseEntity horse ? horse : null, null);
    }

    public SaddlebagScreenHandler(int syncId, PlayerInventory playerInventory, AbstractHorseEntity mount, ItemStack bagStack) {
        this(syncId, playerInventory, load(bagStack), mount, bagStack);
    }

    private SaddlebagScreenHandler(int syncId, PlayerInventory playerInventory, SimpleInventory bags,
                                   @Nullable AbstractHorseEntity mount, @Nullable ItemStack bagStack) {
        super(Saddlebags.SCREEN_HANDLER, syncId);
        this.bags = bags;
        this.mount = mount;
        this.bagStack = bagStack;
        bags.onOpen(playerInventory.player);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 5; col++) {
                addSlot(new BagSlot(bags, col + row * 5, 80 + col * 18, 18 + row * 18));
            }
        }
        addPlayerSlots(playerInventory, 8, 84);
    }

    /**
     * Everyone looking into the same bags shares one inventory, so two open screens never hold separate copies.
     * The entry is kept while any screen shows it and dropped when the last one closes.
     */
    private static SimpleInventory load(ItemStack bagStack) {
        Shared shared = OPEN.computeIfAbsent(bagStack, Shared::new);
        shared.viewers++;
        return shared;
    }

    /** Forgets the shared inventory of bags that have come off, in case a viewer left without closing. */
    static void forget(ItemStack bagStack) {
        OPEN.remove(bagStack);
    }

    /** Forgets every shared inventory, so a stopped integrated server carries none into the next world. */
    static void forgetAll() {
        OPEN.clear();
    }

    private static void save(ItemStack bagStack, SimpleInventory inventory) {
        DefaultedList<ItemStack> stacks = inventory.getHeldStacks();
        bagStack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(stacks));
    }

    private void save() {
        if (bagStack != null) save(bagStack, bags);
    }

    public boolean isFor(Entity entity) {
        return mount == entity;
    }

    @Nullable
    public AbstractHorseEntity getMount() {
        return mount;
    }

    /** Bags and other nested storage are refused, as shulker boxes refuse them. */
    public static boolean accepts(ItemStack stack) {
        return stack.getItem().canBeNested();
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        if (mount == null) return true;
        return mount.isAlive() && mount.getAttached(Saddlebags.BAGS) == bagStack && player.canInteractWithEntity(mount, 4.0);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        bags.onClose(player);
        save();
        if (bagStack != null && OPEN.get(bagStack) instanceof Shared shared && --shared.viewers <= 0) OPEN.remove(bagStack);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index < Saddlebags.SLOTS) {
            if (!insertItem(stack, Saddlebags.SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!accepts(stack) || !insertItem(stack, 0, Saddlebags.SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return original;
    }

    private static class Shared extends SimpleInventory {
        int viewers;

        Shared(ItemStack bagStack) {
            super(Saddlebags.SLOTS);
            bagStack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).copyTo(getHeldStacks());
            addListener(changed -> save(bagStack, this));
        }
    }

    private static class BagSlot extends Slot {
        BagSlot(SimpleInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return accepts(stack);
        }
    }
}
