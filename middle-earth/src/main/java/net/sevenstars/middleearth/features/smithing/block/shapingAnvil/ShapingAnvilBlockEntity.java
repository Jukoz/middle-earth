package net.sevenstars.middleearth.features.smithing.block.shapingAnvil;

import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;

import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.features.smithing.gui.shapinganvil.ShapingAnvilScreenHandler;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.utils.SmithingTrimPatternsME;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import net.sevenstars.middleearth.features.smithing.recipe.AnvilShapingRecipe;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ShapingAnvilBlockEntity extends BlockEntity implements NamedScreenHandlerFactory, SidedInventory {
    private static final String ID = "shaping_anvil";

    private int outputIndex = 0;
    private int maxOutputIndex = 0;

    public final DefaultedList<ItemStack> inventory =
            DefaultedList.ofSize(1, ItemStack.EMPTY);

    protected final PropertyDelegate propertyDelegate;

    //TODO make work in creative somehow

    public ShapingAnvilBlockEntity(BlockPos pos, BlockState state) {
        this(SmithingBlockEntities.TREATED_ANVIL, pos, state);
    }

    public ShapingAnvilBlockEntity(BlockEntityType type, BlockPos pos, BlockState state) {
        super(type, pos, state);

        this.propertyDelegate = new PropertyDelegate() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> ShapingAnvilBlockEntity.this.outputIndex;
                    case 1 -> ShapingAnvilBlockEntity.this.maxOutputIndex;
                    default -> throw new IllegalStateException("Unexpected value: " + index);
                };
            }
            @Override
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> ShapingAnvilBlockEntity.this.outputIndex = value;
                    case 1 -> ShapingAnvilBlockEntity.this.maxOutputIndex = value;
                }
            }

            @Override
            public int size() {
                return 2;
            }
        };
    }

    public void bonk(ServerWorld world, ItemStack tool) {
        ItemStack input = getStack(0);
        if (input.isEmpty()) {
            strike(world, 1.0f, 2);
            return;
        }

        List<RecipeEntry<AnvilShapingRecipe>> match = findRecipes(world, input);
        if (match.isEmpty() || !canShape(input)) {
            world.playSound(null, pos, SoundEvents.BLOCK_DECORATED_POT_INSERT_FAIL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            return;
        }

        // Only tick keeps the index within the current recipes
        AnvilShapingRecipe recipe = match.get(MathHelper.clamp(outputIndex, 0, match.size() - 1)).value();
        int temperature = 0;
        if(input.get(DataComponentTypesME.TEMPERATURE_DATA) != null) {
            temperature = input.get(DataComponentTypesME.TEMPERATURE_DATA).temperature();
        }
        strike(world, 1.0f - (float) temperature / 1000, Math.max(temperature / 10, 3));

        int minRandProgress = 7;
        int maxRandProgress = 14;
        if(temperature <= 0) {
            minRandProgress = maxRandProgress = 1;
        } else {
            int level = EnchantmentsME.getLevel(world, EnchantmentsME.AULE_BLESSING, tool);
            minRandProgress += level;
            maxRandProgress += 2 * level;
        }

        if (input.getMaxDamage() == 0 && input.getDamage() == 0){
            input.set(DataComponentTypes.MAX_DAMAGE, recipe.getAmount());
            input.setDamage(recipe.getAmount() - (int) (Math.random() * (maxRandProgress - minRandProgress) + minRandProgress));
        } else{
            input.setDamage(input.getDamage() - (int) (Math.random() * (maxRandProgress - minRandProgress) + minRandProgress));
        }

        int minRandTemperature = 10;
        int maxRandTemperature = 18;
        int value = (int) (Math.random() * (maxRandTemperature - minRandTemperature) + minRandTemperature);

        if (temperature - value <= 0){
            input.remove(DataComponentTypesME.TEMPERATURE_DATA);
        } else {
            input.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(temperature - value));
        }

        if (input.getDamage() == 0) finishShaping(world, recipe, input);
    }

    private static List<RecipeEntry<AnvilShapingRecipe>> findRecipes(ServerWorld world, ItemStack input) {
        return world.getRecipeManager().getAllMatches(AnvilShapingRecipe.Type.INSTANCE, new SingleStackRecipeInput(input), world).toList();
    }

    protected boolean canShape(ItemStack input) {
        return true;
    }

    // Null for parts without a trim, from /give for example
    @Nullable
    protected static RegistryKey<ArmorTrimMaterial> getMaterial(ItemStack input) {
        ArmorTrim trim = input.get(DataComponentTypes.TRIM);
        if (trim != null) return trim.material().getKey().orElse(null);

        MetalTypes metal = MetalTypes.fromIngotOrNugget(input);
        return metal == null ? null : metal.getTrimMaterial();
    }

    private void strike(ServerWorld world, float pitch, int sparks) {
        world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 1.5f, pitch);
        world.spawnParticles(ParticleTypeRegistryME.ANVIL_SPARK_PARTICLE, pos.getX() + 0.5f, pos.getY() + 1.0f, pos.getZ() + 0.5f, sparks, 0.0, 0.0, 0.0, 0.0);
    }

    private void finishShaping(ServerWorld world, AnvilShapingRecipe recipe, ItemStack input) {
        int xp = 2;
        if(input.getItem() == ResourceItemsME.ROD || input.getItem() == ResourceItemsME.ARMOR_PLATE) xp = 4;
        if(input.getItem() == ResourceItemsME.LARGE_ROD) xp = 7;
        ExperienceOrbEntity.spawn(world, pos.toCenterPos().add(0, 1, 0), xp);

        ItemStack output = recipe.craft(new SingleStackRecipeInput(input), world.getRegistryManager());

        RegistryKey<ArmorTrimMaterial> material = getMaterial(input);
        if(material != null) {
            output.set(DataComponentTypes.TRIM, SmithingTrimPatternsME.smithingPart(world.getRegistryManager(), material));
        }
        if (input.get(DataComponentTypesME.TEMPERATURE_DATA) != null){
            output.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(input.get(DataComponentTypesME.TEMPERATURE_DATA).temperature()));
        }
        world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
        setStack(0, output);
        update();
    }

    public static void tick(World world, BlockPos blockPos, BlockState blockState, ShapingAnvilBlockEntity entity) {
        ItemStack input = entity.getStack(0);
        List<RecipeEntry<AnvilShapingRecipe>> match = input.isEmpty() ? List.of() : findRecipes((ServerWorld) world, input);
        entity.maxOutputIndex = Math.max(match.size() - 1, 0);
        // An empty anvil keeps the last choice
        if (!match.isEmpty()) entity.outputIndex = Math.min(entity.outputIndex, entity.maxOutputIndex);
        entity.update();
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.inventory, true);
        view.putInt("current-index", this.outputIndex);
        view.putInt("current-max-index", this.maxOutputIndex);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.inventory.clear();
        Inventories.readData(view, this.inventory);
        this.outputIndex = view.getInt("current-index", 0);
        this.maxOutputIndex = view.getInt("current-max-index", 0);
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("screen." + MiddleEarth.MOD_ID + "." + ID);
    }

    @Nullable
    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new ShapingAnvilScreenHandler(syncId, playerInventory, this, this.propertyDelegate);
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup) {
        return createNbt(registryLookup);
    }

    @Override
    public int[] getAvailableSlots(Direction side) {
        int[] slots = new int[inventory.size()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    public void update() {
        markDirty();
        world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_ALL);
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, @Nullable Direction dir) {
        return getStack(0).isEmpty();
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction dir) {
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
        ItemStack result = Inventories.splitStack(inventory, slot, amount);
        if (!result.isEmpty()) {
            update();
        }
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(inventory, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        inventory.set(slot, stack);
        if (stack.getCount() > getMaxCountPerStack()) {
            stack.setCount(getMaxCountPerStack());
        }
        update();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return Inventory.canPlayerUse(this, player);
    }

    @Override
    public void clear() {
        inventory.clear();
    }
}
