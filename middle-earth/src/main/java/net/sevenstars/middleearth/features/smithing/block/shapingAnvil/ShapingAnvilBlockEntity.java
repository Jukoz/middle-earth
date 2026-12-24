package net.sevenstars.middleearth.features.smithing.block.shapingAnvil;

import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.item.equipment.trim.ArmorTrimPattern;
import net.minecraft.recipe.ServerRecipeManager;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.features.smithing.gui.shapinganvil.ShapingAnvilScreenHandler;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.features.smithing.item.ShapingProgressComponent;
import net.sevenstars.middleearth.features.smithing.metal.SmithingMetal;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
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
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import net.sevenstars.middleearth.features.smithing.heat.Cooling;

public class ShapingAnvilBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<Object>, SidedInventory {
    private static final String ID = "shaping_anvil";

    public int outputIndex = 0;
    public int maxOutputIndex = 0;

    public final DefaultedList<ItemStack> inventory =
            DefaultedList.ofSize(1, ItemStack.EMPTY);

    protected final PropertyDelegate propertyDelegate;

    //TODO make work in creative somehow

    public ShapingAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.TREATED_ANVIL, pos, state);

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

    public static void updateIndex(int index, Vec3d coords, ServerPlayerEntity player){
        BlockPos pos = new BlockPos((int) coords.getX(), (int) coords.getY(), (int) coords.getZ());
        BlockEntity shapingAnvilBlockEntity = player.getEntityWorld().getBlockEntity(pos);

        if(shapingAnvilBlockEntity instanceof ShapingAnvilBlockEntity entity){
            if(index >= 0) {
                List<RecipeEntry<AnvilShapingRecipe>> shapes = entity.shapes(player.getEntityWorld());
                if (index < shapes.size()) {
                    entity.choose(player.getEntityWorld(), shapes.get(index).id().getValue());
                } else {
                    entity.outputIndex = index;
                    entity.update();
                }
            }
        }
    }

    public ItemStack getRenderStack(ShapingAnvilBlockEntity entity) {
        return entity.getStack(0);
    }

    /** The player striking right now, for hints; set by the anvil block around a strike. */
    public @Nullable PlayerEntity striker;
    /** The shape picked for the pieces on the anvil (an anvil_shaping recipe), until the first strike locks it in. */
    private @Nullable Identifier chosen;

    public void bonk(ShapingAnvilBlockEntity entity, ServerWorld world, ItemStack tool){
        ItemStack input = entity.getStack(0);
        if (input.isEmpty()) return;
        TemperatureDataComponent heat = input.get(DataComponentTypesME.TEMPERATURE_DATA);
        int temperature = heat == null ? 0 : heat.temperature();
        SmithingMetal metal = SmithingMetal.of(world.getRegistryManager(), input);
        ShapingProgressComponent progress = input.isOf(ResourceItemsME.UNFINISHED_PIECE) ? input.get(DataComponentTypesME.SHAPING_PROGRESS) : null;
        AnvilShapingRecipe recipe = progress == null ? entity.chosenRecipe(world) : null;
        if (progress == null && recipe == null) {
            ring(world, matches(world, input).isEmpty() ? null : Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.choose_shape",
                Text.keybind("key." + MiddleEarth.MOD_ID + ".action_wheel")));
            return;
        }
        if (progress != null && progress.done() >= progress.needed()) {
            ring(world, Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.quench"));
            return;
        }
        // soft metals give cold; a cold hard piece just rings
        if (temperature <= 0 && (metal == null || !metal.soft())) {
            ring(world, Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.needs_heat"));
            return;
        }
        world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 1.5f, 1.0f - (float) temperature / 1000);

        // cold soft metal moves at a bit over half the hot pace
        RegistryEntry<Enchantment> aule = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOptional(EnchantmentsME.AULE_BLESSING).orElse(null);
        int blessing = aule != null && tool.getEnchantments().getEnchantments().contains(aule) ? EnchantmentHelper.getLevel(aule, tool) : 0;
        float glow = (float) Math.exp(-temperature / 30.0);
        int strike = temperature > 0 ? roll(world, HOT_MIN, HOT_MAX, blessing) : roll(world, COLD_MIN, COLD_MAX, blessing);
        if (temperature > 0) {
            // heat-scaled: x1.28 at 120, x1 near 30, about half when barely warm
            strike = Math.max(1, Math.round(strike * (1.3F - 0.9F * glow)));
            // soft metal never works slower hot than cold
            if (metal != null && metal.soft()) strike = Math.max(strike, roll(world, COLD_MIN, COLD_MAX, blessing));
        }
        world.spawnParticles(ParticleTypeRegistryME.ANVIL_SPARK_PARTICLE, pos.getX() + 0.5f, pos.getY() + 1.0f, pos.getZ() + 0.5f, Math.min(Math.max(temperature / 10, 3), 6), 0.0, 0.0, 0.0, 0.0);

        ItemStack piece = input;
        if (progress == null) {
            // the first strike turns everything on the anvil into one unfinished piece of the chosen shape
            piece = unfinished(world, input, metal, recipe);
            progress = piece.get(DataComponentTypesME.SHAPING_PROGRESS);
        }
        progress = progress.struck(strike);

        if (heat != null) {
            // a hot piece loses little per strike, a cooling one a lot: 6 at white heat, 22 near cold
            int cooled = temperature - Math.round(6 + 16 * glow);
            if (cooled <= 0) piece.remove(DataComponentTypesME.TEMPERATURE_DATA);
            else piece.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(cooled));
        }

        if (progress.done() < progress.needed() || needsQuench(metal, progress.target())) {
            if (progress.done() >= progress.needed()) {
                // shaped, but a hard part is only finished by quenching
                progress = new ShapingProgressComponent(progress.target(), progress.needed(), progress.needed());
                world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 1.0f, 1.2f);
                if (entity.striker != null) {
                    entity.striker.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.quench"), true);
                }
            }
            piece.set(DataComponentTypesME.SHAPING_PROGRESS, progress);
            entity.setStack(0, piece);
            return;
        }

        ExperienceOrbEntity.spawn(world, entity.getPos().toCenterPos().add(0, 1, 0), Math.max(2, progress.needed() / 25));
        ItemStack output = progress.target().copy();
        TemperatureDataComponent outHeat = piece.get(DataComponentTypesME.TEMPERATURE_DATA);
        if (outHeat != null && RefineryTongsItem.heatable(output)) output.set(DataComponentTypesME.TEMPERATURE_DATA, outHeat);
        world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
        entity.setStack(0, output);
    }

    private static final int HOT_MIN = 7, HOT_MAX = 14, COLD_MIN = 4, COLD_MAX = 8;

    // a strike's progress in [min, max], Aule's Blessing adding its level to the low end and twice it to the high
    private static int roll(ServerWorld world, int min, int max, int blessing) {
        min += blessing;
        max += 2 * blessing;
        return min + world.random.nextInt(max - min + 1);
    }
    public static final int MAX_COLD_STACK = 3;

    private void ring(ServerWorld world, @Nullable Text hint) {
        world.spawnParticles(ParticleTypeRegistryME.ANVIL_SPARK_PARTICLE, pos.getX() + 0.5f, pos.getY() + 1.0f, pos.getZ() + 0.5f, 2, 0.0, 0.0, 0.0, 0.0);
        world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 1.5f, 1.0f);
        if (hint != null && striker != null) striker.sendMessage(hint, true);
    }

    /** The pieces on the anvil as one unfinished piece: the metal's colour, their heat, and what it will become. */
    private static ItemStack unfinished(ServerWorld world, ItemStack input, @Nullable SmithingMetal metal, AnvilShapingRecipe recipe) {
        ItemStack target = recipe.craft(new SingleStackRecipeInput(input), world.getRegistryManager());
        ArmorTrim trim = input.get(DataComponentTypes.TRIM);
        if (trim == null) {
            Identifier material = metal != null ? metal.trimMaterial() : legacyTrimMaterial(input);
            trim = material == null ? null : trim(world, material).orElse(null);
        }
        // ingots and nuggets hammered from raw are plain metal items; stock and parts carry their metal as a trim
        if (trim != null && !(metal != null && metal.isMetalItem(target.getItem()))) {
            target.set(DataComponentTypes.TRIM, trim);
        }
        ItemStack piece = new ItemStack(ResourceItemsME.UNFINISHED_PIECE);
        if (trim != null) piece.set(DataComponentTypes.TRIM, trim);
        TemperatureDataComponent heat = input.get(DataComponentTypesME.TEMPERATURE_DATA);
        if (heat != null) piece.set(DataComponentTypesME.TEMPERATURE_DATA, heat);
        piece.set(DataComponentTypesME.SHAPING_PROGRESS, new ShapingProgressComponent(target, 0, recipe.getAmount()));
        return piece;
    }

    /** The shapes the pieces on the anvil can become, exactly as many as are stacked; none once shaping has begun. */
    public List<RecipeEntry<AnvilShapingRecipe>> shapes(ServerWorld world) {
        ItemStack input = getStack(0);
        return input.isOf(ResourceItemsME.UNFINISHED_PIECE) ? List.of() : matches(world, input);
    }

    /**
     * Every shape the pieces on the anvil are the right material for, whatever their count; {@link #shapes} is the subset
     * their exact count can make. None once shaping has begun.
     */
    public List<RecipeEntry<AnvilShapingRecipe>> allShapes(ServerWorld world) {
        ItemStack input = getStack(0);
        if (input.isEmpty() || input.isOf(ResourceItemsME.UNFINISHED_PIECE)) return List.of();
        return world.getRecipeManager().getAllOfType(AnvilShapingRecipe.Type.INSTANCE).stream()
            .filter(entry -> entry.value().getIngredient().test(input)).toList();
    }

    /** What the pieces on the anvil would become by this recipe, in their metal. */
    public ItemStack preview(ServerWorld world, AnvilShapingRecipe recipe) {
        ItemStack input = getStack(0);
        if (input.isEmpty()) return ItemStack.EMPTY;
        ShapingProgressComponent shaped = unfinished(world, input, SmithingMetal.of(world.getRegistryManager(), input), recipe)
            .get(DataComponentTypesME.SHAPING_PROGRESS);
        return shaped == null ? ItemStack.EMPTY : shaped.target();
    }

    public @Nullable AnvilShapingRecipe chosenRecipe(ServerWorld world) {
        if (chosen == null) return null;
        for (RecipeEntry<AnvilShapingRecipe> entry : shapes(world)) {
            if (entry.id().getValue().equals(chosen)) return entry.value();
        }
        return null;
    }

    public @Nullable Identifier chosen() {
        return chosen;
    }

    /** Picks a shape for the pieces on the anvil; false when they can't become it. */
    public boolean choose(ServerWorld world, Identifier recipe) {
        List<RecipeEntry<AnvilShapingRecipe>> shapes = shapes(world);
        for (int i = 0; i < shapes.size(); i++) {
            if (shapes.get(i).id().getValue().equals(recipe)) {
                chosen = recipe;
                outputIndex = i;
                update();
                return true;
            }
        }
        return false;
    }

    public static boolean workable(World world, ItemStack piece) {
        if (RefineryTongsItem.isHot(piece)) return true;
        SmithingMetal metal = SmithingMetal.of(world.getRegistryManager(), piece);
        return metal != null && metal.soft();
    }

    /** Hard-metal parts are finished by quenching; stock, plain metal and soft metals finish on the anvil. */
    public static boolean needsQuench(@Nullable SmithingMetal metal, ItemStack target) {
        return metal != null && !metal.soft() && !metal.isMetalItem(target.getItem())
            && !target.isOf(ResourceItemsME.ROD) && !target.isOf(ResourceItemsME.LARGE_ROD) && !target.isOf(ResourceItemsME.ARMOR_PLATE);
    }

    /** Nothing struck yet and no shape picked, though the pieces could take one. */
    public boolean needsShape(ServerWorld world) {
        return chosen == null && !shapes(world).isEmpty();
    }

    public static boolean hasShape(World world, ItemStack stack) {
        return !matches(world, stack).isEmpty();
    }

    private static List<RecipeEntry<AnvilShapingRecipe>> matches(World world, ItemStack input) {
        if (input.isEmpty()) return List.of();
        return ((ServerRecipeManager) world.getRecipeManager())
            .getAllMatches(AnvilShapingRecipe.Type.INSTANCE, new SingleStackRecipeInput(input), world).toList();
    }

    private static @Nullable Identifier legacyTrimMaterial(ItemStack input) {
        MetalTypes metal = null;
        if (input.isIn(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "ingot_shaping")))) {
            metal = MetalTypes.getMetalByIngot(input.getItem());
        } else if (input.isIn(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "nugget_shaping")))) {
            metal = MetalTypes.getMetalByNugget(input.getItem());
        }
        if (metal == null || metal == MetalTypes.EMPTY) return null;
        return metal.isVanilla() ? Identifier.ofVanilla(metal.getName()) : Identifier.of(MiddleEarth.MOD_ID, metal.getName());
    }

    public static Optional<ArmorTrim> trim(ServerWorld world, Identifier material) {
        var m = world.getRegistryManager().getOrThrow(RegistryKeys.TRIM_MATERIAL)
            .getOptional(RegistryKey.of(RegistryKeys.TRIM_MATERIAL, material));
        var p = world.getRegistryManager().getOrThrow(RegistryKeys.TRIM_PATTERN)
            .getOptional(RegistryKey.of(RegistryKeys.TRIM_PATTERN, Identifier.of(MiddleEarth.MOD_ID, "smithing_part")));
        if (m.isEmpty() || p.isEmpty()) return Optional.empty();
        return Optional.of(new ArmorTrim(m.get(), p.get()));
    }

    /** Cold soft ingots and raw pieces stack here by hand, up to three of the same; hot pieces stay single. */
    public static boolean stacksCold(World world, ItemStack stack) {
        if (stack.isEmpty() || RefineryTongsItem.isHot(stack)) return false;
        SmithingMetal metal = SmithingMetal.of(world.getRegistryManager(), stack);
        return metal != null && metal.stacksCold(stack.getItem());
    }

    /** Lays one piece from the hand on the stack; false when it can't go here. */
    public boolean addCold(ItemStack held) {
        if (!stacksCold(world, held)) return false;
        ItemStack on = getStack(0);
        if (on.isEmpty()) {
            setStack(0, held.split(1));
            return true;
        }
        if (on.getCount() >= MAX_COLD_STACK || !ItemStack.areItemsAndComponentsEqual(on, held)) return false;
        on.increment(1);
        held.decrement(1);
        chosen = null;
        update();
        return true;
    }

    /** Takes the top piece off a cold stack that hasn't been struck yet. */
    public ItemStack takeTop() {
        ItemStack on = getStack(0);
        if (on.getCount() < 2 || RefineryTongsItem.isHot(on)) return ItemStack.EMPTY;
        ItemStack top = on.split(1);
        chosen = null;
        update();
        return top;
    }

    public static void tick(World world, BlockPos blockPos, BlockState blockState, ShapingAnvilBlockEntity entity) {
        // in place, so the chosen shape survives
        if (world.getTime() % 20 == 0 && Cooling.cool(world, entity.getStack(0))) {
            entity.update();
        }
        ItemStack input = entity.getStack(0);
        if (!input.isEmpty()){
            ServerRecipeManager serverRecipeManager = (ServerRecipeManager)entity.getWorld().getRecipeManager();
            List<RecipeEntry<AnvilShapingRecipe>> match = serverRecipeManager.getAllMatches(AnvilShapingRecipe.Type.INSTANCE, new SingleStackRecipeInput(input), entity.getWorld()).toList();
            if(!match.isEmpty()){
                entity.maxOutputIndex = match.size() - 1;
                if (entity.outputIndex > entity.maxOutputIndex){
                    entity.outputIndex = entity.maxOutputIndex;
                }
                entity.update();
            } else {
                entity.maxOutputIndex = 0;
                entity.update();
            }
        } else {
            entity.maxOutputIndex = 0;
            entity.update();
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.inventory, true);
        view.putInt("current-index", this.outputIndex);
        view.putInt("current-max-index", this.maxOutputIndex);
        if (this.chosen != null) view.putString("chosen", this.chosen.toString());
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.inventory.clear();
        Inventories.readData(view, this.inventory);
        this.outputIndex = view.getInt("current-index", 0);
        this.maxOutputIndex = view.getInt("current-max-index", 0);
        this.chosen = view.getOptionalString("chosen").map(Identifier::tryParse).orElse(null);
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
            chosen = null;
            update();
        }
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        chosen = null;
        return Inventories.removeStack(inventory, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        if (!ItemStack.areItemsAndComponentsEqual(inventory.get(slot), stack) || inventory.get(slot).getCount() != stack.getCount()) {
            chosen = null;
        }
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

    @Override
    public Object getScreenOpeningData(ServerPlayerEntity player) {
        return pos;
    }
}
