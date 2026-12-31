package net.sevenstars.middleearth.features.cooking.block.plate;

import net.sevenstars.middleearth.features.cooking.CookingBlockEntities;
import net.sevenstars.middleearth.utils.ItemUtil;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerLootComponent;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SingleStackInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class PlateBlockEntity extends BlockEntity implements SingleStackInventory.SingleStackBlockEntityInventory {
    private ItemStack food = ItemStack.EMPTY;
    @Nullable
    private RegistryKey<LootTable> lootTable;
    private long lootTableSeed;
    private boolean rolledBefore = false;

    public PlateBlockEntity(BlockPos pos, BlockState state) {
        super(CookingBlockEntities.PLATE, pos, state);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);

        if (!this.writeLootTableToData(view) && !this.food.isEmpty()) {
            view.put("item", ItemStack.CODEC, this.food);
        }
        // The loot component is only dropped on the first tick, a save can come before that
        if (this.rolledBefore) view.putBoolean("placed", false);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        // Comes from older versions, which set it to false after rolling but kept the loot component
        this.rolledBefore = !view.getBoolean("placed", true);
        if (!this.readLootTableFromData(view)) {
            this.food = view.read("item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        } else {
            this.food = ItemStack.EMPTY;
        }
    }

    public void setLootTable(RegistryKey<LootTable> lootTable, long seed) {
        this.lootTable = lootTable;
        this.lootTableSeed = seed;
    }

    private boolean readLootTableFromData(ReadView view) {
        this.lootTable = view.read("LootTable", LootTable.TABLE_KEY).orElse(null);
        this.lootTableSeed = view.getLong("LootTableSeed", 0L);
        return this.lootTable != null;
    }

    private boolean writeLootTableToData(WriteView view) {
        if (this.lootTable == null) {
            return false;
        } else {
            view.put("LootTable", LootTable.TABLE_KEY, this.lootTable);
            if (this.lootTableSeed != 0L) {
                view.putLong("LootTableSeed", this.lootTableSeed);
            }

            return true;
        }
    }

    public static void tick(World world, BlockPos pos, BlockState state, PlateBlockEntity blockEntity) {
        blockEntity.generateItem((ServerWorld) world);
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }

    @Override
    public BlockEntity asBlockEntity() {
        return this;
    }

    @Override
    public ItemStack getStack() {
        return food;
    }

    @Override
    public void setStack(ItemStack stack) {
        this.food = stack;
        this.lootTable = null;
        update();
    }

    @Override
    public ItemStack decreaseStack(int count) {
        ItemStack taken = this.food.split(count);
        update();
        return taken;
    }

    @Override
    public int getMaxCountPerStack() {
        return 1;
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return getStack().isEmpty() && stack.contains(DataComponentTypes.FOOD);
    }

    @Override
    public boolean canTransferTo(Inventory hopperInventory, int slot, ItemStack stack) {
        return ItemUtil.hasRoomForOne(hopperInventory, stack);
    }

    public void generateItem(ServerWorld world) {
        // Some structures only store the loot table as a component
        ContainerLootComponent containerLoot = getComponents().get(DataComponentTypes.CONTAINER_LOOT);
        if (containerLoot != null) {
            if (this.lootTable == null && this.food.isEmpty() && !this.rolledBefore) {
                setLootTable(containerLoot.lootTable(), containerLoot.seed());
            }
            // Left in place it would fill the plate again after every meal
            setComponents(getComponents().filtered(type -> type != DataComponentTypes.CONTAINER_LOOT));
            markDirty();
        }

        if (this.lootTable != null) {
            LootTable lootTable = world.getServer().getReloadableRegistries().getLootTable(this.lootTable);

            LootWorldContext lootWorldContext = (new LootWorldContext.Builder(world)).build(LootContextTypes.EMPTY);
            ObjectArrayList<ItemStack> lootList = lootTable.generateLoot(lootWorldContext, this.lootTableSeed);
            ItemStack itemLoot = ItemStack.EMPTY;
            if(!lootList.isEmpty()) itemLoot = lootList.get(world.getRandom().nextInt(lootList.size()));

            this.food = itemLoot;
            this.lootTable = null;
            update();
        }
    }

    public void update() {
        markDirty();
        if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_ALL);
    }
}
