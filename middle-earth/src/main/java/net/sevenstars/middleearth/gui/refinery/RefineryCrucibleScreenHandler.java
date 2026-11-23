package net.sevenstars.middleearth.gui.refinery;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.block.special.refinery.RefineryCrucible;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.gui.ScreenHandlerRegistryME;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * The pot's four metal slots in a row with the two catalyst slots below, over the player's inventory. What the load
 * makes is worked out on the server (only it knows the alloy recipes) and sent as two properties: the mode and the metal.
 */
public class RefineryCrucibleScreenHandler extends ScreenHandler {
    public static final int WIDTH = 176, HEIGHT = 166;
    public static final int METAL_X = 27, METAL_Y = 21, CATALYST_X = 45, CATALYST_Y = 47;

    private final RefineryCrucible crucible;
    private final PropertyDelegate outcome;
    /** Starts the melt on the server; null on the client. */
    private final @Nullable Consumer<ServerPlayerEntity> begin;

    public RefineryCrucibleScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new RefineryCrucible(() -> { }, player -> true, null), new ArrayPropertyDelegate(2), null);
    }

    public RefineryCrucibleScreenHandler(int syncId, PlayerInventory playerInventory, RefineryCrucible crucible, Consumer<ServerPlayerEntity> begin) {
        this(syncId, playerInventory, crucible, new PropertyDelegate() {
            @Override
            public int get(int index) {
                RefineryCrucible.Melt melt = crucible.melt();
                if (melt == null) {
                    return 0;
                }
                return index == 0 ? melt.mode().ordinal() + 1 : melt.metal().ordinal();
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int size() {
                return 2;
            }
        }, begin);
    }

    private RefineryCrucibleScreenHandler(int syncId, PlayerInventory playerInventory, RefineryCrucible crucible, PropertyDelegate outcome,
                                         @Nullable Consumer<ServerPlayerEntity> begin) {
        super(ScreenHandlerRegistryME.REFINERY_CRUCIBLE_SCREEN_HANDLER, syncId);
        this.crucible = crucible;
        this.outcome = outcome;
        this.begin = begin;
        crucible.onOpen(playerInventory.player);
        for (int i = 0; i < RefineryCrucible.SIZE; i++) {
            boolean metal = i < RefineryCrucible.METALS;
            int x = metal ? METAL_X + i * 18 : CATALYST_X + (i - RefineryCrucible.METALS) * 18;
            addSlot(new Slot(crucible, i, x, metal ? METAL_Y : CATALYST_Y) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return inventory.isValid(getIndex(), stack);
                }

                @Override
                public int getMaxItemCount() {
                    return 1;
                }
            });
        }
        addPlayerSlots(playerInventory, 8, 84);
        addProperties(outcome);
    }

    /** What the full load makes, as the server worked it out; null while it isn't a valid load. */
    public @Nullable RefineryCrucible.Melt melt() {
        int mode = outcome.get(0);
        if (mode <= 0 || mode > RefineryCrucible.Mode.values().length) {
            return null;
        }
        MetalTypes[] metals = MetalTypes.values();
        int metal = outcome.get(1);
        return metal < 0 || metal >= metals.length ? null : new RefineryCrucible.Melt(RefineryCrucible.Mode.values()[mode - 1], metals[metal]);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index < RefineryCrucible.SIZE) {
            if (!insertItem(stack, RefineryCrucible.SIZE, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!crucible.addOne(stack)) {
            // one item at a time into the slot that takes it; the click repeats while more fit
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return original;
    }

    /** Button 0 is Begin. */
    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id != 0 || begin == null || !(player instanceof ServerPlayerEntity serverPlayer) || melt() == null) {
            return false;
        }
        begin.accept(serverPlayer);
        return true;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return crucible.canPlayerUse(player);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        crucible.onClose(player);
    }
}
