package net.sevenstars.middleearth.block.special.refinery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.client.particle.ParticleBudget;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.items.rings.RingKnowledge;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import net.sevenstars.middleearth.sound.SoundsME;
import net.sevenstars.middleearth.item.dataComponents.RingForgingDataComponent;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.minecraft.util.collection.DefaultedList;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.features.smithing.SmithingRecipes;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleVesselBlock;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleVesselBlockEntity;
import net.sevenstars.middleearth.features.cooking.block.plate.PlateBlockEntity;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.gui.refinery.RefineryFuelboxScreenHandler;
import org.jetbrains.annotations.Nullable;
import net.minecraft.recipe.Ingredient;

/**
 * The refinery's controller. Unformed, it re-checks the build once a second and forms it when whole and a player who
 * knows "Of Metals Refined" is near: every cell is swapped for a {@link RefineryPartBlock} and the replaced blocks are
 * kept here. Formed, it runs the controls (pull chain, bellows and mould) and puts the blocks back when any part goes.
 * Control state is timestamped in world ticks and synced so the client can animate it.
 */
public class RefineryHearthBlockEntity extends BlockEntity {
    public enum Control { PULL_CHAIN, BELLOWS, MOULD }

    public static final int PUMP_TICKS = 12;
    public static final int PULL_TICKS = 18;
    public static final int LID_DROP = 15, SINK_END = 35;
    public static final int LIFT = 40, RISE_END = 80, TIP_END = 95, STREAM_START = 95, STREAM_END = 135, UNTIP_END = 150,
        POUR_TICKS = 180;
    public static final int NUGGET_GAP = 12, NUGGET_LIFE = 70;
    private static final int SYNC_EVERY = 5, BASIN_TYPES = 6;
    private static final int SLIDE = 8;
    private static final double SLAG_Y = 13, SLAG_IN = 1, SLAG_OUT = -2.5;
    private static final double WATER = 10, BASIN_FLOOR = 3;
    public static final int NUGGET_SPLASH = splashAge();
    private static final int CHECK_EVERY = 20;
    private static final int NAG_EVERY = 200;
    private static final double SMITH_REACH = 8;
    private static final int HOT = 100;
    private static final int PLATE = RefineryLayout.index(RefineryLayout.Kind.PLATE);
    private static final int CHIMNEY = RefineryLayout.index(RefineryLayout.Kind.CHIMNEY);
    private static final int BARS = RefineryLayout.index(RefineryLayout.Kind.BARS);
    private static final int MOUTH = RefineryLayout.index(RefineryLayout.Kind.MOUTH);
    private static final int BASIN = RefineryLayout.index(RefineryLayout.Kind.CAULDRON);
    private static final int POT = RefineryLayout.index(RefineryLayout.Kind.CRUCIBLE);
    private static final String CRUCIBLE_LANG = "message.middle-earth.crucible.";
    private static final int INGOT_MB = 144, NUGGET_MB = 16;

    private final BlockState[] parts = new BlockState[RefineryLayout.PARTS.size()];
    private ItemStack plateItem = ItemStack.EMPTY;
    private @Nullable RefineryTheme theme;
    private long nextNag;
    private boolean changing;
    private boolean relit;

    private boolean pouring;
    private boolean potless;
    private long pumpAt = -100, pourAt = -1000, pullAt = -100, lowerAt = -1000;
    private @Nullable RefineryMelt melt;
    private ItemStack mould = ItemStack.EMPTY;
    private final DefaultedList<ItemStack> basin = DefaultedList.ofSize(BASIN_TYPES, ItemStack.EMPTY);
    private long slagAt = -1000;
    private int slagCount;
    private ItemStack slagItem = ItemStack.EMPTY;
    private boolean forClient;

    private final RefineryFuelbox fuelbox = new RefineryFuelbox(this::fuelboxChanged, this::canUseStores, () -> world);
    private final RefineryCrucible crucible = new RefineryCrucible(this::crucibleChanged, this::canUseStores, this::alloys);
    public static final int LOAD_GAP = 5;
    private static final float XP_PER_INGOT = 1.5F;
    private final long[] shownAt = new long[RefineryCrucible.SIZE];

