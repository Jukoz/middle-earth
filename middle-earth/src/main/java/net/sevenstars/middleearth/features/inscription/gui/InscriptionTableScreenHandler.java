package net.sevenstars.middleearth.features.inscription.gui;

import net.sevenstars.middleearth.features.inscription.InscriptionBlocks;
import net.sevenstars.middleearth.features.inscription.InscriptionRecipes;
import net.sevenstars.middleearth.features.inscription.InscriptionScreenHandlers;

import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.items.gems.CutGemItem;
import net.sevenstars.middleearth.item.items.gems.RawGemItem;
import net.sevenstars.middleearth.registries.content.gems.GemTypeRegistry;
import net.sevenstars.middleearth.resources.datas.gems.GemType;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.ServerRecipeManager;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.screen.*;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.features.inscription.network.InscriptionEnchantInfoPacket;
import net.sevenstars.middleearth.features.inscription.recipe.InscriptionRecipe;
import net.sevenstars.middleearth.features.inscription.recipe.InscriptionWordBank;
import net.sevenstars.middleearth.sound.SoundsME;
import net.sevenstars.middleearth.utils.ItemTagsME;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class InscriptionTableScreenHandler extends ScreenHandler {
    /** Unaligned catalysts: no words of their own (only the common ones) and gone after one use. */
    private static final Set<Item> SINGLE_USE_CATALYSTS = Set.of(Items.LAPIS_LAZULI, Items.DIAMOND, Items.EMERALD,
            Items.AMETHYST_SHARD, Items.QUARTZ, ResourceItemsME.CITRINE_SHARD, ResourceItemsME.RED_AGATE_SHARD,
            ResourceItemsME.QUARTZ_SHARD);

    private final ScreenHandlerContext context;
    private final World world;
    public List<RecipeEntry<InscriptionRecipe>> outputRecipes;
    public RegistryEntry<Enchantment> enchant;
    public int level;
    public final Inventory input;

    public PlayerEntity player;

    private byte[] availableWords;
    public List<String> selectedWords;
    private final Property levelCost;

    private static final Identifier EMPTY_SLOT_CHISEL_TEXTURE = MiddleEarth.id("container/slot/chisel");

    public InscriptionTableScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, ScreenHandlerContext.EMPTY);
    }

    public InscriptionTableScreenHandler(int syncId, PlayerInventory playerInventory, final ScreenHandlerContext context) {
        super(InscriptionScreenHandlers.INSCRIPTION_SCREEN_HANDLER, syncId);

        this.outputRecipes = new ArrayList<>();
        this.selectedWords = new ArrayList<>();

        this.player = playerInventory.player;

        this.input = new SimpleInventory(3) {
            @Override
            public void markDirty() {
                super.markDirty();
                InscriptionTableScreenHandler.this.updateInput(input);
            }
        };

        this.addSlot(new Slot(this.input, 0, 135, 48) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isIn(ItemTagsME.INSCRIPTION_CATALYSTS) && !this.hasStack();
            }

            @Override
            public int getMaxItemCount() {
                return 1;
            }
        });
        this.addSlot(new Slot(this.input, 1, 225, 48) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isIn(ItemTagsME.EARLY_CHISELS);
            }

            @Override
            public int getMaxItemCount() {
                return 1;
            }

            public Identifier getBackgroundSprite() {
                return EMPTY_SLOT_CHISEL_TEXTURE;
            }
        });

        this.addSlot(new Slot(this.input, 2, 180, 48){
            @Override
            public boolean canInsert(ItemStack stack) {
                return (stack.isIn(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/bow"))) ||
                        stack.isIn(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/crossbow")))
                        || stack.isEnchantable() || stack.hasEnchantments()) && !stack.isOf(Items.BOOK);
            }
        });

        this.context = context;
        this.world = playerInventory.player.getEntityWorld();

        this.levelCost = Property.create();
        this.addProperty(this.levelCost);

        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);
    }

    public int getLevelCost() {
        return this.levelCost.get();
    }

    public int getPlayerLevels(){
        return this.player.experienceLevel;
    }

    public boolean hasGem(){
        return !this.input.getStack(0).isEmpty();
    }

    public boolean hasChisel(){
        return !this.input.getStack(1).isEmpty();
    }

    public boolean hasInput(){
        return !this.input.getStack(2).isEmpty();
    }

    public boolean hasAll(){
        return this.hasGem() && this.hasChisel() && this.hasInput();
    }

    public boolean canUse(PlayerEntity player) {
        return canUse(this.context, player, InscriptionBlocks.INSCRIPTION_TABLE);
    }

    /**
     * The catalyst's own words. Gems carry theirs on their gem type (one cut gem item can hold any gem), every
     * other catalyst in {@link InscriptionWordBank} by item. Both the screen's list (getWords) and the server's
     * (updateWords) must come from here, or the per-word "selectable" flags land on the wrong words.
     */
    private List<String> catalystWords(ItemStack catalyst) {
        RegistryKey<GemType> gem = catalyst.get(DataComponentTypesME.GEM_TYPE);
        if (gem != null) {
            var gemType = GemTypeRegistry.get(this.player.getEntityWorld().getRegistryManager(), gem);
            if (gemType.isPresent()) {
                return gemType.get().inscriptionWords();
            }
        }
        return InscriptionWordBank.wordBank.get(catalyst.getItem());
    }

    public List<String> getWords(){
        ItemStack catalyst = this.input.getStack(0);

        List<String> words = new ArrayList<>();

        if(this.hasAll()){
            words.addAll(catalystWords(catalyst));
            words.addAll(InscriptionWordBank.wordBank.get(null));
        }
        return words;
    }

    public byte[] getAvailableWords() {
        return this.availableWords;
    }

    public void updateAvailableWords(byte[] wordsIndexes) {
        availableWords = wordsIndexes;
    }

    public void updateWords(boolean add, String word, boolean reset){
        boolean foundEnchant = false;
        RegistryEntry<Enchantment> resultEnchant = null;
        int resultLevel = 0;
        int resultMaxLevel = 0;
        int resultLevelCost = 0;

        if (!reset){
            if (add){
                if (this.selectedWords.isEmpty()){
                    world.playSound(null, this.player.getBlockPos(), SoundsME.CHISEL_HIT_FIRST, SoundCategory.BLOCKS, 1.0F, 0.95F + world.random.nextFloat() * 0.1F);
                } else if(this.selectedWords.size() == 1) {
                    world.playSound(null, this.player.getBlockPos(), SoundsME.CHISEL_HIT_SECOND, SoundCategory.BLOCKS, 1.0F, 0.95F + world.random.nextFloat() * 0.1F);
                }else if(this.selectedWords.size() == 2) {
                    world.playSound(null, this.player.getBlockPos(), SoundsME.CHISEL_HIT_THIRD, SoundCategory.BLOCKS, 1.0F, 0.95F + world.random.nextFloat() * 0.1F);
                }
                this.selectedWords.add(word);
            } else {
                this.selectedWords.remove(word);
            }
        }
        if (!this.outputRecipes.isEmpty()){
            for (RecipeEntry<InscriptionRecipe> recipe : this.outputRecipes){
                if (this.selectedWords.size() == 2 && recipe.value().inputWords.size() == 3 && add){
                    if (Objects.equals(this.selectedWords.get(1), recipe.value().inputWords.get(1))
                            && recipe.value().enchant.value().isAcceptableItem(input.getStack(2))
                            && this.selectedWords.get(0).equals(recipe.value().inputWords.get(0))){
                    }
                }
                if (recipe.value().inputWords.equals(this.selectedWords)){
                    if (canEnchant(input.getStack(2), recipe.value().enchant, recipe.value().level)){
                        foundEnchant = true;
                        resultEnchant = recipe.value().enchant;
                        resultLevel = recipe.value().level;
                        resultMaxLevel = recipe.value().enchant.value().getMaxLevel();
                        resultLevelCost = recipe.value().levelCost;
                    }
                }
            }

            List<String> words = new ArrayList<>();
            List<String> allowedWords = new ArrayList<>();
            if(this.hasAll()){
                words.addAll(catalystWords(this.input.getStack(0)));
                words.addAll(InscriptionWordBank.wordBank.get(null));
            }

            availableWords = new byte[words.size() + 1];
            words.add(word);
            ServerRecipeManager serverRecipeManager = (ServerRecipeManager) this.world.getRecipeManager();
            List<RecipeEntry<InscriptionRecipe>> availableRecipes = serverRecipeManager.getAllOfType(InscriptionRecipes.INSCRIPTION_TABLE)
                    .stream().filter((inscriptionRecipeRecipeEntry -> {
                            if(!isAcceptableItem(inscriptionRecipeRecipeEntry.value().enchant, input.getStack(2))) return false;
                            if(selectedWords.isEmpty()) return true;
                            else return inscriptionRecipeRecipeEntry.value().inputWords.getFirst().equals(selectedWords.getFirst());
                    })).toList();

            for(RecipeEntry<InscriptionRecipe> recipe : availableRecipes) {
                List<String> recipeWords = recipe.value().inputWords;
                for(String availableWord : recipeWords) {
                    if(!allowedWords.contains(availableWord)) {
                        allowedWords.add(availableWord);
                    }
                }
            }

            int index = 0;
            for(String wordElement : words) {
                if(allowedWords.contains(wordElement) || selectedWords.contains(wordElement)) {
                    availableWords[index] = 1;
                }
                index++;
            }

            InscriptionEnchantInfoPacket newPacket;
            if (foundEnchant){
                newPacket = new InscriptionEnchantInfoPacket(resultEnchant.value().description().copy().getString(), resultLevel, resultMaxLevel, availableWords);
                this.enchant = resultEnchant;
                this.level = resultLevel;
                calculateCost(resultLevelCost, resultEnchant);
            } else {
                newPacket = new InscriptionEnchantInfoPacket("", 0, 0, availableWords);
                this.enchant = null;
                this.level = 0;
                this.levelCost.set(0);
            }
            ServerPlayNetworking.send((ServerPlayerEntity) player, newPacket);
        }
    }

    private void updateInput(Inventory inventory) {
        ItemStack inputChisel = inventory.getStack(1);
        if (this.hasAll()) {
             if (!this.world.isClient()){
                updateWords(false, "", true);
                ServerRecipeManager serverRecipeManager = (ServerRecipeManager) this.world.getRecipeManager();
                this.outputRecipes = serverRecipeManager.getAllMatches(InscriptionRecipes.INSCRIPTION_TABLE, new SingleStackRecipeInput(inputChisel), this.world).toList();
             }
        } else {
            updateWords(false, "", true);
            this.outputRecipes = new ArrayList<>();
            this.selectedWords = new ArrayList<>();
        }
    }

    private static boolean isAcceptableItem(RegistryEntry<Enchantment> enchant, ItemStack stack) {
        if (stack.contains(DataComponentTypes.UNBREAKABLE)
                && (enchant.matchesKey(Enchantments.UNBREAKING) || enchant.matchesKey(Enchantments.MENDING))) {
            return false;
        }
        return enchant.value().isAcceptableItem(stack);
    }

    private boolean canEnchant(ItemStack stack, RegistryEntry<Enchantment> enchant, int level) {
        boolean acceptableItem = isAcceptableItem(enchant, stack);
        if (acceptableItem && EnchantmentHelper.isCompatible(stack.getEnchantments().getEnchantments(), enchant)){
            return stack.getEnchantments().getLevel(enchant) == level - 1;
        } else {
            if (stack.getEnchantments().getEnchantments().contains(enchant)){
                return stack.getEnchantments().getLevel(enchant) == level - 1;
            } else {
                return false;
            }
        }
    }

    public void enchantItem(){
        ItemStack stackCatalyst = this.input.getStack(0);
        ItemStack stackChisel = this.input.getStack(1);
        ItemStack stack = this.input.getStack(2);

        // Gems have exact charges. A catalyst is only removed when its damage already equals its max before
        // the use (so max+1 uses, and 3 for undamageable ones); a cut gem must last exactly its tier's charges
        // and a raw gem is used up at once (tier 1, like lapis), so on their last charge set damage = max.
        if (stackCatalyst.getItem() instanceof RawGemItem) {
            stackCatalyst.set(DataComponentTypes.MAX_DAMAGE, 1);
            stackCatalyst.set(DataComponentTypes.DAMAGE, 1);
        } else if (stackCatalyst.getItem() instanceof CutGemItem && stackCatalyst.getDamage() + 1 >= stackCatalyst.getMaxDamage()) {
            stackCatalyst.setDamage(stackCatalyst.getMaxDamage());
        }

        if(stackCatalyst.get(DataComponentTypes.MAX_DAMAGE) == null){
            if (SINGLE_USE_CATALYSTS.contains(stackCatalyst.getItem())) this.input.setStack(0, ItemStack.EMPTY);
            stackCatalyst.set(DataComponentTypes.MAX_DAMAGE, 2);
            stackCatalyst.setDamage(stackCatalyst.getDamage() + 1);
        } else {
            if (stackCatalyst.getDamage() == stackCatalyst.getMaxDamage()){
                this.input.setStack(0, ItemStack.EMPTY);
            } else {
                stackCatalyst.setDamage(stackCatalyst.getDamage() + 1);
            }
        }

        if ((stackChisel.getDamage() == stackChisel.getMaxDamage()) && !stackChisel.isOf(ToolItemsME.MITHRIL_CHISEL)){
            this.input.setStack(1, ItemStack.EMPTY);
        } else {
            stackChisel.setDamage(stackChisel.getDamage() + 1);
        }

        if (this.enchant != null && this.level != 0){
            if (!player.isInCreativeMode()) {
                player.addExperienceLevels(-this.levelCost.get());
            }
            this.levelCost.set(0);

            stack.addEnchantment(this.enchant, this.level);
            world.playSound(null, this.player.getBlockPos(), SoundsME.CHISEL_ENCHANT, SoundCategory.BLOCKS, 1.0F, world.random.nextFloat() * 0.1F + 0.9F);
        }

        updateWords(false, "", true);
    }

    public void calculateCost(int levelCost, RegistryEntry<Enchantment> enchant) {
        ItemStack itemStack = this.input.getStack(2);
        int k = 0;

        if (!itemStack.isEmpty()){
            ItemEnchantmentsComponent.Builder builder = new ItemEnchantmentsComponent.Builder(EnchantmentHelper.getEnchantments(itemStack));

            for (RegistryEntry<Enchantment> enchantEntry : builder.getEnchantments()) {
                if (enchantEntry != enchant) {
                    k++;
                }
            }
            int cost = levelCost + k;
            // Cut gems: -1 per level above 1 (T1/T2/T3 = levels 1/3/5), never below 1 (raw gems count as level 1).
            if (this.input.getStack(0).getItem() instanceof CutGemItem cutGem && cost > 0) {
                cost = Math.max(1, cost - (cutGem.getCut().level() - 1));
            }
            this.levelCost.set(cost);
        }
    }

    public ScreenHandlerType<?> getType() {
        return InscriptionScreenHandlers.INSCRIPTION_SCREEN_HANDLER;
    }

    public ItemStack quickMove(PlayerEntity player, int slot) {
        ItemStack stack = ItemStack.EMPTY;
        Slot invSlot = this.slots.get(slot);

        if(invSlot.hasStack()) {
            ItemStack originalStack = invSlot.getStack();
            Item item = originalStack.getItem();
            stack = originalStack.copy();
            if(slot < this.input.size()) {
                if(!this.insertItem(originalStack, this.input.size(), this.slots.size(), true)) {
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
        this.dropInventory(player, this.input);
    }

    private void addPlayerInventory(PlayerInventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 108 + j * 18, 102 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(PlayerInventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 108 + i * 18, 160));
        }
    }
}
