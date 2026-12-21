package net.sevenstars.middleearth.gui.rings;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.block.special.ringlore.RingLoreGroundTomeBlockEntity;
import net.sevenstars.middleearth.gui.ScreenHandlerRegistryME;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.InscriptionScrollDataComponent;
import net.sevenstars.middleearth.item.items.rings.InscriptionScrollItem;
import net.sevenstars.middleearth.item.items.rings.RingLore;
import net.sevenstars.middleearth.item.items.rings.RingLoreTomeItem;

/**
 * An open Ring Lore Tome. Its back pages hold 27 inscription scrolls once it is restored, saved into the tome's
 * container component on every change. The scroll slots are never drawn: the screen lists them as a second contents,
 * scrolls are filed by shift-clicking them from the inventory (which only shows on that spread, {@link #scrollsShown})
 * and taken out with a button click carrying the slot index. A scroll filed unread has its words rolled then. The tome
 * is either in the player's inventory, whose slot is locked while open so it cannot be moved or duplicated, or set
 * down as a ground tome.
 */
public class RingLoreTomeScreenHandler extends ScreenHandler {
    public static final int SCROLL_SLOTS = 27;
    /** The inventory parchment under the book, and its first slot. */
    public static final int INVENTORY_X = 72;
    public static final int INVENTORY_Y = 228;
    public static final int PLAYER_X = INVENTORY_X + 8;
    public static final int PLAYER_Y = INVENTORY_Y + 8;

    /** Client side: whether the scroll contents spread is open, so the inventory shows. */
    public boolean scrollsShown;

    private final PlayerInventory playerInventory;
    private final RingLoreTomeSource source;
    private final int tomeSlot;
    private final SimpleInventory scrolls = new SimpleInventory(SCROLL_SLOTS) {
        @Override
        public void markDirty() {
            super.markDirty();
            save();
        }
    };

    public RingLoreTomeScreenHandler(int syncId, PlayerInventory playerInventory, RingLoreTomeSource source) {
        super(ScreenHandlerRegistryME.RING_LORE_TOME_SCREEN_HANDLER, syncId);
        this.playerInventory = playerInventory;
        this.source = source;
        this.tomeSlot = source.slot();
        ItemStack tome = tome();
        tome.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).copyTo(scrolls.getHeldStacks());
        for (int i = 0; i < SCROLL_SLOTS; i++) {
            addSlot(new Slot(scrolls, i, 0, 0) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return stack.getItem() instanceof InscriptionScrollItem && restored();
                }

                @Override
                public boolean isEnabled() {
                    return false;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addPlayerSlot(column + row * 9 + 9, PLAYER_X + column * 18, PLAYER_Y + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            addPlayerSlot(column, PLAYER_X + column * 18, PLAYER_Y + 58);
        }
    }

    public boolean restored() {
        return RingLore.isRestored(tome(), playerInventory.player.getEntityWorld().getRegistryManager());
    }

    private void addPlayerSlot(int index, int x, int y) {
        boolean locked = index == tomeSlot;
        addSlot(new Slot(playerInventory, index, x, y) {
            @Override
            public boolean canTakeItems(PlayerEntity player) {
                return !locked && super.canTakeItems(player);
            }

            @Override
            public boolean canInsert(ItemStack stack) {
                return !locked && super.canInsert(stack);
            }

            @Override
            public boolean isEnabled() {
                return scrollsShown;
            }
        });
    }

    public ItemStack tome() {
        if (!source.placed()) {
            return playerInventory.getStack(tomeSlot);
        }
        return groundTome() instanceof RingLoreGroundTomeBlockEntity ground ? ground.getStack() : ItemStack.EMPTY;
    }

    private RingLoreGroundTomeBlockEntity groundTome() {
        return playerInventory.player.getEntityWorld().getBlockEntity(source.pos()) instanceof RingLoreGroundTomeBlockEntity ground
                ? ground : null;
    }

    private void save() {
        ItemStack tome = tome();
        if (tome.getItem() instanceof RingLoreTomeItem) {
            tome.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(scrolls.getHeldStacks()));
            RingLoreGroundTomeBlockEntity ground = source.placed() ? groundTome() : null;
            if (ground != null) {
                ground.update();
            }
        }
    }

    /** Hotbar-key and offhand swaps could move the open tome out of its slot, so they are refused for it. */
    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (actionType == SlotActionType.SWAP && button == tomeSlot) {
            return;
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    /** Takes the scroll in slot {@code id} out into the player's inventory, as far as it has room. */
    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id < 0 || id >= SCROLL_SLOTS || scrolls.getStack(id).isEmpty()) {
            return false;
        }
        ItemStack stack = scrolls.getStack(id).copy();
        player.getInventory().insertStack(stack);
        scrolls.setStack(id, stack);
        return true;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return tome().getItem() instanceof RingLoreTomeItem
                && (!source.placed() || player.canInteractWithBlockAt(source.pos(), 4.0));
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index < SCROLL_SLOTS) {
            if (!insertItem(stack, SCROLL_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!(stack.getItem() instanceof InscriptionScrollItem) || !restored()) {
                return ItemStack.EMPTY;
            }
            InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
            if (scroll != null && scroll.unread() && player.getEntityWorld() instanceof ServerWorld world) {
                RingLore.pickWord(world.getRandom(), world.getRegistryManager(), null, null, scroll.tier())
                        .ifPresent(picked -> stack.set(DataComponentTypesME.INSCRIPTION_SCROLL, picked));
            }
            if (!insertItem(stack, 0, SCROLL_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return original;
    }
}
