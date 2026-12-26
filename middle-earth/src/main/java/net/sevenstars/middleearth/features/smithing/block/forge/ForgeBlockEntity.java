package net.sevenstars.middleearth.features.smithing.block.forge;

import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.features.smithing.SmithingRecipes;

import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.common.recipe.MultipleStackRecipeInput;

import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.recipe.ServerRecipeManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlock;
import net.sevenstars.middleearth.features.smithing.datagen.HotMetalsModel;
import net.sevenstars.middleearth.features.smithing.gui.forge.ForgeAlloyingScreenHandler;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.utils.SmithingTrimPatternsME;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ForgeBlockEntity extends BlockEntity implements NamedScreenHandlerFactory, SidedInventory {
    private static final String ID = "forge";
    public static final int MAX_PROGRESS = 1200;
    public static final int MAX_STORAGE = 2304;
    public static final int MAX_BOOST_TIME = 10;
    public static final int FUEL_SLOT = 0;
    public static final int OUTPUT_SLOT = 5;
    private final DefaultedList<ItemStack> inventory =
            DefaultedList.ofSize(6, ItemStack.EMPTY);
    protected final PropertyDelegate propertyDelegate;
    private int progress = 0;
    private int boostTime = 0;
    private int fuelTime = 0;
    private int maxFuelTime = 0;
    private int mode = 0;
    private int storage = 0;

    private final ServerRecipeManager.MatchGetter<MultipleStackRecipeInput, ? extends AlloyingRecipe> matchGetter;

    private MetalTypes currentMetal = MetalTypes.EMPTY;

    //TODO melting smithing parts
    //TODO convert metals to registry, enum constant datagen if no registry
    //TODO custom metal trim data component with palette

    public ForgeBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.FORGE, pos, state);
        this.propertyDelegate = new PropertyDelegate() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> ForgeBlockEntity.this.progress;
                    case 1 -> ForgeBlockEntity.this.fuelTime;
                    case 2 -> ForgeBlockEntity.this.maxFuelTime;
                    case 3 -> ForgeBlockEntity.this.mode;
                    case 4 -> ForgeBlockEntity.this.storage;
                    case 5 -> ForgeBlockEntity.this.currentMetal.getId();
                    default -> throw new IllegalStateException("Unexpected value: " + index);
                };
            }

            @Override
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> ForgeBlockEntity.this.progress = value;
                    case 1 -> ForgeBlockEntity.this.fuelTime = value;
                    case 2 -> ForgeBlockEntity.this.maxFuelTime = value;
                    case 3 -> ForgeBlockEntity.this.mode = value;
                    case 4 -> ForgeBlockEntity.this.storage = value;
                }
            }

            @Override
            public int size() {
                return 6;
            }
        };

        this.matchGetter = ServerRecipeManager.createCachedMatchGetter(SmithingRecipes.FORGE);
    }

    public ItemStack getRenderStack(ForgeBlockEntity entity) {
        if (this.currentMetal != MetalTypes.EMPTY){
            return entity.currentMetal.getIngot().getDefaultStack();
        } else {
            return ItemStack.EMPTY;
        }
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("screen." + MiddleEarth.MOD_ID + "." + ID);
    }

    @Nullable
    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new ForgeAlloyingScreenHandler(syncId, playerInventory, this, this.propertyDelegate);
    }

    public int hasBellows(World world, BlockPos pos, BlockState state){
        Direction direction = state.get(Properties.HORIZONTAL_FACING);
        BlockPos pos1 = pos.offset(direction.rotateYClockwise());
        BlockPos pos2 = pos.offset(direction.rotateYClockwise().getOpposite());

        Direction directionForge = state.get(ForgeBlock.FACING);

        if(world.getBlockState(pos1).isOf(SmithingBlocks.BELLOWS) && world.getBlockState(pos2).isOf(SmithingBlocks.BELLOWS)){
            Direction direction1 = world.getBlockState(pos1).get(BellowsBlock.FACING);
            Direction direction2 = world.getBlockState(pos2).get(BellowsBlock.FACING);
            switch (directionForge){
                case NORTH -> {
                    if (direction1 == Direction.WEST && direction2 == Direction.EAST){
                        return 1;
                    }
                }
                case SOUTH ->{
                    if (direction1 == Direction.EAST && direction2 == Direction.WEST){
                        return 1;
                    }
                }
                case EAST ->{
                    if (direction1 == Direction.NORTH && direction2 == Direction.SOUTH){
                        return 1;
                    }
                }
                case WEST ->{
                    if (direction1 == Direction.SOUTH && direction2 == Direction.NORTH){
                        return 1;
                    }
                }
                default -> throw new IllegalArgumentException("Unexpected value: " + directionForge);
            }
        }

        return 0;
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.inventory, true);
        view.putInt(ID + ".progress", this.progress);
        view.putInt(ID + ".boost-time", this.boostTime);
        view.putInt(ID + ".fuel-time", this.fuelTime);
        view.putInt(ID + ".max-fuel-time", this.maxFuelTime);
        view.putInt(ID + ".mode", this.mode);
        view.putInt(ID + ".storage", this.storage);
        view.putString(ID + ".current-metal", this.currentMetal.getName());
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.inventory.clear();
        Inventories.readData(view, this.inventory);
        this.progress = view.getInt(ID + ".progress", 0);
        this.boostTime = view.getInt(ID + ".boost-time", 0);
        this.fuelTime = view.getInt(ID + ".fuel-time", 0);
        this.maxFuelTime = view.getInt(ID + ".max-fuel-time", 0);
        this.mode = view.getInt(ID + ".mode", 0);
        this.storage = view.getInt(ID + ".storage", 0);
        this.currentMetal = MetalTypes.fromValue(view.getString(ID + ".current-metal", "bronze").toLowerCase(Locale.ROOT));
        if (this.currentMetal == MetalTypes.EMPTY) this.storage = 0;
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        super.onBlockReplaced(pos, oldState);
        if (this.world == null || oldState.get(ForgeBlock.PART) != ForgePart.BOTTOM || this.currentMetal == MetalTypes.EMPTY) return;

        dropMetal(pos, this.currentMetal.getIngot(), this.storage / 144);
        // Netherite has no nugget
        if (this.currentMetal.getNugget() != null) {
            dropMetal(pos, this.currentMetal.getNugget(), this.storage % 144 / 16);
        }
    }

    private void dropMetal(BlockPos pos, Item item, int count) {
        if (count <= 0) return;
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(1000));
        ItemScatterer.spawn(this.world, pos.getX(), pos.getY(), pos.getZ(), stack);
    }

    public void update() {
        markDirty();
        world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_ALL);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup) {
        return createNbt(registryLookup);
    }

    public void setInventory(DefaultedList<ItemStack> inventory) {
        for (int i = 0; i < inventory.size(); i++) {
            this.inventory.set(i, inventory.get(i));
        }
    }

    protected boolean isFuel(ItemStack stack) {
        return this.world.getFuelRegistry().isFuel(stack);
    }

    @Override
    public int[] getAvailableSlots(Direction side) {
        int[] slots = new int[inventory.size()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, @Nullable Direction dir) {
        if (this.world.getBlockState(this.pos).get(ForgeBlock.PART) == ForgePart.TOP) return false;

        if (mode == 0 && dir != null) return false;
        if (slot == OUTPUT_SLOT) return false;

        if (slot == FUEL_SLOT) {
            return isFuel(stack);
        }
        return true;
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        if (this.world.getBlockState(this.pos).get(ForgeBlock.PART) == ForgePart.TOP) return false;

        if (dir == Direction.DOWN && slot < 5) return false;

        return true;
    }

    @Override
    public int size() {
        return inventory.size();
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < size(); i++) {
            ItemStack itemStack = getStack(i);
            if (!itemStack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        return inventory.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        return Inventories.splitStack(this.inventory, slot, amount);
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(inventory, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        this.inventory.set(slot, stack);
        if (stack.getCount() > getMaxCountPerStack()) {
            stack.setCount(getMaxCountPerStack());
        }
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return Inventory.canPlayerUse(this, player);
    }

    @Override
    public void clear() {
        this.inventory.clear();
    }

    public void bellowsBoost() {
        this.boostTime = MAX_BOOST_TIME;
        update();
    }

    public void switchMode() {
        if (mode == 1){
            mode = 0;
        } else if (mode == 0) {
            mode = 1;
        }
        update();
    }

    public void outputItemStack(ForgeOutput output) {
        ItemStack slot = getStack(OUTPUT_SLOT);
        if (slot.getMaxCount() <= slot.getCount()) return;
        // A late extract click can arrive after the forge has emptied
        if (currentMetal == MetalTypes.EMPTY) {
            playFailedExtractSound(world, pos);
            return;
        }

        ItemStack result = createOutput(output);
        // Only the trim has to match, temperatures may differ
        boolean fits = slot.isEmpty() || (slot.isOf(result.getItem())
                && Objects.equals(slot.get(DataComponentTypes.TRIM), result.get(DataComponentTypes.TRIM)));
        if (result.isEmpty() || !fits || output.getCost() > storage) {
            playFailedExtractSound(world, pos);
            return;
        }

        result.setCount(slot.getCount() + 1);
        storage -= output.getCost();
        if (storage == 0) {
            currentMetal = MetalTypes.EMPTY;
        }
        setStack(OUTPUT_SLOT, result);
        playExtractSound(world, pos);
        update();
    }

    private ItemStack createOutput(ForgeOutput output) {
        boolean chicken = currentMetal == MetalTypes.CHICKEN_NUGGY;
        Item item = switch (output) {
            case NUGGET -> currentMetal.getNugget();
            case INGOT -> currentMetal.getIngot();
            case ROD -> chicken ? ResourceItemsME.CERATOPSIAN_NUGGET : ResourceItemsME.ROD;
            case ARMOR_PLATE -> chicken ? ResourceItemsME.THYREOPHORAN_NUGGET : ResourceItemsME.ARMOR_PLATE;
            case LARGE_ROD -> chicken ? ResourceItemsME.SAUROPOD_NUGGET : ResourceItemsME.LARGE_ROD;
        };
        // Netherite has no nugget
        if (item == null) return ItemStack.EMPTY;

        ItemStack stack = new ItemStack(item);
        stack.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(100));
        if (chicken) {
            stack.set(DataComponentTypes.FOOD, switch (output) {
                case NUGGET -> new FoodComponent(1, 0.5f, false);
                case INGOT -> new FoodComponent(7, 0.8f, false);
                case ROD, ARMOR_PLATE -> new FoodComponent(10, 0.8f, false);
                case LARGE_ROD -> new FoodComponent(14, 0.85f, false);
            });
            stack.set(DataComponentTypes.CONSUMABLE, ConsumableComponents.FOOD);
        } else if (output != ForgeOutput.NUGGET && output != ForgeOutput.INGOT) {
            stack.set(DataComponentTypes.TRIM, SmithingTrimPatternsME.smithingPart(world.getRegistryManager(), currentMetal.getTrimMaterial()));
        }
        return stack;
    }

    private static void playExtractSound(World world, BlockPos pos){
        world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1.0f, 1.0f);
    }

    private static void playFailedExtractSound(World world, BlockPos pos){
        world.playSound(null, pos, SoundEvents.BLOCK_DECORATED_POT_INSERT_FAIL, SoundCategory.BLOCKS, 1.0f, 1.0f);
    }

    public static void tick(ServerWorld world, BlockPos blockPos, BlockState blockState, ForgeBlockEntity entity) {
        if (blockState.get(ForgeBlock.PART) == ForgePart.TOP) return;

        entity.fuelTime = Math.max(0, entity.fuelTime - 1);
        entity.boostTime = Math.max(0, entity.boostTime - 1);

        boolean progress = false;

        entity.update();

        if(entity.mode == 1) { // Alloying mode
            if(hasAlloyingRecipe(entity, world)) {
                if(entity.hasFuel(entity)) {
                    int progressValue = 1;
                    if(entity.boostTime > 0) {
                        progressValue = 8;
                    }
                    entity.progress += progressValue;
                    progress = true;
                    entity.update();
                    if(entity.progress >= MAX_PROGRESS) {
                        craftItem(entity, world);
                        entity.progress = 0;
                        entity.update();
                    }
                }
            }
        } else { // Heating mode
            dropExtraItems(entity);
            if(hasHeatingRecipe(entity)) {
                if(entity.hasFuel(entity)) {
                    int progressValue = 2;
                    if(entity.boostTime > 0) {
                        progressValue = 16;
                    }
                    entity.progress += progressValue;
                    progress = true;
                    entity.update();
                    if(entity.progress >= MAX_PROGRESS) {
                        for (int i = 1; i <= 4; i++) {
                            entity.getStack(i).set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(100));
                        }
                        entity.progress = 0;
                        entity.update();
                    }
                }
            }
        }

        if (!progress){
            entity.progress = Math.max(entity.progress - 2, 0);
            entity.update();
        }
        boolean isCooking = entity.fuelTime > 0;

        blockState = blockState.with(AbstractFurnaceBlock.LIT, isCooking);
        BlockState blockStateUp = blockState.with(AbstractFurnaceBlock.LIT, isCooking).with(ForgeBlock.PART, ForgePart.TOP);
        world.setBlockState(blockPos, blockState, Block.NOTIFY_ALL);
        world.setBlockState(blockPos.up(), blockStateUp, Block.NOTIFY_ALL);
    }

    private static void craftItem(ForgeBlockEntity entity, ServerWorld world) {
        SimpleInventory inventory1 = new SimpleInventory(entity.size());
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < entity.size(); i++) {
            inventory1.setStack(i, entity.getStack(i));
            if(i != FUEL_SLOT && i != OUTPUT_SLOT) inputs.add(entity.getStack(i));
        }

        RecipeEntry<? extends AlloyingRecipe> match = entity.matchGetter.getFirstMatch(
                new MultipleStackRecipeInput(inputs), world).orElse(null);

        if(match == null) throw new RuntimeException("Somehow... you crafted an item without recipe?!");

        ExperienceOrbEntity.spawn(world, entity.getPos().toCenterPos().add(0, 1, 0), match.value().getXp());

        for (int i = 1; i <= 4; i++) {
            entity.removeStack(i, 1);
        }
        entity.storage = entity.storage + match.value().amount;
        entity.currentMetal = MetalTypes.fromValue(match.value().output);
        entity.update();
    }

    private static boolean hasAlloyingRecipe(ForgeBlockEntity entity, ServerWorld world) {
        SimpleInventory inventory1 = new SimpleInventory(entity.size());
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < entity.size(); i++) {
            inventory1.setStack(i, entity.getStack(i));
            if(i != FUEL_SLOT && i != OUTPUT_SLOT) inputs.add(entity.getStack(i));
        }
        if(inputs.isEmpty()) return false;

        RecipeEntry<? extends AlloyingRecipe> match = entity.matchGetter.getFirstMatch(
                new MultipleStackRecipeInput(inputs), world).orElse(null);

        if(match == null) return false;

        return canInsertLiquid(entity.storage, entity.currentMetal, match);
    }

    private static void dropExtraItems(ForgeBlockEntity entity) {
    {
        if(entity.getWorld() == null) return;
        for (int i = 0; i < entity.size(); i++)
            if (i != FUEL_SLOT) {
                ItemStack itemStack = entity.getStack(i);
                if (!itemStack.isEmpty() && itemStack.getCount() > 1) {
                    int difference = itemStack.getCount() - 1;
                    if(i == OUTPUT_SLOT){
                        difference = itemStack.getCount();
                    }

                    ItemStack extraStack = itemStack.copy();
                    extraStack.setCount(difference);

                    ItemEntity itemEntity = new ItemEntity(entity.getWorld(),
                            entity.getPos().getX() + 0.5f,
                            entity.getPos().getY() + 1.5f,
                            entity.getPos().getZ() + 0.5f, extraStack);
                    itemEntity.setToDefaultPickupDelay();
                    float f = (float) (Math.random() * 0.15f);
                    float g = (float) (Math.random() * 0.15f);
                    itemEntity.setVelocity(f, 0.25f, g);
                    entity.getWorld().spawnEntity(itemEntity);

                    itemStack.setCount(1);
                    if(i == OUTPUT_SLOT){
                        itemStack.setCount(0);
                    }
                }
            }
        }
    }

    private static boolean hasHeatingRecipe(ForgeBlockEntity entity) {
        List<ItemStack> inputs = new ArrayList<>();
        boolean hasColdItem = false;
        for (int i = 0; i < entity.size(); i++) {
            if(i != FUEL_SLOT && i != OUTPUT_SLOT) {
                Item item = entity.getStack(i).getItem();
                if (entity.getStack(i).isEmpty()){
                    hasColdItem = true;
                } else if(!HotMetalsModel.nuggets.contains(item) && !HotMetalsModel.ingots.contains(item) && !HotMetalsModel.items.contains(item)) {
                    return false; // One of the items cannot be heated
                } else {
                    TemperatureDataComponent temperatureComponent = entity.getStack(i).get(DataComponentTypesME.TEMPERATURE_DATA);
                    if(temperatureComponent == null || temperatureComponent.temperature() < 100) {
                        hasColdItem = true;
                        inputs.add(entity.getStack(i));
                    }
                }
            }
        }
        if(inputs.isEmpty()) return false;
        else return hasColdItem;
    }

    private boolean hasFuel(ForgeBlockEntity entity) {

        SimpleInventory inventory1 = new SimpleInventory(entity.size());
        for (int i = 0; i < entity.size(); i++) {
            inventory1.setStack(i, entity.getStack(i));
        }

        ItemStack fuelStack = inventory1.getStack(FUEL_SLOT);
        if(this.fuelTime > 0) return true;
        else {
            if(isFuel(fuelStack)) {
                getFuel(entity, fuelStack);
                return true;
            } else return false;
        }
    }

    private void getFuel(ForgeBlockEntity entity, ItemStack fuelStack) {
        fuelTime = Math.round((float) this.world.getFuelRegistry().getFuelTicks(fuelStack) / 16);
        maxFuelTime = fuelTime;
        if(fuelStack.isOf(Items.LAVA_BUCKET)) {
            entity.removeStack(FUEL_SLOT);
            entity.setStack(FUEL_SLOT, Items.BUCKET.getDefaultStack());
        }
        else entity.getStack(FUEL_SLOT).decrement(1);
    }

    private static boolean canInsertLiquid(int storage, MetalTypes currentMetal, RecipeEntry<? extends AlloyingRecipe> match) {
        MetalTypes metal = MetalTypes.fromValue(match.value().output);
        if((storage + match.value().amount) <= MAX_STORAGE){
            if(metal == currentMetal){
                return true;
            } else return currentMetal == MetalTypes.EMPTY;
        } else {
            return false;
        }
    }
}
