package net.sevenstars.middleearth.features.smithing.gui.shapinganvil;

import net.sevenstars.middleearth.features.smithing.SmithingRecipes;
import net.sevenstars.middleearth.features.smithing.SmithingScreenHandlers;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.ServerRecipeManager;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.network.ShapingAnvilRecipePacket;

import java.util.List;

public class ShapingAnvilScreenHandler extends ScreenHandler {
    private final Inventory inventory;
    private final PropertyDelegate propertyDelegate;
    private final World world;
    private Item outputsInput = Items.AIR;
    private List<ItemStack> outputs = List.of();
    private ItemStack outputStack;
    private ItemStack syncedInput = ItemStack.EMPTY;
    private PlayerEntity player;

    public ShapingAnvilScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(1), new ArrayPropertyDelegate(2));
    }

    public ShapingAnvilScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate delegate) {
        super(SmithingScreenHandlers.TREATED_ANVIL_SCREEN_HANDLER, syncId);
        checkSize(inventory, 1);
        this.inventory = inventory;
        inventory.onOpen(playerInventory.player);
        this.propertyDelegate = delegate;
        this.world = playerInventory.player.getEntityWorld();
        this.outputStack = ItemStack.EMPTY;
        this.player = playerInventory.player;

        this.addSlot(new ShapingAnvilSlot(inventory, 0, 136, 33){
            @Override
            public void markDirty() {
                super.markDirty();
                ShapingAnvilScreenHandler.this.updateStack(ShapingAnvilScreenHandler.this.inventory);
            }
        });

        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);

        addProperties(delegate);


    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int invSlot) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(invSlot);
        if (slot != null && slot.hasStack()) {
            ItemStack originalStack = slot.getStack();
            newStack = originalStack.copy();
            if (invSlot < this.inventory.size()) {
                if (!this.insertItem(originalStack, this.inventory.size(), this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.insertItem(originalStack, 0, this.inventory.size(), false)) {
                return ItemStack.EMPTY;
            }

            if (originalStack.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
        }

        return newStack;
    }

    // The hammer, a hopper or another player can change the item too
    @Override
    public void sendContentUpdates() {
        super.sendContentUpdates();
        ItemStack input = this.inventory.getStack(0);
        if (!ItemStack.areEqual(input, this.syncedInput)) {
            this.syncedInput = input.copy();
            this.updateStack(this.inventory);
        }
    }

    public void updateStack(Inventory inventory) {
        ItemStack input = inventory.getStack(0);
        if (!this.world.isClient()){
            ServerRecipeManager serverRecipeManager = (ServerRecipeManager) this.world.getRecipeManager();
            this.setOutputs(input.getItem(), serverRecipeManager.getAllMatches(SmithingRecipes.ANVIL_SHAPING, new SingleStackRecipeInput(input), this.world)
                    .map(recipe -> recipe.value().getOutput()).toList());
            ServerPlayNetworking.send((ServerPlayerEntity) player, new ShapingAnvilRecipePacket(this.outputsInput, this.outputs));
        }
    }

    public void setOutputs(Item input, List<ItemStack> outputs) {
        this.outputsInput = input;
        this.outputs = outputs;
    }

    // The list lags behind the slot; the same item always has the same recipes
    public List<ItemStack> getOutputs() {
        return this.getSlot(0).getStack().isOf(this.outputsInput) ? this.outputs : List.of();
    }

    public int getSelectedRecipe() {
        return propertyDelegate.get(0);
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (!this.isInBounds(id)) return false;

        // The anvil's own index, so everyone who has it open sees the same choice
        propertyDelegate.set(0, id);
        return true;
    }

    private boolean isInBounds(int id) {
        return id >= 0 && id < this.getOutputs().size();
    }

    public ItemStack getOutputStack() {
        return outputStack;
    }

    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }

    private void addPlayerInventory(PlayerInventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(PlayerInventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 142));
        }
    }
}
