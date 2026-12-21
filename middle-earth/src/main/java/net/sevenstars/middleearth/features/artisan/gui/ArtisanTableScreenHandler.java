package net.sevenstars.middleearth.features.artisan.gui;

import net.sevenstars.middleearth.features.artisan.ArtisanBlocks;
import net.sevenstars.middleearth.features.artisan.ArtisanScreenHandlers;

import com.google.common.collect.Lists;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.recipe.ServerRecipeManager;
import net.minecraft.screen.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.common.recipe.MultipleStackRecipeInput;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.ArtisanDataComponent;
import net.sevenstars.middleearth.features.artisan.network.ArtisanIndexPacket;
import net.sevenstars.middleearth.features.artisan.network.ArtisanRecipePacket;
import net.sevenstars.middleearth.features.artisan.recipe.ArtisanRecipe;
import net.sevenstars.middleearth.recipe.RecipesME;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class ArtisanTableScreenHandler extends ScreenHandler {
    private final ScreenHandlerContext context;
    private final Property selectedRecipe;
    private final Property recipesSize;
    private final World world;
    private List<RecipeEntry<ArtisanRecipe>> availableRecipes;
    private List<ItemStack> outputs;
    long lastTakeTime;
    private ArtisanTableSlot[][] inputSlots;
    final Slot outputSlot;
    Runnable contentsChangedListener;
    public final Inventory input;
    final CraftingResultInventory output;
    private PlayerEntity playerEntity;
    private ArtisanTableInputsShape inputsShape = null;
    private int xp = 0;

    private String disposition;
    private boolean isCreative;

    public ArtisanTableScreenHandler(int syncId, PlayerInventory playerInventory, String disposition) {
        this(syncId, playerInventory, ScreenHandlerContext.EMPTY);

        String[] splited = disposition.split("/");
        this.disposition = splited[0];
        this.isCreative = Boolean.parseBoolean(splited[1]);
    }

    public ArtisanTableScreenHandler(int syncId, PlayerInventory playerInventory, final ScreenHandlerContext context) {
        super(ArtisanScreenHandlers.ARTISAN_SCREEN_HANDLER, syncId);
        this.selectedRecipe = Property.create();
        this.recipesSize = Property.create();
        this.availableRecipes = Lists.newArrayList();
        this.outputs = new ArrayList<>();
        this.contentsChangedListener = () -> {
        };

        this.disposition = "neutral";
        this.isCreative = false;

        this.input = new SimpleInventory(9) {
            public void markDirty() {
                super.markDirty();
                outputs.clear();
                ArtisanTableScreenHandler.this.onContentChanged(this);
                ArtisanTableScreenHandler.this.contentsChangedListener.run();
            }
        };
        this.output = new CraftingResultInventory();
        this.context = context;
        this.world = playerInventory.player.getEntityWorld();

        inputSlots = new ArtisanTableSlot[3][3];
        int index = 0;
        for(int y = 0; y < 3; y++) {
            for(int x = 0; x < 3; x++) {
                inputSlots[y][x] = (ArtisanTableSlot) this.addSlot(new ArtisanTableSlot(this.input, index++, 13 + 18*x, 16 + 18*y));
            }
        }

        this.outputSlot = this.addSlot(new Slot(this.output, 0, 165, 33) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return false;
            }

            @Override
            public void onTakeItem(PlayerEntity player, ItemStack itemStack) {
                itemStack.onCraftByPlayer(player, itemStack.getCount());
                ArtisanTableScreenHandler.this.output.unlockLastRecipe(player, this.getInputStacks());
                player.addExperience(getExperience(world));
                ArtisanTableScreenHandler.this.xp = 0;

                for(int y = 0; y < 3; y++) {
                    for(int x = 0; x < 3; x++) {
                        ArtisanTableSlot slot = inputSlots[y][x];
                        if(x == 0 && y == 0) itemStack = slot.takeStack(1);
                        else slot.takeStack(1);
                    }
                }

                if (!itemStack.isEmpty()) {
                    ArtisanTableScreenHandler.this.populateResult(player);
                }

                long l = world.getTime();
                if (ArtisanTableScreenHandler.this.lastTakeTime != l) {
                    world.playSound(null, (BlockPos)player.getBlockPos(), SoundEvents.ENTITY_VILLAGER_WORK_TOOLSMITH, SoundCategory.BLOCKS, 1.0f, 1.0f);
                    ArtisanTableScreenHandler.this.lastTakeTime = l;
                }

                super.onTakeItem(player, itemStack);
            }

            private List<ItemStack> getInputStacks() {
                return Arrays.stream(inputSlots)
                        .flatMap(slots -> Arrays.stream(slots).map(Slot::getStack))
                        .collect(Collectors.toList());
            }
        });

        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);

        this.addProperty(this.selectedRecipe);
    }

    public int getSelectedRecipe() {
        return this.selectedRecipe.get();
    }

    public List<RecipeEntry<ArtisanRecipe>> getAvailableRecipes() {
        return this.availableRecipes;
    }

    public List<ItemStack> getAvailableOutputs() {
        return this.outputs;
    }

    public int getAvailableOutputsSize() {
        return this.recipesSize.get();
    }

    public void addRecipeOutput(int index, ItemStack itemStack) {
        boolean exists = outputs.stream().anyMatch(item -> itemStack.getItem().equals(item.getItem()));
        if(exists) return;

        while (outputs.size() < index) {
            outputs.add(ItemStack.EMPTY);
        }
        outputs.add(itemStack);
    }

    public void setSelectedRecipe(int index) {
        selectedRecipe.set(index);
        ArtisanIndexPacket anvilIndexPacket = new ArtisanIndexPacket(index, this.syncId);
        ClientPlayNetworking.send(anvilIndexPacket);
    }

    private int getExperience(World world) {
        return ArtisanTableScreenHandler.this.xp;
    }

    public int getAvailableRecipeCount() {
        return this.availableRecipes.size();
    }

    public boolean canCraft() {
        return !this.availableRecipes.isEmpty();
    }

    public boolean canUse(PlayerEntity player) {
        this.playerEntity = player;
        return canUse(this.context, player, ArtisanBlocks.ARTISAN_TABLE);
    }

    public boolean onButtonClick(PlayerEntity player, int id) {
        this.playerEntity = player;
        if (this.isInBounds(id)) {
            this.selectedRecipe.set(id);
            this.populateResult(player);
        }
        return true;
    }

    private boolean isInBounds(int id) {
        if(this.playerEntity.getEntityWorld().isClient()) {
            return id >= 0 && id < this.outputs.size();
        } else {
            return id >= 0 && id < this.availableRecipes.size();
        }
    }

    public void onContentChanged(Inventory inventory) {
        // Bundles call this with the player inventory
        if(inventory != this.input) {
            super.onContentChanged(inventory);
            return;
        }
        this.updateInput();
    }

    public void updateIndex(int index){
        this.selectedRecipe.set(index);
        this.populateResult(this.playerEntity);
    }

    public void changeTab(String shapeId) {
        if(playerEntity != null) {
            this.dropInventory(this.playerEntity, this.input);
            this.outputSlot.setStack(ItemStack.EMPTY);
        }

        ArtisanTableInputsShape inputsShape = ArtisanTableInputsShape.getShape(shapeId);
        if(inputsShape == null) return;
        this.inputsShape = inputsShape;
        for(int y = 0; y < 3; y++) {
            for(int x = 0; x < 3; x++) {
                ArtisanTableSlot slot = inputSlots[y][x];
                InputType inputType = this.inputsShape.getInputType(x,y);
                if(inputType == null) continue;
                else if(inputType == InputType.NONE) slot.setEnabled(false);
                else slot.setEnabled(true);
                slot.setInputType(inputType);
            }
        }
    }

    private void updateInput() {
        if(this.inputsShape == null) return;
        String currentCategory = this.inputsShape.getId();
        if(currentCategory == null) return;

        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < this.input.size(); i++) {
            ArtisanTableSlot slot = inputSlots[i / 3][i % 3];
            if(slot.isEnabled()) {
                inputs.add(this.input.getStack(i));
            }
        }
        this.availableRecipes.clear();
        this.selectedRecipe.set(-1);
        this.outputSlot.setStackNoCallbacks(ItemStack.EMPTY);
        if (!inputs.isEmpty()) {
            if (!this.world.isClient()){
                ServerRecipeManager serverRecipeManager = (ServerRecipeManager) this.world.getRecipeManager();
                this.availableRecipes = serverRecipeManager.getAllMatches(RecipesME.ARTISAN_TABLE_SUPPLIER.get(), new MultipleStackRecipeInput(inputs), this.world).toList();
            }
        }

        ArrayList<RecipeEntry<ArtisanRecipe>> filteredRecipes = new ArrayList<>();
        for(RecipeEntry<ArtisanRecipe> recipeEntry : this.availableRecipes) {
            if (recipeEntry.value().category.equals(currentCategory)){
                if (DispositionType.valueOf(recipeEntry.value().disposition.toUpperCase(java.util.Locale.ROOT)) == DispositionType.NEUTRAL){
                    filteredRecipes.add(recipeEntry);
                } else if(DispositionType.valueOf(recipeEntry.value().disposition.toUpperCase(java.util.Locale.ROOT)) == DispositionType.valueOf(this.disposition.toUpperCase(java.util.Locale.ROOT)) || this.isCreative) {
                    filteredRecipes.add(recipeEntry);
                }
            }
        }
        this.availableRecipes = filteredRecipes;
        int index = 0;
        for(RecipeEntry<ArtisanRecipe> recipe : availableRecipes) {
            ArtisanRecipePacket artisanRecipePacket = new ArtisanRecipePacket(index++, recipe.value().getOutput());
            ServerPlayNetworking.send((ServerPlayerEntity) this.playerEntity, artisanRecipePacket);
        }
        this.recipesSize.set(availableRecipes.size());
    }

    void populateResult(PlayerEntity player) {
        this.playerEntity = player;
        if (!this.availableRecipes.isEmpty() && this.isInBounds(this.selectedRecipe.get())) {
            List<ItemStack> inputs = new ArrayList<>();
            for (int i = 0; i < this.input.size(); i++) {
                inputs.add(this.input.getStack(i));
            }
            RecipeEntry<ArtisanRecipe> recipeEntry = this.availableRecipes.get(this.selectedRecipe.get());

            ItemStack itemStack = recipeEntry.value().craft(new MultipleStackRecipeInput(inputs), this.world.getRegistryManager());
            itemStack.set(DataComponentTypesME.ARTISAN_DATA, new ArtisanDataComponent(player.getUuid()));
            this.xp = recipeEntry.value().xp;

            if (itemStack.get(DataComponentTypes.MAX_DAMAGE) != null){
                int maxDamage = (int) (itemStack.getMaxDamage() + itemStack.getMaxDamage() * 0.25);
                itemStack.set(DataComponentTypes.MAX_DAMAGE, maxDamage);
            }

            if (itemStack.isItemEnabled(this.world.getEnabledFeatures())) {
                this.output.setLastRecipe(recipeEntry);
                this.outputSlot.setStackNoCallbacks(itemStack);
            } else {
                this.outputSlot.setStackNoCallbacks(ItemStack.EMPTY);
            }
        } else {
            this.outputSlot.setStackNoCallbacks(ItemStack.EMPTY);
            this.xp = 0;
        }
        this.sendContentUpdates();
    }

    public ScreenHandlerType<?> getType() {
        return ArtisanScreenHandlers.ARTISAN_SCREEN_HANDLER;
    }

    public void setContentsChangedListener(Runnable contentsChangedListener) {
        this.contentsChangedListener = contentsChangedListener;
    }

    public boolean canInsertIntoSlot(ItemStack stack, Slot slot) {
        return slot.inventory != this.output && super.canInsertIntoSlot(stack, slot);
    }

    public ItemStack quickMove(PlayerEntity player, int slot) {
        this.playerEntity = player;
        ItemStack stack = ItemStack.EMPTY;
        Slot invSlot = this.slots.get(slot);

        if(invSlot.hasStack()) {
            ItemStack originalStack = invSlot.getStack();
            Item item = originalStack.getItem();
            stack = originalStack.copy();
            int playerStart = this.outputSlot.id + 1;
            if (invSlot == this.outputSlot){
                item.onCraft(originalStack, player.getEntityWorld());
                if (!this.insertItem(originalStack, playerStart, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
                invSlot.onQuickTransfer(originalStack, stack);
            } else if(slot < this.input.size()) {
                if(!this.insertItem(originalStack, playerStart, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.insertItem(originalStack, 0, this.input.size(), false)) {
                return ItemStack.EMPTY;
            }
            if (originalStack.isEmpty()) {
                invSlot.setStack(ItemStack.EMPTY);
            } else {
                invSlot.markDirty();
            }

            invSlot.onTakeItem(player, originalStack);
            this.sendContentUpdates();
        }
        return stack;
    }

    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.output.removeStack(0);
        this.dropInventory(player, this.input);
    }
    private void addPlayerInventory(PlayerInventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 36 + j * 18, 84 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(PlayerInventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 36 + i * 18, 142));
        }
    }
}
