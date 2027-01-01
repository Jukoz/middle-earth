package net.sevenstars.middleearth.features.inscription.gui;

import net.sevenstars.middleearth.features.inscription.InscriptionBlocks;
import net.sevenstars.middleearth.features.inscription.InscriptionPhrase;
import net.sevenstars.middleearth.features.inscription.InscriptionScreenHandlers;
import net.sevenstars.middleearth.features.inscription.InscriptionWord;
import net.sevenstars.middleearth.features.inscription.InscriptionWordBank;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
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
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.features.inscription.network.InscriptionEnchantInfoPacket;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.sound.SoundsME;
import net.sevenstars.middleearth.utils.ItemTagsME;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public class InscriptionTableScreenHandler extends ScreenHandler {
    public static final int CONFIRM_BUTTON_ID = 0;

    private final ScreenHandlerContext context;
    private final World world;
    // Server only
    private InscriptionPhrase match;
    public final Inventory input;

    public PlayerEntity player;

    public final List<InscriptionWord> selectedWords = new ArrayList<>();
    private final Property levelCost;

    private static final Identifier EMPTY_SLOT_CHISEL_TEXTURE = MiddleEarth.id("container/slot/chisel");

    public InscriptionTableScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, ScreenHandlerContext.EMPTY);
    }

    public InscriptionTableScreenHandler(int syncId, PlayerInventory playerInventory, final ScreenHandlerContext context) {
        super(InscriptionScreenHandlers.INSCRIPTION_SCREEN_HANDLER, syncId);

        this.player = playerInventory.player;

        this.input = new SimpleInventory(3) {
            @Override
            public void markDirty() {
                super.markDirty();
                InscriptionTableScreenHandler.this.updateInput();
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

    private List<InscriptionWord> getWords(){
        return this.hasAll() ? InscriptionWordBank.wordsFor(this.input.getStack(0).getItem()) : new ArrayList<>();
    }

    private void toggleWord(InscriptionWord word){
        if (!this.selectedWords.remove(word)){
            if (!this.getWords().contains(word)) return;
            if (this.selectedWords.size() == InscriptionPhrase.MAX_WORDS) this.selectedWords.removeLast();

            if (this.selectedWords.isEmpty()){
                world.playSound(null, this.player.getBlockPos(), SoundsME.CHISEL_HIT_FIRST, SoundCategory.BLOCKS, 1.0F, 0.95F + world.random.nextFloat() * 0.1F);
            } else if(this.selectedWords.size() == 1) {
                world.playSound(null, this.player.getBlockPos(), SoundsME.CHISEL_HIT_SECOND, SoundCategory.BLOCKS, 1.0F, 0.95F + world.random.nextFloat() * 0.1F);
            }else if(this.selectedWords.size() == 2) {
                world.playSound(null, this.player.getBlockPos(), SoundsME.CHISEL_HIT_THIRD, SoundCategory.BLOCKS, 1.0F, 0.95F + world.random.nextFloat() * 0.1F);
            }
            this.selectedWords.add(word);
        }
        refreshEnchantment();
    }

    private void refreshEnchantment(){
        if (this.world.isClient()) return;

        this.match = findMatch();
        this.levelCost.set(this.match == null ? 0 : costOf(this.match));

        List<InscriptionWord> words = this.getWords();
        Set<InscriptionWord> usableWords = findUsableWords(words);
        words.sort(Comparator.comparing(word -> !usableWords.contains(word)));

        ServerPlayNetworking.send((ServerPlayerEntity) player, new InscriptionEnchantInfoPacket(
                Optional.ofNullable(this.match).map(InscriptionPhrase::enchantment),
                this.match == null ? 0 : currentLevel(this.match) + 1,
                words, usableWords.size()));
    }

    private InscriptionPhrase findMatch() {
        return this.streamPhrases()
                .filter(phrase -> phrase.words().equals(this.selectedWords))
                .filter(this::canInscribe)
                .findFirst().orElse(null);
    }

    private Set<InscriptionWord> findUsableWords(List<InscriptionWord> words) {
        Set<InscriptionWord> usableWords = new HashSet<>(this.selectedWords);
        this.streamPhrases()
                .filter(phrase -> words.containsAll(phrase.words()))
                .filter(phrase -> isAcceptableItem(phrase.enchantment(), input.getStack(2)))
                .filter(phrase -> this.selectedWords.isEmpty() || phrase.words().getFirst().equals(this.selectedWords.getFirst()))
                .forEach(phrase -> usableWords.addAll(phrase.words()));
        return usableWords;
    }

    private void updateInput() {
        if (!this.hasAll()) {
            this.selectedWords.clear();
        }
        refreshEnchantment();
    }

    private Stream<InscriptionPhrase> streamPhrases() {
        return this.world.getRegistryManager().getOrThrow(DynamicRegistriesME.INSCRIPTION).stream();
    }

    private static boolean isAcceptableItem(RegistryEntry<Enchantment> enchant, ItemStack stack) {
        if (stack.contains(DataComponentTypes.UNBREAKABLE)
                && (enchant.matchesKey(Enchantments.UNBREAKING) || enchant.matchesKey(Enchantments.MENDING))) {
            return false;
        }
        return enchant.value().isAcceptableItem(stack);
    }

    private boolean canInscribe(InscriptionPhrase phrase) {
        ItemStack stack = this.input.getStack(2);
        int level = currentLevel(phrase);
        if (level >= phrase.steps().size() || !this.input.getStack(1).isIn(phrase.steps().get(level).chisel())) return false;
        return level > 0 || (isAcceptableItem(phrase.enchantment(), stack)
                && EnchantmentHelper.isCompatible(stack.getEnchantments().getEnchantments(), phrase.enchantment()));
    }

    private int currentLevel(InscriptionPhrase phrase) {
        return this.input.getStack(2).getEnchantments().getLevel(phrase.enchantment());
    }

    // Each other enchantment on the item costs one more level
    private int costOf(InscriptionPhrase phrase) {
        int others = (int) this.input.getStack(2).getEnchantments().getEnchantments().stream()
                .filter(enchantment -> !enchantment.equals(phrase.enchantment())).count();
        return phrase.steps().get(currentLevel(phrase)).levelCost() + others;
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id == CONFIRM_BUTTON_ID) {
            this.enchantItem();
            return true;
        }
        InscriptionWord[] words = InscriptionWord.values();
        if (id < 1 || id > words.length) return false;
        this.toggleWord(words[id - 1]);
        return true;
    }

    // 0 is confirm, the words come after it
    public static int wordButtonId(InscriptionWord word) {
        return word.ordinal() + 1;
    }

    private void enchantItem(){
        int cost = this.levelCost.get();
        if (this.match == null || !this.hasAll()) return;
        if (!player.isInCreativeMode() && player.experienceLevel < cost) return;

        ItemStack stackCatalyst = this.input.getStack(0);
        ItemStack stackChisel = this.input.getStack(1);
        ItemStack stack = this.input.getStack(2);

        if (!player.isInCreativeMode()) {
            player.addExperienceLevels(-cost);
        }
        stack.addEnchantment(this.match.enchantment(), currentLevel(this.match) + 1);
        world.playSound(null, this.player.getBlockPos(), SoundsME.CHISEL_ENCHANT, SoundCategory.BLOCKS, 1.0F, world.random.nextFloat() * 0.1F + 0.9F);

        if(stackCatalyst.get(DataComponentTypes.MAX_DAMAGE) == null){
            if (stackCatalyst.isOf(Items.LAPIS_LAZULI)) this.input.setStack(0, ItemStack.EMPTY);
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

        refreshEnchantment();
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