    public RefineryHearthBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistryME.REFINERY_HEARTH, pos, state);
    }

    public @Nullable RefineryFuelbox fuelbox() {
        return formed() ? fuelbox : null;
    }

    private boolean canUseStores(PlayerEntity player) {
        return world != null && world.getBlockEntity(pos) == this && formed()
            && player.squaredDistanceTo(pos.toCenterPos()) <= SMITH_REACH * SMITH_REACH;
    }

    private void fuelboxChanged() {
        sync();
        if (!changing && world instanceof ServerWorld serverWorld && formed()) {
            BlockPos bars = RefineryLayout.at(pos, front(), RefineryLayout.PARTS.get(BARS));
            BlockState now = serverWorld.getBlockState(bars);
            boolean lit = fuelbox.hasFuel();
            if (now.getBlock() instanceof RefineryPartBlock && now.get(RefineryPartBlock.LIT) != lit) {
                changing = true;
                serverWorld.setBlockState(bars, now.with(RefineryPartBlock.LIT, lit), Block.NOTIFY_ALL);
                changing = false;
            }
        }
    }

    public @Nullable RefineryCrucible crucible() {
        return formed() ? crucible : null;
    }

    public RefineryCrucible contents() {
        return crucible;
    }

    /** The forge's melt-down recipes (four bronze back into bronze) take the alloy itself; the pot makes alloys only. */
    private static boolean meltDown(AlloyingRecipe recipe, MetalTypes metal) {
        for (Ingredient input : recipe.inputs) {
            if (metal.getIngot() != null && input.test(new ItemStack(metal.getIngot()))
                || metal.getNugget() != null && input.test(new ItemStack(metal.getNugget()))) {
                return true;
            }
        }
        return false;
    }

    private List<AlloyingRecipe> alloys() {
        return alloyRecipes().stream().map(RecipeEntry::value).toList();
    }

    public List<RecipeEntry<AlloyingRecipe>> alloyRecipes() {
        if (!(world instanceof ServerWorld serverWorld)) {
            return List.of();
        }
        List<RecipeEntry<AlloyingRecipe>> found = new ArrayList<>();
        for (RecipeEntry<AlloyingRecipe> entry : serverWorld.getRecipeManager().getAllOfType(SmithingRecipes.FORGE)) {
            AlloyingRecipe recipe = entry.value();
            MetalTypes metal = RefineryCrucible.metal(recipe.getAlloyResult());
            if (recipe.inputs.size() > 1 && metal != null && metal != MetalTypes.CHICKEN_NUGGY && metal != MetalTypes.EMPTY
                && !meltDown(recipe, metal) && recipe.allows(theme == null ? null : theme.style())) {
                found.add(entry);
            }
        }
        return found;
    }

    private void crucibleChanged() {
        if (!changing) {
            sync();
        }
    }

    public boolean idle() {
        return formed() && !potless && melt == null && !pouring;
    }

    public boolean hasPot() {
        return !potless;
    }

    /** Locking Crucible Tongs on the pot. */
    public void tongs(ServerWorld world, PlayerEntity player, ItemStack tongs) {
        if (!formed()) {
            return;
        }
        if (pouring) {
            player.sendMessage(Text.translatable(CRUCIBLE_LANG + "busy"), true);
            return;
        }
        CrucibleLoad held = CrucibleTongsItem.load(tongs);
        String refused;
        if (!potless) {
            if (held != null) {
                refused = CRUCIBLE_LANG + "has_pot";
            } else {
                refused = liftRefusal();
                if (refused == null) {
                    CrucibleTongsItem.hold(tongs, takeOut());
                    potless = true;
                    parts[POT] = null;
                }
            }
        } else if (held == null) {
            refused = CRUCIBLE_LANG + "no_pot";
        } else {
            refused = setIn(world, held);
            if (refused == null) {
                CrucibleTongsItem.hold(tongs, null);
            }
        }
        if (refused != null) {
            player.sendMessage(Text.translatable(refused), true);
            return;
        }
        Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
        world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.9F, 1.1F);
        markDirty();
        sync();
    }

    /** Why the pot can't come out now, or null: a ring melt stays in until poured, a melt still refining until refined. */
    private @Nullable String liftRefusal() {
        if (melt == null) {
            return null;
        }
        if (melt.mode == RefineryCrucible.Mode.RING) {
            return "message.middle-earth.refinery.pot_ring";
        }
        return !melt.clean() && !melt.poured() ? "message.middle-earth.refinery.pot_refining" : null;
    }

    /** Empties the pot into a crucible load. */
    private CrucibleLoad takeOut() {
        List<ItemStack> inputs = new ArrayList<>();
        for (ItemStack stack : crucible.getHeldStacks()) {
            if (!stack.isEmpty()) {
                inputs.add(stack.copy());
            }
        }
        changing = true;
        crucible.getHeldStacks().clear();
        changing = false;
        CrucibleLoad load = new CrucibleLoad(inputs, 0, "empty", 0);
        if (melt != null && liftRefusal() == null) {
            melt.startPouring();
            float heat = (float) MathHelper.clamp((melt.heat - RefineryMelt.AMBIENT) / (RefineryMelt.MOLTEN - RefineryMelt.AMBIENT), 0, 1);
            load = new CrucibleLoad(inputs, melt.storage(), melt.metal.getName(), heat, world == null ? 0 : world.getTime());
        }
        melt = null;
        return load;
    }

    /** Sets a crucible into the empty pot spot, or says why not. */
    private @Nullable String setIn(ServerWorld world, CrucibleLoad held) {
        if (held.storage() > 0 && !held.inputs().isEmpty()) {
            return "message.middle-earth.refinery.pot_unfit";
        }
        if (held.storage() > 0) {
            MetalTypes metal = MetalTypes.fromValue(held.metal());
            int ingots = held.storage() / INGOT_MB, nuggets = held.storage() % INGOT_MB / NUGGET_MB;
            if (metal == null || metal.getIngot() == null && !metal.isPowder() || metal.getNugget() == null || ingots + nuggets <= 0) {
                return "message.middle-earth.refinery.pot_unfit";
            }
            melt = RefineryMelt.molten(metal, ingots, nuggets, held.heatAt(world.getTime()), world.getTime());
            lowerAt = world.getTime();
        } else {
            changing = true;
            boolean fits = true;
            for (ItemStack input : held.inputs()) {
                ItemStack left = input.copy();
                while (!left.isEmpty() && crucible.addOne(left)) {
                }
                fits &= left.isEmpty();
            }
            if (!fits) {
                crucible.getHeldStacks().clear();
                changing = false;
                return "message.middle-earth.refinery.pot_unfit";
            }
            changing = false;
            Arrays.fill(shownAt, 0);
        }
        potless = false;
        // the built pot keeps the way it was placed; one set in with tongs faces as the Hearth does
        if (parts[POT] == null || !parts[POT].isOf(SmithingBlocks.CRUCIBLE)) {
            parts[POT] = SmithingBlocks.CRUCIBLE.getDefaultState().with(CrucibleVesselBlock.FACING, front());
        }
        return null;
    }

    public boolean shown(int slot, long time) {
        return time >= shownAt[slot];
    }

    /** Puts {@code stacks} into {@code slots}, each a moment after the last. */
    public void load(ServerPlayerEntity player, int[] slots, List<ItemStack> stacks) {
        if (!idle() || world == null) {
            stacks.forEach(stack -> giveBack(player, stack));
            return;
        }
        boolean metals = slots.length > 0 && slots[0] < RefineryCrucible.METALS;
        changing = true;
        for (int i = metals ? 0 : RefineryCrucible.METALS; i < (metals ? RefineryCrucible.METALS : RefineryCrucible.SIZE); i++) {
            giveBack(player, crucible.removeStack(i));
        }
        long now = world.getTime();
        for (int k = 0; k < slots.length; k++) {
            crucible.setStack(slots[k], stacks.get(k));
            shownAt[slots[k]] = now + (long) k * LOAD_GAP;
        }
        changing = false;
        markDirty();
        sync();
    }

    public boolean nuggetsOnly() {
        return formed() && !potless && !pouring && melt != null && melt.nuggetsOnly() > 0;
    }

    /** Hands the pot's load back to the player (what doesn't fit drops). */
    public void empty(ServerPlayerEntity player) {
        if (nuggetsOnly()) {
            melt = null;
            markDirty();
            sync();
            Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
            world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.6F, 1.2F);
            return;
        }
        if (!idle() || crucible.isEmpty()) {
            return;
        }
        changing = true;
        for (int i = 0; i < RefineryCrucible.SIZE; i++) {
            giveBack(player, crucible.removeStack(i));
        }
        changing = false;
        markDirty();
        sync();
        player.getEntityWorld().playSound(null, player.getBlockPos(), SoundEvents.ITEM_BUNDLE_REMOVE_ONE, SoundCategory.BLOCKS, 0.6F, 0.9F);
    }

    private static void giveBack(ServerPlayerEntity player, ItemStack stack) {
        if (!player.isCreative() && !stack.isEmpty()) {
            player.getInventory().offerOrDrop(stack);
        }
    }

    public void addedByHand(int slot) {
        shownAt[slot] = 0;
    }

    public void openFuelbox(ServerPlayerEntity player) {
        if (formed()) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, inventory, user) ->
                new RefineryFuelboxScreenHandler(syncId, inventory, fuelbox), Text.translatable("container.middle-earth.refinery_fuelbox")));
        }
    }

    public @Nullable RefineryTheme theme() {
        return theme;
    }

    public boolean pouring() {
        return pouring;
    }

    public boolean mouldFull() {
        return !mould.isEmpty();
    }

    public ItemStack mould() {
        return mould;
    }

    public @Nullable RefineryMelt melt() {
        return melt;
    }

    public DefaultedList<ItemStack> basin() {
        return basin;
    }

    public long slagAt() {
        return slagAt;
    }

    public int slagCount() {
        return slagCount;
    }

    public ItemStack slagItem() {
        return slagItem;
    }

    public long pumpAt() {
        return pumpAt;
    }

    public long pourAt() {
        return pourAt;
    }

    public long pullAt() {
        return pullAt;
    }

    public long lowerAt() {
        return lowerAt;
    }

    public static boolean streaming(float poured) {
        return poured >= STREAM_START && poured < STREAM_END;
    }

    public static int slagStart(int k) {
        return k * NUGGET_GAP;
    }

    /** Where a slag nugget is {@code age} ticks after it sets out, in model pixels. */
    public static Vec3d nuggetAt(float age) {
        if (age < SLIDE) {
            return new Vec3d(24, SLAG_Y, SLAG_IN + (SLAG_OUT - SLAG_IN) * age / SLIDE);
        }
        double t = Math.min(age - SLIDE, NUGGET_SPLASH - SLIDE);
        double y = SLAG_Y - 0.0625 * t * t, z = SLAG_OUT - 0.3 * t;
        if (age > NUGGET_SPLASH) {
            y = Math.max(BASIN_FLOOR, WATER - 0.2 * (age - NUGGET_SPLASH));
        }
        return new Vec3d(24, y, z);
    }

    private static int splashAge() {
        return SLIDE + (int) Math.ceil(Math.sqrt((SLAG_Y - WATER) / 0.0625));
    }

    public boolean formed() {
        BlockState state = getCachedState();
        return state.getBlock() instanceof RefineryHearthBlock && state.get(RefineryHearthBlock.FORMED);
    }

    private Direction front() {
        return getCachedState().get(RefineryHearthBlock.FACING);
    }

    public static void serverTick(World world, BlockPos pos, BlockState state, RefineryHearthBlockEntity hearth) {
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }
        if (!hearth.relit) {
            hearth.relit = true;
            hearth.relight(state.get(RefineryHearthBlock.FACING));
        }
        if (hearth.pouring && world.getTime() - hearth.pourAt >= STREAM_END) {
            hearth.pouring = false;
            hearth.fillMould();
            world.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.4F, 1.6F);
            hearth.sync();
        }
        if (hearth.melt != null && state.get(RefineryHearthBlock.FORMED)) {
            hearth.tickMelt(serverWorld);
        }
        if (Math.floorMod(world.getTime() + pos.asLong(), CHECK_EVERY) == 0) {
            hearth.check(serverWorld, state, null);
        }
    }

    /** The melt's heat while the lid hides it, by {@link RefineryMelt#heatStage()}. */
    private static void lidOnCues(World world, BlockPos pos, Direction front, double stage, boolean particles) {
        Random random = world.random;
        if (stage < 1) {
            return;
        }
        boolean hot = stage >= 2, burning = stage >= 3;
        if (particles) {
            if (random.nextFloat() < (burning ? 0.5F : hot ? 0.25F : 0.08F)) {
                Vec3d at = RefineryLayout.toWorld(pos, front, 20 + random.nextDouble() * 8, 20 + random.nextDouble() * 2, 20 + random.nextDouble() * 8);
                world.addParticleClient(ParticleTypeRegistryME.HEAT_SMOKE, at.x, at.y, at.z, 1 / 16.0, 0, 0);
            }
            if (hot && random.nextFloat() < (burning ? 0.8F : 0.25F)) {
                double[] p = rim(random, 17, 31, 18, 30);
                Vec3d at = RefineryLayout.toWorld(pos, front, p[0], 16.2, p[1]);
                world.addParticleClient(burning && random.nextBoolean() ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME,
                    at.x, at.y, at.z, 0, 0.01 + random.nextDouble() * 0.015, 0);
            }
            if (hot && random.nextFloat() < (burning ? 0.6F : 0.08F)) {
                double[] p = rim(random, 18, 30, 19, 29);
                Vec3d at = RefineryLayout.toWorld(pos, front, p[0], 15.5, p[1]);
                Vec3d centre = RefineryLayout.toWorld(pos, front, 24, 15.5, 24);
                Vec3d out = at.subtract(centre).normalize().multiply(0.04 + random.nextDouble() * 0.04);
                world.addParticleClient(ParticleTypeRegistryME.MOLTEN_SPARK, at.x, at.y, at.z, out.x, 0.05 + random.nextDouble() * 0.04, out.z);
            }
            if (burning && random.nextFloat() < 0.1F) {
                Vec3d at = RefineryLayout.toWorld(pos, front, 24, 16, 24);
                world.addParticleClient(ParticleTypes.LAVA, at.x, at.y, at.z, 0, 0, 0);
            }
        }
        Vec3d pot = RefineryLayout.toWorld(pos, front, 24, 15.5, 24);
        if (burning) {
            if (random.nextFloat() < 1 / 6F) {
                world.playSoundClient(pot.x, pot.y, pot.z, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS,
                    0.2F, 1.5F + random.nextFloat() * 0.4F, false);
            }
            if (random.nextFloat() < 1 / 8F) {
                world.playSoundClient(pot.x, pot.y, pot.z, SoundEvents.BLOCK_LAVA_POP, SoundCategory.BLOCKS, 0.5F, 1.1F + random.nextFloat() * 0.3F, false);
            }
        } else if (hot) {
            if (random.nextFloat() < 1 / 10F) {
                world.playSoundClient(pot.x, pot.y, pot.z, SoundEvents.BLOCK_LAVA_POP, SoundCategory.BLOCKS, 0.4F, 0.8F + random.nextFloat() * 0.2F, false);
            }
            if (random.nextFloat() < 1 / 40F) {
                world.playSoundClient(pot.x, pot.y, pot.z, SoundEvents.BLOCK_LAVA_AMBIENT, SoundCategory.BLOCKS, 0.4F, 0.9F, false);
            }
        } else if (random.nextFloat() < 1 / 50F) {
            world.playSoundClient(pot.x, pot.y, pot.z, SoundEvents.BLOCK_LAVA_AMBIENT, SoundCategory.BLOCKS, 0.2F, 0.6F + random.nextFloat() * 0.1F, false);
        }
    }

    /**
     * While a band is burning off, the chimney gives smoke in that impurity's colour: lead grey, stone dross earth
     * brown, any other metal its own colour. A smith who knows the colours can tell what is leaving the melt.
     */
    private static void impuritySmoke(World world, BlockPos pos, Direction front, @Nullable RefineryMelt.Band band) {
        if (band == null || world.random.nextFloat() > 0.35F) {
            return;
        }
        MetalTypes metal = band.metal();
        int colour = metal == null ? DROSS_SMOKE : metal == MetalTypes.LEAD ? LEAD_SMOKE : metal.getColor();
        Vec3d top = RefineryLayout.toWorld(pos, front, 24 + (world.random.nextDouble() - 0.5) * 4, 64, 24 + (world.random.nextDouble() - 0.5) * 4);
        world.addParticleClient(TintedParticleEffect.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | colour),
            top.x, top.y, top.z, 0, 0.05, 0);
        if (world.random.nextBoolean()) {
            world.addParticleClient(new DustParticleEffect(colour, 1.6F), top.x, top.y + 0.2, top.z, 0, 0.02, 0);
        }
    }

    private static final int LEAD_SMOKE = 0x8A8D96, DROSS_SMOKE = 0x6E5A46;

    /** A random point on the edge of the rectangle x0..x1, z0..z1 (model pixels). */
    private static double[] rim(Random random, double x0, double x1, double z0, double z1) {
        double w = x1 - x0, d = z1 - z0, t = random.nextDouble() * 2 * (w + d);
        if (t < w) {
            return new double[]{x0 + t, z0};
        }
        if ((t -= w) < d) {
            return new double[]{x1, z0 + t};
        }
        if ((t -= d) < w) {
            return new double[]{x1 - t, z1};
        }
        return new double[]{x0, z1 - (t - w)};
    }

    public static void clientTick(World world, BlockPos pos, BlockState state, RefineryHearthBlockEntity hearth) {
        if (!state.get(RefineryHearthBlock.FORMED)) {
            return;
        }
        Direction front = state.get(RefineryHearthBlock.FACING);
        long time = world.getTime();
        long pumped = time - hearth.pumpAt;
        if (pumped >= 6 && pumped <= 10) {
            Vec3d nozzle = RefineryLayout.toWorld(pos, front, 40, 2, 47.5);
            Vec3d blow = Vec3d.of(front.getOpposite().getVector()).multiply(0.05);
            for (int i = 0; i < 2; i++) {
                world.addParticleClient(ParticleTypes.POOF, nozzle.x, nozzle.y, nozzle.z,
                    blow.x + (world.random.nextDouble() - 0.5) * 0.02, 0.01, blow.z + (world.random.nextDouble() - 0.5) * 0.02);
            }
        }
        for (int i = 0; i < RefineryCrucible.SIZE; i++) {
            if (hearth.shownAt[i] == time && !hearth.crucible.getStack(i).isEmpty()) {
                Vec3d pot = RefineryLayout.toWorld(pos, front, 25, 24, 24);
                world.playSoundClient(pot.x, pot.y, pot.z, i >= RefineryCrucible.METALS ? SoundEvents.ITEM_BUNDLE_INSERT
                    : SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.6F, 0.8F + i * 0.05F, false);
            }
        }
        long poured = time - hearth.pourAt;
        if (streaming(poured) && poured % 6 == 0) {
            Vec3d lip = RefineryLayout.toWorld(pos, front, 33, 20, 24 + (world.random.nextDouble() - 0.5) * 2);
            Vec3d out = RefineryLayout.toWorld(BlockPos.ORIGIN, front, 24 + (world.random.nextDouble() - 0.3) * 0.3, 0,
                24 + (world.random.nextDouble() - 0.5) * 0.3).subtract(0.5, 0, 0.5);
            world.addParticleClient(ParticleTypeRegistryME.MOLTEN_SPARK, lip.x, lip.y, lip.z, out.x, 0.03 + world.random.nextDouble() * 0.02, out.z);
        }
        BlockState bars = world.getBlockState(RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(BARS)));
        boolean fire = bars.getBlock() instanceof RefineryPartBlock && bars.get(RefineryPartBlock.LIT);
        if (hearth.melt != null) {
            hearth.melt.stepHeat(0.05, fire);
            int band = hearth.melt.index();
            double before = hearth.melt.progress();
            hearth.melt.work(0.05, time);
            if (hearth.melt.index() == band && hearth.melt.progress() > before && !ParticleBudget.minimal()
                    && ParticleBudget.near(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, ParticleBudget.CUE_RANGE)) {
                impuritySmoke(world, pos, front, hearth.melt.band());
            }
            if (time - hearth.pourAt >= POUR_TICKS + LID_DROP && time - hearth.lowerAt >= SINK_END
                    && ParticleBudget.near(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, ParticleBudget.CUE_RANGE)) {
                lidOnCues(world, pos, front, hearth.melt.heatStage(), !ParticleBudget.minimal());
            }
        }
        long slagged = time - hearth.slagAt;
        for (int k = 0; k < hearth.slagCount; k++) {
            if (slagged == slagStart(k) + NUGGET_SPLASH) {
                Vec3d at = nuggetAt(NUGGET_SPLASH);
                Vec3d splash = RefineryLayout.toWorld(pos, front, at.x, WATER + 0.2, at.z);
                for (int i = 0; i < 2; i++) {
                    world.addParticleClient(ParticleTypes.SPLASH, splash.x, splash.y, splash.z, 0, 0, 0);
                    world.addParticleClient(ParticleTypes.BUBBLE_POP, splash.x + (world.random.nextDouble() - 0.5) * 0.2,
                        splash.y, splash.z + (world.random.nextDouble() - 0.5) * 0.2, 0, 0.01, 0);
                }
                world.playSoundClient(splash.x, splash.y, splash.z, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS,
                    0.15F, 1.8F, false);
            }
        }
        if (fire) {
            chimneySmoke(world, RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(CHIMNEY)));
        }
        if (!hearth.mould.isEmpty() && time % 8 == 0) {
            Vec3d mould = RefineryLayout.toWorld(pos, front, 56 + (world.random.nextDouble() - 0.5) * 5, 16.5,
                24 + (world.random.nextDouble() - 0.5) * 5);
            world.addParticleClient(ParticleTypes.SMOKE, mould.x, mould.y, mould.z, 0, 0.02, 0);
        }
    }

    /** ME's chimney smoke and crackle at its rate, but rising from the flue's mouth. */
    private static void chimneySmoke(World world, BlockPos chimney) {
        var random = world.random;
        if (random.nextInt(400) == 0) {
            world.playSoundClient(chimney.getX() + 0.5, chimney.getY() + 0.5, chimney.getZ() + 0.5, SoundEvents.BLOCK_CAMPFIRE_CRACKLE,
                SoundCategory.BLOCKS, 0.5F + random.nextFloat(), random.nextFloat() * 0.7F + 0.6F, false);
        }
        if (random.nextFloat() < 0.05F
                && random.nextFloat() < ParticleBudget.scale(chimney.getX() + 0.5, chimney.getY() + 1, chimney.getZ() + 0.5, ParticleBudget.SMOKE_RANGE)
                && ParticleBudget.takeSmoke(world)) {
            for (int i = random.nextInt(2) + 2; i > 0; i--) {
                world.addImportantParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                    chimney.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3, chimney.getY() + 1.05 + random.nextDouble() * 0.5,
                    chimney.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3, 0, 0.07, 0);
            }
        }
    }

    /** Forms or breaks the refinery to match the build; {@code user} is the player at the Hearth, if any. */
    private void check(ServerWorld world, BlockState state, @Nullable ServerPlayerEntity user) {
        Direction front = state.get(RefineryHearthBlock.FACING);
        if (!RefineryLayout.loaded(world, pos, front)) {
            return;
        }
        if (state.get(RefineryHearthBlock.FORMED)) {
            if (!intact(world, front)) {
                unform(world, null, null);
            }
            return;
        }
        RefineryTheme found = RefineryLayout.theme(world, pos, front);
        if (!RefineryLayout.complete(world, pos, front, found)) {
            return;
        }
        ServerPlayerEntity smith = user != null && knows(user) ? user : nearestSmith(world);
        if (smith != null) {
            form(world, state, found);
            world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.BLOCKS, 0.6F, 0.8F);
            smith.sendMessage(Text.translatable("message.middle-earth.refinery.formed"), true);
        } else if (user != null || world.getTime() >= nextNag) {
            nextNag = world.getTime() + NAG_EVERY;
            for (ServerPlayerEntity player : user != null ? List.of(user) : nearby(world)) {
                player.sendMessage(Text.translatable("message.middle-earth.refinery.unknown"), true);
            }
        }
    }

    private boolean intact(World world, Direction front) {
        for (int i = 0; i < parts.length; i++) {
            RefineryLayout.Part part = RefineryLayout.PARTS.get(i);
            BlockState now = world.getBlockState(RefineryLayout.at(pos, front, part));
            if (part.kind() == RefineryLayout.Kind.MOUTH ? !RefineryLayout.clear(now)
                : part.kind() != RefineryLayout.Kind.HEARTH && !(now.getBlock() instanceof RefineryPartBlock partBlock && partBlock.theme() == theme && RefineryPartBlock.cell(now) == i)) {
                return false;
            }
        }
        return true;
    }

    private void form(ServerWorld world, BlockState state, RefineryTheme found) {
        Direction front = state.get(RefineryHearthBlock.FACING);
        BlockPos potAt = RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(POT));
        CrucibleLoad built = world.getBlockEntity(potAt) instanceof CrucibleVesselBlockEntity vessel ? vessel.load() : null;
        changing = true;
        theme = found;
        for (int i : order(true)) {
            BlockPos at = RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(i));
            parts[i] = world.getBlockState(at);
            // the plate's item is kept for the restore rather than thrown out as the cell changes
            if (i == PLATE && world.getBlockEntity(at) instanceof PlateBlockEntity plate) {
                plateItem = plate.getStack().copy();
                plate.setStack(ItemStack.EMPTY);
            }
            world.setBlockState(at, RefineryPartBlock.of(found, i, front).with(RefineryPartBlock.LIT, i == BARS && fuelbox.hasFuel()), QUIET);
        }
        pouring = false;
        potless = false;
        world.setBlockState(pos, state.with(RefineryHearthBlock.FORMED, true).with(RefineryHearthBlock.THEME, found), Block.NOTIFY_ALL);
        relight(front);
        changing = false;
        if (built != null && !built.isEmpty()) {
            crucible.getHeldStacks().clear();
            melt = null;
            if (setIn(world, built) != null) {
                for (ItemStack input : built.inputs()) {
                    ItemScatterer.spawn(world, potAt.getX(), potAt.getY() + 1, potAt.getZ(), input.copy());
                }
                crucible.getHeldStacks().clear();
                if (built.storage() > 0 && setIn(world, built.withoutInputs()) != null) {
                    world.playSound(null, potAt, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.8F, 1.0F);
                }
            }
            markDirty();
        }
        sync();
    }

    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    /** Cells to swap: the plate before what it lies on when forming, after it when restoring. */
    private static List<Integer> order(boolean attachmentsFirst) {
        List<Integer> first = new ArrayList<>(), rest = new ArrayList<>();
        for (int i = 0; i < RefineryLayout.PARTS.size(); i++) {
            RefineryLayout.Kind kind = RefineryLayout.PARTS.get(i).kind();
            if (kind != RefineryLayout.Kind.HEARTH && kind != RefineryLayout.Kind.MOUTH) {
                (i == PLATE ? first : rest).add(i);
            }
        }
        if (attachmentsFirst) {
            first.addAll(rest);
            return first;
        }
        rest.addAll(first);
        return rest;
    }

    /** Puts the build back. */
    private void unform(ServerWorld world, @Nullable BlockPos broken, @Nullable PlayerEntity breaker) {
        Direction front = front();
        boolean lost = melt != null && liftRefusal() != null;
        CrucibleLoad kept = potless ? CrucibleLoad.EMPTY : takeOut();
        changing = true;
        List<BlockPos> restoredAt = new ArrayList<>();
        for (int i : order(false)) {
            BlockState original = parts[i] != null ? parts[i] : Blocks.AIR.getDefaultState();
            BlockPos at = RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(i));
            if (i == POT && at.equals(broken)) {
                CrucibleLoad left = kept.keptOnBreak(world, at);
                if (!original.isAir() && (breaker == null || !breaker.isCreative() && breaker.canHarvest(original))) {
                    ItemStack pot = new ItemStack(SmithingItems.CRUCIBLE);
                    if (!left.isEmpty()) {
                        pot.set(DataComponentTypesME.CRUCIBLE_LOAD, left);
                        pot.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, CrucibleTongsItem.carrySlow(left));
                    }
                    ItemScatterer.spawn(world, at.getX(), at.getY(), at.getZ(), pot);
                }
                continue;
            }
            if (at.equals(broken)) {
                if (!original.isAir() && (breaker == null || !breaker.isCreative() && breaker.canHarvest(original))) {
                    Block.dropStacks(original, world, at, null, breaker, breaker == null ? ItemStack.EMPTY : breaker.getMainHandStack());
                }
                continue;
            }
            BlockState now = world.getBlockState(at);
            if (now.getBlock() instanceof RefineryPartBlock && RefineryPartBlock.hearth(now, at).equals(pos)) {
                // quietly, so no block reshapes against cells still to come back; the neighbour pass below settles them
                world.setBlockState(at, restored(i, original), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                restoredAt.add(at);
                if (i == POT && world.getBlockEntity(at) instanceof CrucibleVesselBlockEntity vessel) {
                    vessel.setLoad(kept);
                }
                if (i == PLATE && world.getBlockEntity(at) instanceof PlateBlockEntity plate) {
                    plate.setStack(plateItem);
                    plateItem = ItemStack.EMPTY;
                }
            }
        }
        for (BlockPos at : restoredAt) {
            BlockState back = world.getBlockState(at);
            world.updateNeighbors(at, back.getBlock());
            back.updateNeighbors(world, at, Block.NOTIFY_ALL);
        }
        if (!plateItem.isEmpty()) {
            BlockPos plateAt = RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(PLATE));
            ItemScatterer.spawn(world, plateAt.getX(), plateAt.getY(), plateAt.getZ(), plateItem);
            plateItem = ItemStack.EMPTY;
        }
        Arrays.fill(parts, null);
        pouring = false;
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof RefineryHearthBlock) {
            world.setBlockState(pos, state.with(RefineryHearthBlock.FORMED, false), Block.NOTIFY_ALL);
        }
        theme = null;
        ItemScatterer.spawn(world, RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(BARS)), fuelbox.stacks());
        fuelbox.stacks().clear();
        BlockPos mouth = RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(MOUTH));
        ItemScatterer.spawn(world, RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(BASIN)), basin);
        basin.clear();
        if (!mould.isEmpty()) {
            ItemScatterer.spawn(world, mouth.getX(), mouth.getY(), mouth.getZ(), mould);
            mould = ItemStack.EMPTY;
        }
        melt = null;
        potless = false;
        relight(front);
        changing = false;
        for (ServerPlayerEntity player : nearby(world)) {
            player.sendMessage(Text.translatable(lost ? "message.middle-earth.refinery.melt_lost" : "message.middle-earth.refinery.broken"), true);
        }
        markDirty();
    }

    /** Has the light at every cell worked out afresh. */
    private void relight(Direction front) {
        if (world == null) {
            return;
        }
        for (RefineryLayout.Part part : RefineryLayout.PARTS) {
            world.getLightingProvider().checkBlock(RefineryLayout.at(pos, front, part));
        }
    }

    private BlockState restored(int i, BlockState original) {
        return original;
    }

    public void partBroken(BlockPos at, PlayerEntity player) {
        if (world instanceof ServerWorld serverWorld && formed() && !changing) {
            unform(serverWorld, at, player);
        }
    }

    public void partRemoved(BlockPos at) {
        if (world instanceof ServerWorld serverWorld && formed() && !changing) {
            unform(serverWorld, at, null);
        }
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world instanceof ServerWorld serverWorld && !changing && oldState.get(RefineryHearthBlock.FORMED)) {
            unform(serverWorld, null, null);
        }
        super.onBlockReplaced(pos, oldState);
    }

    /** Which control a click at this world point lands on, if any. */
    public @Nullable Control controlAt(Vec3d hit) {
        if (!formed()) {
            return null;
        }
        Vec3d p = RefineryLayout.toModel(pos, front(), hit);
        if (RefineryLayout.inside(p, RefineryShapes.PULL_CHAIN, 2)) {
            return Control.PULL_CHAIN;
        }
        if (RefineryLayout.inside(p, RefineryShapes.MOULD, 2.5)) {
            return Control.MOULD;
        }
        if (RefineryLayout.inside(p, RefineryShapes.BELLOWS, 1)) {
            return Control.BELLOWS;
        }
        return null;
    }

    public void use(Control control, ServerPlayerEntity player) {
        if (!(world instanceof ServerWorld serverWorld) || !formed()) {
            return;
        }
        long time = world.getTime();
        switch (control) {
            case PULL_CHAIN -> {
                if (time - pullAt < PULL_TICKS || time - lowerAt < SINK_END) {
                    return;
                }
                pull(serverWorld);
                if (melt == null && !pouring && crucible.melt() != null) {
                    begin(player);
                    sync();
                    return;
                }
                if (time - pourAt < POUR_TICKS || !mould.isEmpty() || melt == null) {
                    sync();
                    return;
                }
                if (!melt.pourable()) {
                    player.sendMessage(Text.translatable("message.middle-earth.refinery.pot_heating"), true);
                    sync();
                    return;
                }
                melt.startPouring();
                if (melt.left() <= 0) {
                    melt = null;
                    sync();
                    return;
                }
                pouring = true;
                pourAt = time;
                Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
                world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.ITEM_BUCKET_EMPTY_LAVA, SoundCategory.BLOCKS, 0.8F, 1.1F);
            }
            case BELLOWS -> {
                if (melt == null && !pouring && crucible.melt() != null) {
                    begin(player);
                    return;
                }
                pump();
            }
            case MOULD -> takeFromMould(serverWorld, player);
        }
        sync();
    }

    /** The finished piece goes into the mould: the ring, hot, or the next ingot. */
    private void fillMould() {
        if (melt == null) {
            return;
        }
        if (melt.mode == RefineryCrucible.Mode.RING) {
            melt.pour();
            var metal = melt.ringMetal();
            if (metal != null) {
                ItemStack ring = ToolItemsME.ring(metal, melt.purity(), melt.polarity);
                ring.set(DataComponentTypesME.RING_FORGING, RingForgingDataComponent.refined(melt.purity(), melt.polarity, melt.fea));
                ring.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(HOT));
                mould = ring;
            }
        } else {
            ItemStack ingot = melt.pour();
            // a powder (ithildin dust) cools as it leaves the mould, so it is never hot
            if (ingot != null && !melt.metal.isPowder()) {
                ingot.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(HOT));
            }
            mould = ingot == null ? ItemStack.EMPTY : ingot;
        }
        if (melt.left() <= 0) {
            melt = null;
        }
    }

    /** Hot pieces need tongs (bare hands get burnt and leave it); a cold one comes out by hand. */
    private void takeFromMould(ServerWorld world, ServerPlayerEntity player) {
        if (mould.isEmpty()) {
            return;
        }
        Vec3d at = RefineryLayout.toWorld(pos, front(), 56, 16, 24);
        if (RefineryTongsItem.isHot(mould)) {
            ItemStack tongs = RefineryTongsItem.emptyTongs(player);
            if (tongs == null) {
                RefineryTongsItem.burn(world, player);
                return;
            }
            if (!tongs.isOf(ToolItemsME.STEEL_SMITHING_TONGS)) {
                RefineryTongsItem.tooWeak(player);
                return;
            }
            RefineryTongsItem.hold(tongs, mould.copy());
            RefineryTongsItem.wear(player, tongs);
        } else {
            player.getInventory().offerOrDrop(mould.copy());
        }
        mould = ItemStack.EMPTY;
        world.playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.5F, 1.4F);
    }

    /** Right-click on the basin: as many quenched nuggets as fit go to the player; the rest stay. */
    public void collectBasin(ServerPlayerEntity player) {
        if (!formed() || world == null) {
            return;
        }
        boolean took = false;
        for (ItemStack stack : basin) {
            if (!stack.isEmpty()) {
                int before = stack.getCount();
                player.getInventory().insertStack(stack);
                took |= stack.getCount() != before;
            }
        }
        if (took) {
            world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 0.5F, 1.4F);
            sync();
        }
    }

    /** Starts the melt from the pot's load, for a player who knows "Of Metals Refined" and has the levels a ring costs. */
    public void begin(ServerPlayerEntity player) {
        if (!(world instanceof ServerWorld serverWorld) || !formed() || potless || melt != null || pouring) {
            return;
        }
        RefineryCrucible.Melt load = crucible.melt();
        if (load == null) {
            return;
        }
        Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
        if (!knows(player)) {
            world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.3F, 0.5F);
            serverWorld.spawnParticles(ParticleTypes.SMOKE, pot.x, pot.y, pot.z, 4, 0.15, 0.05, 0.15, 0.01);
            return;
        }
        int cost = RefineryMelt.fea(load);
        if (!player.isCreative() && player.experienceLevel < cost) {
            world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.7F, 0.9F);
            serverWorld.spawnParticles(ParticleTypes.LARGE_SMOKE, pot.x, pot.y, pot.z, 8, 0.2, 0.1, 0.2, 0.02);
            serverWorld.spawnParticles(ParticleTypes.LAVA, pot.x, pot.y, pot.z, 2, 0.1, 0.05, 0.1, 0.0);
            return;
        }
        if (!player.isCreative() && cost > 0) {
            player.addExperienceLevels(-cost);
        }
        List<MetalTypes> metals = new ArrayList<>();
        for (int i = 0; i < RefineryCrucible.METALS; i++) {
            MetalTypes metal = RefineryCrucible.metalOf(crucible.getStack(i));
            if (metal != null) {
                metals.add(metal);
            }
        }
        lowerAt = serverWorld.getTime();
        melt = RefineryMelt.begin(load, metals, crucible.alloyCount(), crucible.hasOre(), crucible.getStack(RefineryCrucible.METALS),
            crucible.getStack(RefineryCrucible.METALS + 1), cost, serverWorld.getTime(), serverWorld.random);
        if (load.mode() != RefineryCrucible.Mode.RING) {
            payMeltXp(serverWorld, pot);
        }
        changing = true;
        crucible.getHeldStacks().clear();
        changing = false;
        world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.BLOCK_FIRE_AMBIENT, SoundCategory.BLOCKS, 1.0F, 0.8F);
        player.sendMessage(Text.translatable("message.middle-earth.refinery.begun"), true);
        sync();
    }

    /** Melt xp, paid once as the pieces go molten: only raw metal and ore earn it, never metal that was molten before. */
    private void payMeltXp(ServerWorld world, Vec3d at) {
        int raw = 0;
        for (int i = 0; i < RefineryCrucible.METALS; i++) {
            ItemStack stack = crucible.getStack(i);
            MetalTypes metal = RefineryCrucible.metalOf(stack);
            if (metal != null && !stack.isOf(metal.getIngot()) && !stack.isOf(metal.getNugget()) && !stack.isOf(Items.COPPER_NUGGET)) {
                raw++;
            }
        }
        float xp = XP_PER_INGOT * raw;
        int whole = (int) xp + (world.random.nextFloat() < xp - (int) xp ? 1 : 0);
        if (whole > 0) {
            ExperienceOrbEntity.spawn(world, at, whole);
        }
    }

    private void tickMelt(ServerWorld world) {
        double dt = 0.05;
        boolean fire = burnFuel(world, dt);
        melt.stepHeat(dt, fire);
        RefineryMelt.Band cleared = melt.work(dt, world.getTime());
        if (cleared != null) {
            slag(cleared, world.getTime());
            Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
            world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.BLOCK_LAVA_POP, SoundCategory.BLOCKS, 0.8F, 0.9F);
            sync();
        } else if (melt.takeRuined()) {
            Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
            world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.BLOCKS, 1.0F, 0.6F);
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, pot.x, pot.y + 0.2, pot.z, 12, 0.2, 0.1, 0.2, 0.02);
            sync();
        } else if (world.getTime() % SYNC_EVERY == 0) {
            sync();
        }
    }

    /** Pays for {@code dt} seconds of fire from the fuelbox, an item at a time; false once there is nothing left to burn. */
    private boolean burnFuel(ServerWorld world, double dt) {
        double left = melt.fuel() - melt.burn(dt);
        while (left <= 0) {
            ItemStack taken = ItemStack.EMPTY;
            int slot = 0;
            for (int i = 0; i < RefineryFuelbox.SIZE && taken.isEmpty(); i++) {
                if (RefineryFuelbox.isFuel(world, fuelbox.getStack(i))) {
                    taken = fuelbox.removeStack(i, 1);
                    slot = i;
                }
            }
            if (taken.isEmpty()) {
                melt.fuel(0);
                return false;
            }
            left += RefineryFuelbox.worth(world, taken);
            ItemStack remainder = taken.getRecipeRemainder();
            if (!remainder.isEmpty()) {
                if (fuelbox.getStack(slot).isEmpty()) {
                    fuelbox.setStack(slot, remainder);
                } else {
                    Vec3d at = Vec3d.ofCenter(RefineryLayout.at(pos, front(), RefineryLayout.PARTS.get(BARS)));
                    ItemScatterer.spawn(world, at.x, at.y, at.z, remainder);
                }
            }
        }
        melt.fuel(left);
        return true;
    }

    /** The cleared band's nuggets roll down the slag spout into the basin, a stack of each kind at most. */
    private void slag(RefineryMelt.Band band, long now) {
        ItemStack nuggets = RefineryMelt.slag(band);
        if (nuggets.isEmpty()) {
            return;
        }
        slagAt = now;
        slagCount = nuggets.getCount();
        slagItem = nuggets.copyWithCount(1);
        for (int i = 0; i < basin.size() && !nuggets.isEmpty(); i++) {
            ItemStack in = basin.get(i);
            if (in.isEmpty()) {
                basin.set(i, nuggets.copy());
                nuggets = ItemStack.EMPTY;
            } else if (ItemStack.areItemsAndComponentsEqual(in, nuggets)) {
                in.setCount(Math.min(in.getMaxCount(), in.getCount() + nuggets.getCount()));
                nuggets = ItemStack.EMPTY;
            }
        }
    }

    private void pull(ServerWorld world) {
        pullAt = world.getTime();
        Vec3d at = RefineryLayout.toWorld(pos, front(), 45, 27, 38.5);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.8F, 0.7F);
    }

    /** One bellows stroke: a puff of draft into a running melt, else just the puff. */
    public void pump() {
        if (world == null || world.isClient() || !formed() || world.getTime() - pumpAt < PUMP_TICKS) {
            return;
        }
        pumpAt = world.getTime();
        if (melt != null) {
            melt.puff(melt.fuel() > 0);
        }
        Vec3d bellows = RefineryLayout.toWorld(pos, front(), 40, 4, 56);
        world.playSound(null, bellows.x, bellows.y, bellows.z, SoundsME.BELLOWS_PUSH, SoundCategory.BLOCKS, 2.0F, 1.0F);
        sync();
    }

    private void sync() {
        markDirty();
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }
    }

    /** Use with an empty hand: try to form, else name the next missing part. */
    public void report(ServerPlayerEntity player) {
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }
        check(serverWorld, getCachedState(), player);
        BlockState state = serverWorld.getBlockState(pos);
        if (!(state.getBlock() instanceof RefineryHearthBlock) || state.get(RefineryHearthBlock.FORMED)) {
            return;
        }
        Direction front = state.get(RefineryHearthBlock.FACING);
        if (!RefineryLayout.loaded(serverWorld, pos, front)) {
            return;
        }
        RefineryTheme found = RefineryLayout.theme(serverWorld, pos, front);
        RefineryTheme shown = found != null ? found : state.get(RefineryHearthBlock.THEME);
        List<RefineryLayout.Part> missing = RefineryLayout.missing(serverWorld, pos, front, shown);
        if (missing.isEmpty()) {
            return;
        }
        RefineryLayout.Part next = missing.getFirst();
        Text where = Text.translatable("message.middle-earth.refinery.where." + next.where());
        Text message;
        if (next.kind() == RefineryLayout.Kind.MOUTH) {
            message = Text.translatable("message.middle-earth.refinery.clear", where);
        } else {
            BlockState wanted = RefineryLayout.wanted(next, shown, front);
            Text name = wanted == null ? Text.empty() : wanted.getBlock().getName();
            message = Text.translatable("message.middle-earth.refinery.next", name, where, missing.size());
        }
        player.sendMessage(message, true);
    }

    private static boolean knows(ServerPlayerEntity player) {
        return RingKnowledge.knows(player, RingLorePageRegistry.METALS_REFINED);
    }

    private List<ServerPlayerEntity> nearby(ServerWorld world) {
        double reach = SMITH_REACH * SMITH_REACH;
        return world.getPlayers(player -> !player.isSpectator() && player.squaredDistanceTo(pos.toCenterPos()) <= reach);
    }

    private @Nullable ServerPlayerEntity nearestSmith(ServerWorld world) {
        ServerPlayerEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (ServerPlayerEntity player : nearby(world)) {
            double distance = player.squaredDistanceTo(pos.toCenterPos());
            if (knows(player) && distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        forClient = true;
        try {
            return createNbt(registries);
        } finally {
            forClient = false;
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (theme != null) {
            view.put("theme", RefineryTheme.CODEC, theme);
        }
        List<BlockState> kept = new ArrayList<>();
        for (BlockState part : parts) {
            kept.add(part == null ? Blocks.AIR.getDefaultState() : part);
        }
        if (!forClient) {
            view.put("parts", BlockState.CODEC.listOf(), kept);
        }
        view.putBoolean("pouring", pouring);
        view.putBoolean("potless", potless);
        view.put("mould", ItemStack.OPTIONAL_CODEC, mould);
        view.put("plate_item", ItemStack.OPTIONAL_CODEC, plateItem);
        Inventories.writeData(view.get("basin"), basin);
        view.putLong("slag_at", slagAt);
        view.putInt("slag_count", slagCount);
        view.put("slag_item", ItemStack.OPTIONAL_CODEC, slagItem);
        if (melt != null) {
            melt.write(view);
        }
        view.putLong("pump_at", pumpAt);
        view.putLong("pour_at", pourAt);
        view.putLong("pull_at", pullAt);
        view.putLong("lower_at", lowerAt);
        Inventories.writeData(view.get("fuelbox"), fuelbox.stacks());
        Inventories.writeData(view.get("crucible"), crucible.getHeldStacks());
        view.put("shown_at", Codec.LONG.listOf(), Arrays.stream(shownAt).boxed().toList());
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        theme = view.read("theme", RefineryTheme.CODEC).orElse(null);
        Arrays.fill(parts, null);
        List<BlockState> kept = view.read("parts", BlockState.CODEC.listOf()).orElse(List.of());
        for (int i = 0; i < Math.min(kept.size(), parts.length); i++) {
            parts[i] = kept.get(i).isAir() ? null : kept.get(i);
        }
        pouring = view.getBoolean("pouring", false);
        potless = view.getBoolean("potless", false);
        mould = view.read("mould", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        plateItem = view.read("plate_item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        basin.clear();
        Inventories.readData(view.getReadView("basin"), basin);
        slagAt = view.getLong("slag_at", -1000);
        slagCount = view.getInt("slag_count", 0);
        slagItem = view.read("slag_item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        melt = RefineryMelt.read(view);
        pumpAt = view.getLong("pump_at", -100);
        pourAt = view.getLong("pour_at", -1000);
        pullAt = view.getLong("pull_at", -100);
        lowerAt = view.getLong("lower_at", -1000);
        fuelbox.stacks().clear();
        Inventories.readData(view.getReadView("fuelbox"), fuelbox.stacks());
        crucible.getHeldStacks().clear();
        Inventories.readData(view.getReadView("crucible"), crucible.getHeldStacks());
        List<Long> shown = view.read("shown_at", Codec.LONG.listOf()).orElse(List.of());
        for (int i = 0; i < shownAt.length; i++) {
            shownAt[i] = i < shown.size() ? shown.get(i) : 0;
        }
    }
}
