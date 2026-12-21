package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.client.particle.ParticleBudget;
import net.sevenstars.middleearth.features.smithing.gui.fuelbox.FuelboxScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.GameplayConfigME;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The Foundry's state, on the hearth block. The pot rests in the hearth; items go into four slots (a stack each) that
 * together make one middle-earth:alloying recipe. Cranking the lid down onto the pot melts them a round at a time (one
 * of each slot per round, the forge's time, the bellows' boost) into molten metal; cranking again lifts lid and pot
 * together and tips the pot to pour one mould's worth onto the casting bench, where the cast waits hot for tongs.
 * The block's inventory is the hearth's fuelbox (hoppers and the fuelbox screen); fuel burns only while there is
 * something to melt or keep molten. Clients get the state only when something they draw changes, and run the
 * animation clock themselves.
 */
public class CrucibleBlockEntity extends BlockEntity implements SidedInventory {
    public enum Phase { IDLE, LOWERING, DOWN, POURING, RAISING }

    public static final int INPUTS = 4, FUEL_SLOTS = 5, SLOT_MAX = 64;
    public static final int MAX_BOOST = 10;

    /** Progress one melting round needs. */
    public static int maxProgress() {
        return GameplayConfigME.CRUCIBLE_MELT_SECONDS * 20;
    }

    /** Molten metal the pot holds, 144 to an ingot. */
    public static int maxStorage() {
        return GameplayConfigME.CRUCIBLE_INGOTS * 144;
    }
    // animation clock, in ticks: lid travel, tip, pour hold, tip back; the cast lands as the stream ends
    public static final int MOVE = 30, TIP = 16, HOLD = 40, UNTIP = 12, STREAM = 32;
    public static final int TIP_AT = MOVE, POUR_AT = MOVE + TIP, UNTIP_AT = POUR_AT + HOLD, BACK_AT = UNTIP_AT + UNTIP,
        CAST_AT = POUR_AT + STREAM, POUR_END = BACK_AT + MOVE;
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".crucible.";

    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(INPUTS, ItemStack.EMPTY);
    private final DefaultedList<ItemStack> fuel = DefaultedList.ofSize(FUEL_SLOTS, ItemStack.EMPTY);
    private int fuelTime, maxFuelTime, progress, boost;
    private float progressCarry;
    // how hot the hearth is, 0 cold to 1 pour-ready: it climbs while lit (three times as fast under the bellows) and
    // cools once out; both sides tick it, so the glow stays smooth between syncs
    private float heat;
    private static final float HEAT_UP_TICKS = 400, COOL_TICKS = 600;
    private int storage;
    private MetalTypes metal = MetalTypes.EMPTY;
    private Phase phase = Phase.IDLE;
    private int phaseTick;
    private boolean bounce, pourContinues;
    private int pourFrom, pourAmount;
    private CrucibleMould mould = CrucibleMould.INGOT;
    private static final int NUGGET_MB = 16;
    private ItemStack cast = ItemStack.EMPTY;
    private boolean pot = true;
    // the recipe the slots make, found again only when they change
    private @Nullable RecipeEntry<AlloyingRecipe> recipe;
    private boolean recipeStale = true;

