package net.sevenstars.middleearth.features.smithing.gui.forge;

import net.sevenstars.middleearth.features.smithing.SmithingScreenHandlers;

import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeOutput;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class ForgeAlloyingScreenHandler extends ScreenHandler {
    // The other button ids are the ForgeOutput ids
    public static final int SWITCH_MODE_BUTTON = 0;

    protected final Inventory inventory;
    protected final PropertyDelegate propertyDelegate;
    protected final World world;

    public ForgeAlloyingScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(6), new ArrayPropertyDelegate(ForgeBlockEntity.PROPERTY_COUNT));
    }

    public ForgeAlloyingScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate delegate) {
        super(SmithingScreenHandlers.FORGE_ALLOYING_SCREEN_HANDLER, syncId);
        this.inventory = inventory;
        this.propertyDelegate = delegate;
        this.world = playerInventory.player.getEntityWorld();
        int maxItemStack = 64;
        checkSize(inventory, 6);

        this.addSlot(new ForgeAlloyingFuelSlot(inventory, this, 0, 35, 61));
        this.addSlot(new ForgeSlot(inventory, 1, 8,  16, maxItemStack));
        this.addSlot(new ForgeSlot(inventory, 2, 26, 16, maxItemStack));
        this.addSlot(new ForgeSlot(inventory, 3, 44, 16, maxItemStack));
        this.addSlot(new ForgeSlot(inventory, 4, 62, 16, maxItemStack));
        this.addSlot(new ForgeOutputSlot(playerInventory.player, inventory, 5, 137, 57, true));

        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);
        inventory.onOpen(playerInventory.player);
        addProperties(delegate);
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (!(this.inventory instanceof ForgeBlockEntity forge)) return false;
        if (id == SWITCH_MODE_BUTTON) {
            forge.switchMode();
            return true;
        }

        ForgeOutput output = ForgeOutput.byId(id);
        if (output == null) return false;
        forge.outputItemStack(output);
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        ItemStack stack = ItemStack.EMPTY;
        Slot invSlot = this.slots.get(slot);

        if(invSlot.hasStack()) {
            ItemStack originalStack = invSlot.getStack();
            if(slot < this.inventory.size()) {
                if(!this.insertItem(originalStack, this.inventory.size(), this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.insertItem(originalStack, 0, this.inventory.size() - 1, false)) {
                return ItemStack.EMPTY;
            }
            if (originalStack.isEmpty()) {
                invSlot.setStack(ItemStack.EMPTY);
            } else {
                invSlot.markDirty();
            }
        }
        return stack;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }

    public boolean isCooking() {
        return propertyDelegate.get(ForgeBlockEntity.FUEL_TIME_PROPERTY) > 0;
    }

    public boolean heatingMode() {
        return propertyDelegate.get(ForgeBlockEntity.ALLOYING_PROPERTY) == 0;
    }

    public float getScaledCooking() {
        int cooking = this.propertyDelegate.get(ForgeBlockEntity.FUEL_TIME_PROPERTY);
        int maxCooking = this.propertyDelegate.get(ForgeBlockEntity.MAX_FUEL_TIME_PROPERTY);
        if(maxCooking == 0) maxCooking = 200;

        return (float) cooking / maxCooking;
    }

    public float getScaledStoredLiquid() {
        return (float) this.getStoredLiquid() / ForgeBlockEntity.MAX_STORAGE;
    }

    public int getStoredLiquid() {
        return this.propertyDelegate.get(ForgeBlockEntity.STORAGE_PROPERTY);
    }

    public MetalTypes getCurrentMetal() {
        return MetalTypes.getValue(this.propertyDelegate.get(ForgeBlockEntity.METAL_PROPERTY));
    }

    @Nullable
    public ForgeOutput getMaxOutput() {
        int liquid = this.getStoredLiquid();
        ForgeOutput maxOutput = null;
        for (ForgeOutput output : ForgeOutput.values()) {
            if (liquid >= output.getCost()) maxOutput = output;
        }
        return maxOutput;
    }

    public boolean isCrafting() {
        return propertyDelegate.get(ForgeBlockEntity.PROGRESS_PROPERTY) > 0;
    }

    public float getScaledProgress() {
        int progress = this.propertyDelegate.get(ForgeBlockEntity.PROGRESS_PROPERTY);

        return (float) progress / ForgeBlockEntity.MAX_PROGRESS;
    }

    private void addPlayerInventory(PlayerInventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 91 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(PlayerInventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 149));
        }
    }
}