    public CrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.FOUNDRY, pos, state);
    }

    public Phase phase() { return phase; }
    public boolean hasPot() { return pot; }

    @Override
    protected void addComponents(net.minecraft.component.ComponentMap.Builder builder) {
        super.addComponents(builder);
        if (!pot) builder.add(net.sevenstars.middleearth.item.DataComponentTypesME.NO_CRUCIBLE, net.minecraft.util.Unit.INSTANCE);
    }

    @Override
    protected void readComponents(net.minecraft.component.ComponentsAccess components) {
        super.readComponents(components);
        pot = components.get(net.sevenstars.middleearth.item.DataComponentTypesME.NO_CRUCIBLE) == null;
    }
    public int phaseTick() { return phaseTick; }
    public int storage() { return storage; }
    public MetalTypes metal() { return metal; }
    public CrucibleMould mould() { return mould; }
    public ItemStack cast() { return cast; }
    public int pourFrom() { return pourFrom; }
    public int pourAmount() { return pourAmount; }
    public boolean pourContinues() { return pourContinues; }
    public int progress() { return progress; }
    public boolean lit() { return fuelTime > 0; }
    public float fuelLeft() { return maxFuelTime == 0 ? 0 : (float) fuelTime / maxFuelTime; }
    public List<ItemStack> fuel() { return fuel.stream().filter(stack -> !stack.isEmpty()).toList(); }
    public boolean busy() { return phase == Phase.LOWERING || phase == Phase.POURING || phase == Phase.RAISING; }

    public List<ItemStack> inputs() {
        List<ItemStack> out = new ArrayList<>(INPUTS);
        for (int i = 0; i < INPUTS; i++) {
            if (!inventory.get(i).isEmpty()) out.add(inventory.get(i));
        }
        return out;
    }

    /** Whose make this Foundry is; it decides which gated alloys it can make. */
    public SmithingStyle style() {
        return getCachedState().getBlock() instanceof CrucibleBlock block ? block.style : SmithingStyle.STANDARD;
    }

    public boolean hasInputs() {
        return !inputs().isEmpty();
    }

    public @Nullable RecipeEntry<AlloyingRecipe> recipe(ServerWorld world) {
        if (recipeStale) {
            recipe = CrucibleRecipes.match(world, inputs(), style());
            recipeStale = false;
        }
        return recipe;
    }

    // --- the animation clock: lid and pot heights (0 resting, 1 raised) and the pot's tip, at a tick of the phase ---

    public float lidUp(float t) {
        return switch (phase) {
            case IDLE -> 1;
            case LOWERING -> 1 - ease(t / MOVE);
            case RAISING -> ease(t / MOVE);
            case DOWN -> 0;
            case POURING -> potUp(t);
        };
    }

    public float potUp(float t) {
        if (phase != Phase.POURING) return 0;
        return t < MOVE ? ease(t / MOVE) : t < BACK_AT ? 1 : 1 - ease((t - BACK_AT) / MOVE);
    }

    public float tip(float t) {
        if (phase != Phase.POURING) return 0;
        return t < UNTIP_AT ? ease((t - TIP_AT) / TIP) : 1 - ease((t - UNTIP_AT) / UNTIP);
    }

    private static float ease(float t) {
        return 0.5F - 0.5F * MathHelper.cos(MathHelper.PI * MathHelper.clamp(t, 0, 1));
    }

    private Direction facing() {
        return getCachedState().get(CrucibleBlock.FACING);
    }

    void serverTick(ServerWorld world, BlockState state) {
        warm();
        if (busy()) {
            phaseTick++;
            switch (phase) {
                case LOWERING -> {
                    if (phaseTick >= MOVE) {
                        if (bounce) setPhase(Phase.RAISING);
                        else setPhase(Phase.DOWN);
                    }
                }
                case RAISING -> {
                    if (phaseTick >= MOVE) setPhase(Phase.IDLE);
                }
                case POURING -> {
                    if (phaseTick == CAST_AT) land(world);
                    // emptied, the lid comes back up alone once both have set down
                    if (phaseTick >= POUR_END) setPhase(pourContinues ? Phase.DOWN : Phase.RAISING);
                }
                default -> {
                }
            }
        }
        boolean wasLit = fuelTime > 0;
        fuelTime = Math.max(0, fuelTime - 1);
        boost = Math.max(0, boost - 1);
        if (phase == Phase.DOWN) melt(world);
        if (wasLit != fuelTime > 0) {
            world.setBlockState(pos, state.with(CrucibleBlock.LIT, fuelTime > 0), Block.NOTIFY_ALL);
            sync();
        }
        updateLight(world, pos);
    }

    /** A candle's glow from the lit hearth (its lid seam and door); once unsealed the hot pot lights the hoist above. */
    private void updateLight(ServerWorld world, BlockPos pos) {
        boolean sealed = phase == Phase.LOWERING || phase == Phase.DOWN;
        setLight(world, pos, fuelTime > 0 ? 4 : 0);
        setLight(world, pos.up(), sealed ? 0 : Math.round((storage > 0 ? 13 : 8) * heat));
    }

    private static void setLight(ServerWorld world, BlockPos at, int level) {
        BlockState there = world.getBlockState(at);
        if (there.getBlock() instanceof CrucibleBlock && there.get(CrucibleBlock.LIGHT) != level) {
            world.setBlockState(at, there.with(CrucibleBlock.LIGHT, level), Block.NOTIFY_LISTENERS);
        }
    }

    private void melt(ServerWorld world) {
        RecipeEntry<AlloyingRecipe> entry = recipe(world);
        boolean canMelt = entry != null && fits(entry.value());
        if (fuelTime == 0 && (canMelt || storage > 0)) burnFuel();
        if (canMelt && fuelTime > 0) {
            int step = boost > 0 ? 8 : 1;
            progressCarry += step * (speed() - 1F);
            progress += step + (int) progressCarry;
            progressCarry -= (int) progressCarry;
            if (progress >= maxProgress()) {
                progress = 0;
                AlloyingRecipe made = entry.value();
                for (int i = 0; i < INPUTS; i++) inventory.get(i).decrement(1);
                storage += made.amount;
                metal = CrucibleRecipes.metal(made);
                if (metal != null && metal.isPowder()) setMould(world, CrucibleMould.NUGGET);
                recipeStale = true;
                ExperienceOrbEntity.spawn(world, Vec3d.ofCenter(pos).add(0, 0.6, 0), made.getXp());
                markDirty();
                sync();
            }
        }
    }

    // the racial Foundries melt faster and make fuel last longer by the same amount
    private float speed() {
        return getCachedState().getBlock() instanceof CrucibleBlock block ? block.style.speed : 1F;
    }

    private boolean fits(AlloyingRecipe made) {
        MetalTypes out = CrucibleRecipes.metal(made);
        return out != null && storage + made.amount <= maxStorage() && (storage == 0 || out == metal);
    }

    // the first fuel in the fuelbox, an eighth of its furnace time: coal burns 10 seconds
    private void burnFuel() {
        if (world == null) return;
        for (int i = 0; i < FUEL_SLOTS; i++) {
            ItemStack stack = fuel.get(i);
            if (stack.isEmpty() || !world.getFuelRegistry().isFuel(stack)) continue;
            fuelTime = maxFuelTime = Math.max(1, Math.round(world.getFuelRegistry().getFuelTicks(stack) * speed() / 8F));
            if (stack.isOf(Items.LAVA_BUCKET)) fuel.set(i, new ItemStack(Items.BUCKET));
            else stack.decrement(1);
            markDirty();
            return;
        }
    }

    void clientTick(World world) {
        if (busy()) phaseTick++;
        warm();
        if (!getCachedState().get(CrucibleBlock.LIT) && phase != Phase.POURING) return;
        Random random = world.random;
        potSmoke(world, random);
        if (phase == Phase.POURING && phaseTick >= POUR_AT && phaseTick < CAST_AT && random.nextInt(3) == 0) {
            Vec3d at = CrucibleBlock.toWorld(24 + random.nextDouble() * 10, 11.2, 6 + random.nextDouble() * 4, pos, facing());
            world.addParticleClient(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, 0.02, 0);
        }
    }

    /**
     * The raised pot smokes like a chimney from its mouth, thick with molten metal in it and thinning as it cools. The
     * mouth is the pot's top turned about the tip pivot, as the renderer turns it.
     */
    private void potSmoke(World world, Random random) {
        float up = potUp(phaseTick);
        if (up <= 0 || heat <= 0.05F || random.nextFloat() >= 0.14F * heat * up * (storage > 0 ? 1 : 0.5F)) return;
        if (random.nextFloat() >= ParticleBudget.scale(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, ParticleBudget.SMOKE_RANGE)
            || !ParticleBudget.takeSmoke(world)) return;
        float a = CrucibleSection.END * tip(phaseTick) * MathHelper.RADIANS_PER_DEGREE, r = 15 - CrucibleSection.POTY - CrucibleSection.PIVY;
        double x = 8 - r * MathHelper.sin(a), y = CrucibleSection.POTY + CrucibleSection.LIFT * up + CrucibleSection.PIVY + r * MathHelper.cos(a);
        for (int i = random.nextInt(2) + (storage > 0 ? 2 : 1); i > 0; i--) {
            Vec3d at = CrucibleBlock.toWorld(x + (random.nextDouble() - 0.5) * 5, y + random.nextDouble() * 4, 8 + (random.nextDouble() - 0.5) * 5, pos, facing());
            world.addImportantParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, at.x, at.y, at.z, 0, 0.07, 0);
        }
    }

    private void setPhase(Phase next) {
        phase = next;
        phaseTick = 0;
        if (next != Phase.LOWERING) bounce = false;
        markDirty();
        sync();
    }

    private void warm() {
        boolean lit = getCachedState().get(CrucibleBlock.LIT);
        heat = MathHelper.clamp(heat + (lit ? (boost > 0 ? 3 : 1) / HEAT_UP_TICKS : -1 / COOL_TICKS), 0, 1);
    }

    public float heat() {
        return heat;
    }

    public void bellowsBoost() {
        boost = MAX_BOOST;
    }

    /** Turning the crank: lowers the lid to start, or pours one mould's worth. Returns why it won't, or null. */
    public @Nullable Text crank(ServerWorld world) {
        if (busy()) return Text.translatable(LANG + "busy");
        if (!pot) return Text.translatable(LANG + "no_pot");
        if (phase == Phase.IDLE) {
            if (!hasInputs() && storage == 0) {
                bounce = true;
                setPhase(Phase.LOWERING);
                crankSound(world);
                return Text.translatable(LANG + "empty");
            }
            if (hasInputs() && recipe(world) == null) return Text.translatable(LANG + "no_recipe");
            setPhase(Phase.LOWERING);
            crankSound(world);
            return null;
        }
        if (storage == 0) return Text.translatable(LANG + "melting");
        int amount = pourable(storage);
        if (amount == 0) return Text.translatable(LANG + "too_little");
        if (fuelTime == 0) return Text.translatable(LANG + "cold");
        Text blocked = castBlocked(world, amount);
        if (blocked != null) return blocked;
        pourFrom = storage;
        pourAmount = amount;
        pourContinues = pourable(storage - amount) > 0 || hasInputs();
        setPhase(Phase.POURING);
        crankSound(world);
        return null;
    }

    // a whole mould's worth, or in the nugget mould as many nuggets as the pot still holds
    private int pourable(int from) {
        if (from >= mould.amount) return mould.amount;
        return mould == CrucibleMould.NUGGET ? from / NUGGET_MB * NUGGET_MB : 0;
    }

    private ItemStack castOut(ServerWorld world, int amount) {
        ItemStack out = CrucibleRecipes.cast(world, metal, mould);
        if (mould == CrucibleMould.NUGGET && !out.isEmpty() && amount < mould.amount) out.setCount(Math.max(1, amount / NUGGET_MB));
        return out;
    }

    private @Nullable Text castBlocked(ServerWorld world, int amount) {
        ItemStack out = castOut(world, amount);
        if (out.isEmpty()) return Text.translatable(LANG + "no_mould");
        if (cast.isEmpty()) return null;
        if (!ItemStack.areItemsAndComponentsEqual(cast, out)) return Text.translatable(LANG + "wrong_metal");
        if (cast.getCount() + out.getCount() > cast.getMaxCount()) return Text.translatable(LANG + "mould_full");
        return null;
    }

    private void crankSound(ServerWorld world) {
        world.playSound(null, pos.up(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.9F, 0.7F);
    }

    private void land(ServerWorld world) {
        ItemStack out = castOut(world, pourAmount);
        if (!out.isEmpty() && castBlocked(world, pourAmount) == null && storage >= pourAmount) {
            storage -= pourAmount;
            if (cast.isEmpty()) cast = out;
            else cast.increment(out.getCount());
            if (storage == 0) metal = MetalTypes.EMPTY;
            Vec3d at = CrucibleBlock.toWorld(32, 12, 8, pos, facing());
            world.playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.6F, 1.2F);
            world.spawnParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 6, 0.15, 0.05, 0.15, 0.01);
            markDirty();
            sync();
        }
    }

    /** Fuel by hand into the fuelbox: one, or crouching as much of the stack as there is room for. */
    public boolean insertFuel(ServerWorld world, ItemStack held, boolean all) {
        if (held.isEmpty() || !world.getFuelRegistry().isFuel(held)) return false;
        int want = all ? held.getCount() : 1;
        int n = want;
        for (int i = 0; i < FUEL_SLOTS && n > 0; i++) {
            ItemStack in = fuel.get(i);
            if (in.isEmpty()) {
                int put = Math.min(n, held.getMaxCount());
                fuel.set(i, held.copyWithCount(put));
                n -= put;
            } else if (ItemStack.areItemsAndComponentsEqual(in, held)) {
                int put = Math.min(n, in.getMaxCount() - in.getCount());
                in.increment(put);
                n -= put;
            }
        }
        if (n == want) return false;
        held.decrement(want - n);
        world.playSound(null, pos, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.BLOCKS, 0.3F, 1.4F);
        markDirty();
        return true;
    }

    public void openFuelbox(PlayerEntity player) {
        SmithingStyle style = getCachedState().getBlock() instanceof CrucibleBlock block ? block.style : SmithingStyle.STANDARD;
        String name = style == SmithingStyle.STANDARD ? "foundry_hearth" : style.asString() + "_foundry_hearth";
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, playerInventory, p) -> new FuelboxScreenHandler(id, playerInventory, this, burn),
            Text.translatable("container." + MiddleEarth.MOD_ID + "." + name)));
    }

    // the screen's burn flame: what is left of the current fuel
    private final PropertyDelegate burn = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return index == 0 ? fuelTime : maxFuelTime;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) fuelTime = value;
            else maxFuelTime = value;
        }

        @Override
        public int size() {
            return 2;
        }
    };

    /**
     * An item put in the pot by hand, only if it can still make a recipe with what is in (and the metal already
     * molten), and only while the load and the molten metal together make at most a full pot (64 ingots). Crouching
     * puts in as much of the stack as fits: first into every free slot it may take, then spread evenly over its slots.
     * Returns false if refused.
     */
    public boolean insert(ServerWorld world, ItemStack held, boolean all) {
        if (held.isEmpty() || busy() || !pot) return false;
        int added = 0;
        // a click gives it a slot of its own while one is free and a recipe can still take it, so recipes needing the
        // same metal twice (two iron for Khazad steel) set up by clicking; crouching with a new item takes every free
        // slot a recipe can still use, and with one already in tops up its slots
        if (!all || slotOf(held) < 0) {
            while (!held.isEmpty() && freeSlot() >= 0 && canAdd(world, held) && room(world, held) > 0) {
                inventory.set(freeSlot(), held.split(1));
                added++;
                if (!all) break;
            }
        }
        // the rest onto its own slots, least filled first
        while (!held.isEmpty() && (all || added == 0) && room(world, held) > 0) {
            int slot = leastOf(held);
            if (slot < 0) break;
            inventory.get(slot).increment(1);
            held.decrement(1);
            added++;
        }
        if (added == 0) return false;
        recipeStale = true;
        world.playSound(null, pos.up(), SoundEvents.BLOCK_CHAIN_HIT, SoundCategory.BLOCKS, 0.5F, 1.3F);
        markDirty();
        sync();
        return true;
    }

    // how many more items fit with this one among the slots: at the richest yield they could still make, the load
    // plus what is molten stays within a full pot
    private int room(ServerWorld world, ItemStack item) {
        List<ItemStack> slots = new ArrayList<>(INPUTS);
        int items = 0;
        for (int i = 0; i < INPUTS; i++) {
            ItemStack in = inventory.get(i);
            if (in.isEmpty()) continue;
            slots.add(in.copyWithCount(1));
            items += in.getCount();
        }
        if (slotOf(item) < 0) slots.add(item.copyWithCount(1));
        int per = CrucibleRecipes.perItem(world, slots, storage > 0 ? metal : MetalTypes.EMPTY, style());
        return per <= 0 ? 0 : (maxStorage() - storage) / per - items;
    }

    private boolean canAdd(ServerWorld world, ItemStack item) {
        List<ItemStack> grown = new ArrayList<>(inputs());
        grown.add(item.copyWithCount(1));
        return CrucibleRecipes.canGrow(world, grown, storage > 0 ? metal : MetalTypes.EMPTY, style());
    }

    private int freeSlot() {
        for (int i = 0; i < INPUTS; i++) {
            if (inventory.get(i).isEmpty()) return i;
        }
        return -1;
    }

    private int slotOf(ItemStack item) {
        for (int i = 0; i < INPUTS; i++) {
            if (!inventory.get(i).isEmpty() && ItemStack.areItemsAndComponentsEqual(inventory.get(i), item)) return i;
        }
        return -1;
    }

    private int leastOf(ItemStack item) {
        int best = -1;
        for (int i = 0; i < INPUTS; i++) {
            ItemStack in = inventory.get(i);
            if (!in.isEmpty() && ItemStack.areItemsAndComponentsEqual(in, item) && in.getCount() < SLOT_MAX
                && (best < 0 || in.getCount() < inventory.get(best).getCount())) {
                best = i;
            }
        }
        return best;
    }

    /** The wheel's load: up to {@code rounds} of the recipe, one item per ingredient a round. Returns rounds loaded. */
    public int load(ServerWorld world, PlayerEntity player, List<ItemStack> items, int rounds) {
        if (busy() || items.isEmpty() || !pot) return 0;
        List<ItemStack> now = inputs();
        int fit = SLOT_MAX;
        if (now.isEmpty()) {
            for (ItemStack item : items) fit = Math.min(fit, item.getMaxCount());
        } else {
            for (ItemStack in : now) fit = Math.min(fit, Math.min(SLOT_MAX, in.getMaxCount()) - in.getCount());
        }
        // a round adds one item per ingredient; together with what is molten they make at most a full pot
        List<ItemStack> kinds = new ArrayList<>(items.size());
        int loaded = 0;
        for (ItemStack in : now) loaded += in.getCount();
        for (ItemStack item : items) kinds.add(item.copyWithCount(1));
        int per = CrucibleRecipes.perItem(world, kinds, storage > 0 ? metal : MetalTypes.EMPTY, style());
        int room = per <= 0 ? 0 : ((maxStorage() - storage) / per - loaded) / items.size();
        int n = Math.min(Math.min(rounds, room), Math.min(fit, CrucibleWheels.rounds(player, items)));
        if (n <= 0) return 0;
        for (ItemStack item : items) CrucibleWheels.take(player, item, n);
        if (now.isEmpty()) {
            for (int i = 0; i < items.size(); i++) inventory.set(i, items.get(i).copyWithCount(n));
        } else {
            for (int i = 0; i < INPUTS; i++) {
                if (!inventory.get(i).isEmpty()) inventory.get(i).increment(n);
            }
        }
        recipeStale = true;
        world.playSound(null, pos.up(), SoundEvents.BLOCK_CHAIN_HIT, SoundCategory.BLOCKS, 0.5F, 1.3F);
        markDirty();
        sync();
        return n;
    }

    /** Hands back what hasn't melted; molten metal is lost. A lowered lid comes up. */
    public void empty(ServerWorld world, PlayerEntity player) {
        if (busy()) return;
        for (int i = 0; i < INPUTS; i++) {
            if (!inventory.get(i).isEmpty()) player.getInventory().offerOrDrop(inventory.get(i));
            inventory.set(i, ItemStack.EMPTY);
        }
        if (storage > 0) world.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.8F, 0.8F);
        storage = 0;
        metal = MetalTypes.EMPTY;
        progress = 0;
        recipeStale = true;
        if (phase == Phase.DOWN) setPhase(Phase.RAISING);
        markDirty();
        sync();
    }

    /**
     * Locking Crucible Tongs on the pot: empty tongs lift it out with all it holds (a lowered lid is raised first, a
     * second use then lifts), tongs holding a crucible set it in where the pot is gone.
     */
    public void tongs(ServerWorld world, PlayerEntity player, ItemStack tongs) {
        if (busy()) {
            player.sendMessage(Text.translatable(LANG + "busy"), true);
            return;
        }
        CrucibleLoad held = CrucibleTongsItem.load(tongs);
        if (pot) {
            if (held != null) {
                player.sendMessage(Text.translatable(LANG + "has_pot"), true);
                return;
            }
            if (phase == Phase.DOWN) {
                setPhase(Phase.RAISING);
                crankSound(world);
                player.sendMessage(Text.translatable(LANG + "lid_up"), true);
                return;
            }
            CrucibleTongsItem.hold(tongs, new CrucibleLoad(inputs().stream().map(ItemStack::copy).toList(), storage, metal.getName(), heat, world.getTime()));
            inventory.clear();
            storage = 0;
            metal = MetalTypes.EMPTY;
            pot = false;
        } else {
            if (held == null) {
                player.sendMessage(Text.translatable(LANG + "no_pot"), true);
                return;
            }
            setIn(world, held);
            CrucibleTongsItem.hold(tongs, null);
        }
        progress = 0;
        recipeStale = true;
        world.playSound(null, pos.up(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.9F, 1.1F);
        markDirty();
        sync();
    }

    /** Metal turns the bench to the ingot mould, or under an ingot the nugget mould. */
    private void setIn(ServerWorld world, CrucibleLoad held) {
        for (int i = 0; i < INPUTS; i++) inventory.set(i, i < held.inputs().size() ? held.inputs().get(i).copy() : ItemStack.EMPTY);
        for (int i = INPUTS; i < held.inputs().size(); i++) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, held.inputs().get(i).copy());
        storage = held.storage();
        metal = storage > 0 ? Objects.requireNonNullElse(MetalTypes.fromValue(held.metal()), MetalTypes.EMPTY) : MetalTypes.EMPTY;
        if (storage > 0) setMould(world, storage >= CrucibleMould.INGOT.amount && !metal.isPowder() ? CrucibleMould.INGOT : CrucibleMould.NUGGET);
        heat = held.heatAt(world.getTime());
        pot = true;
    }

    public boolean setPot(ServerWorld world, PlayerEntity player, ItemStack crucible) {
        if (pot || busy()) return false;
        CrucibleLoad load = crucible.get(net.sevenstars.middleearth.item.DataComponentTypesME.CRUCIBLE_LOAD);
        setIn(world, load == null ? CrucibleLoad.EMPTY : load);
        crucible.decrementUnlessCreative(1, player);
        progress = 0;
        recipeStale = true;
        world.playSound(null, pos.up(), SoundEvents.BLOCK_DECORATED_POT_PLACE, SoundCategory.BLOCKS, 0.9F, 1F);
        markDirty();
        sync();
        return true;
    }

    public void setMould(World world, CrucibleMould next) {
        if (!cast.isEmpty() || next == mould) return;
        mould = next;
        BlockPos bench = CrucibleBlock.partPos(pos, facing(), CruciblePart.BENCH);
        BlockState state = world.getBlockState(bench);
        if (state.getBlock() instanceof CrucibleBlock) world.setBlockState(bench, state.with(CrucibleBlock.MOULD, next), Block.NOTIFY_ALL);
        world.playSound(null, bench, SoundEvents.BLOCK_STONE_HIT, SoundCategory.BLOCKS, 0.7F, 1.2F);
        markDirty();
        sync();
    }

    /** Empty tongs take one cast piece; anything else on a hot mould burns. */
    public void takeCast(ServerWorld world, PlayerEntity player, ItemStack tongs) {
        if (cast.isEmpty()) return;
        // a cold cast (ithildin dust) comes off whole by hand
        if (!RefineryTongsItem.isHot(cast)) {
            player.getInventory().offerOrDrop(cast);
            cast = ItemStack.EMPTY;
            world.playSound(null, CrucibleBlock.partPos(pos, facing(), CruciblePart.BENCH), SoundEvents.BLOCK_CHAIN_PLACE,
                SoundCategory.BLOCKS, 0.6F, 1.3F);
            markDirty();
            sync();
            return;
        }
        if (tongs.isEmpty()) {
            RefineryTongsItem.burn(world, player);
            return;
        }
        if (!RefineryTongsItem.held(tongs).isEmpty()) return;
        RefineryTongsItem.hold(tongs, cast.split(1));
        RefineryTongsItem.wear(player, tongs);
        world.playSound(null, CrucibleBlock.partPos(pos, facing(), CruciblePart.BENCH), SoundEvents.BLOCK_CHAIN_PLACE,
            SoundCategory.BLOCKS, 0.6F, 1.3F);
        markDirty();
        sync();
    }

    void dropContents(World world, BlockPos at) {
        for (ItemStack stack : inventory) ItemScatterer.spawn(world, at.getX(), at.getY(), at.getZ(), stack);
        for (ItemStack stack : fuel) ItemScatterer.spawn(world, at.getX(), at.getY(), at.getZ(), stack);
        inventory.clear();
        fuel.clear();
        ItemScatterer.spawn(world, at.getX(), at.getY(), at.getZ(), cast);
        cast = ItemStack.EMPTY;
    }

    private void sync() {
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, inventory, true);
        Inventories.writeData(view.get("fuel"), fuel, true);
        view.putInt("fuel_time", fuelTime);
        view.putInt("max_fuel_time", maxFuelTime);
        view.putInt("progress", progress);
        view.putFloat("heat", heat);
        view.putInt("storage", storage);
        view.putString("metal", metal.getName());
        view.putString("phase", phase.name());
        view.putInt("phase_tick", phaseTick);
        view.putBoolean("bounce", bounce);
        view.putBoolean("pour_continues", pourContinues);
        view.putInt("pour_from", pourFrom);
        view.putInt("pour_amount", pourAmount);
        view.putString("mould", mould.asString());
        view.putBoolean("pot", pot);
        if (!cast.isEmpty()) view.put("cast", ItemStack.CODEC, cast);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        inventory.clear();
        Inventories.readData(view, inventory);
        fuel.clear();
        Inventories.readData(view.getReadView("fuel"), fuel);
        fuelTime = view.getInt("fuel_time", 0);
        maxFuelTime = view.getInt("max_fuel_time", 0);
        progress = view.getInt("progress", 0);
        heat = view.getFloat("heat", 0);
        storage = view.getInt("storage", 0);
        metal = Objects.requireNonNullElse(MetalTypes.fromValue(view.getString("metal", "empty")), MetalTypes.EMPTY);
        try {
            phase = Phase.valueOf(view.getString("phase", "IDLE"));
        } catch (IllegalArgumentException e) {
            phase = Phase.IDLE;
        }
        phaseTick = view.getInt("phase_tick", 0);
        bounce = view.getBoolean("bounce", false);
        pourContinues = view.getBoolean("pour_continues", false);
        pourFrom = view.getInt("pour_from", 0);
        pourAmount = view.getInt("pour_amount", 0);
        mould = CrucibleMould.byName(view.getString("mould", "ingot"));
        pot = view.getBoolean("pot", true);
        cast = view.read("cast", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        recipeStale = true;
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }

    // --- the block's inventory is the fuelbox: hoppers put fuel in, its screen any player near enough ---

    @Override
    public int[] getAvailableSlots(Direction side) {
        return new int[]{0, 1, 2, 3, 4};
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, @Nullable Direction dir) {
        return isValid(slot, stack);
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        return false;
    }

    @Override
    public int size() {
        return FUEL_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return fuel.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getStack(int slot) {
        return fuel.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        return Inventories.splitStack(fuel, slot, amount);
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(fuel, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        fuel.set(slot, stack);
        markDirty();
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return world != null && world.getFuelRegistry().isFuel(stack);
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return Inventory.canPlayerUse(this, player);
    }

    @Override
    public void clear() {
        fuel.clear();
    }
}
