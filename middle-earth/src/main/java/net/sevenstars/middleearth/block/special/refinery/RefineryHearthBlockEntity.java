package net.sevenstars.middleearth.block.special.refinery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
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
import net.sevenstars.middleearth.features.smithing.SmithingRecipes;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.gui.refinery.RefineryCrucibleScreenHandler;
import net.sevenstars.middleearth.gui.refinery.RefineryFuelboxScreenHandler;
import org.jetbrains.annotations.Nullable;
import net.minecraft.recipe.Ingredient;

/**
 * The refinery's controller. Unformed, it re-checks the build once a second and forms it when whole and a player who
 * knows "Of Metals Refined" is near: every cell is swapped for a {@link RefineryPartBlock} and the replaced blocks are
 * kept here. Formed, it runs the controls (levers, bellows, pour and mould) and puts the blocks back when any part goes.
 * Control state is timestamped in world ticks and synced so the client can animate it.
 */
public class RefineryHearthBlockEntity extends BlockEntity {
    public enum Control { POUR_LEVER, BELLOWS, MOULD }

    /** A bellows stroke, and the shortest gap between puffs when the use key is held. */
    public static final int PUMP_TICKS = 12;
    public static final int LEVER_TICKS = 4;
    // the pour, in ticks from the pull: the pot tips over TIP, holds, then returns; metal runs from STREAM_START to STREAM_END
    public static final int TIP = 20, HOLD_END = 60, POUR_TICKS = 80, STREAM_START = 18, STREAM_END = 62;
    public static final float POT_TILT = 0.45F;
    // when a band clears its slag nuggets leave the spout NUGGET_GAP ticks apart, and live NUGGET_LIFE ticks
    public static final int NUGGET_GAP = 12, NUGGET_LIFE = 70;
    private static final int SYNC_EVERY = 5, BASIN_TYPES = 6;
    private static final int SLIDE = 26;
    private static final double WATER = 10, BASIN_FLOOR = 3;
    /** Age at which a nugget drops into the basin water. */
    public static final int NUGGET_SPLASH = splashAge();
    private static final int CHECK_EVERY = 20;
    private static final int NAG_EVERY = 200;
    private static final double SMITH_REACH = 8;
    private static final int HOT = 100;
    private static final int POUR = RefineryLayout.index(RefineryLayout.Kind.POUR_LEVER);
    private static final int PLATE = RefineryLayout.index(RefineryLayout.Kind.PLATE);
    private static final int CHIMNEY = RefineryLayout.index(RefineryLayout.Kind.CHIMNEY);
    private static final int BARS = RefineryLayout.index(RefineryLayout.Kind.BARS);
    private static final int MOUTH = RefineryLayout.index(RefineryLayout.Kind.MOUTH);
    private static final int BASIN = RefineryLayout.index(RefineryLayout.Kind.CAULDRON);

    private final BlockState[] parts = new BlockState[RefineryLayout.PARTS.size()];
    private @Nullable RefineryTheme theme;
    private long nextNag;
    private boolean changing;
    private boolean relit;

    private boolean pouring;
    private long pumpAt = -100, pourAt = -1000;
    private @Nullable RefineryMelt melt;
    /** What the last pour left in the mould: a hot ring or an ingot. */
    private ItemStack mould = ItemStack.EMPTY;
    /** Quenched slag nuggets in the basin, a stack per kind at most. */
    private final DefaultedList<ItemStack> basin = DefaultedList.ofSize(BASIN_TYPES, ItemStack.EMPTY);
    private long slagAt = -1000;
    private int slagCount;
    private ItemStack slagItem = ItemStack.EMPTY;
    /** Set while building the client's copy, which leaves out what only the server needs. */
    private boolean forClient;

    private final RefineryFuelbox fuelbox = new RefineryFuelbox(this::fuelboxChanged, this::canUseStores);
    private final RefineryCrucible crucible = new RefineryCrucible(this::crucibleChanged, this::canUseStores, this::alloys);

    public RefineryHearthBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistryME.REFINERY_HEARTH, pos, state);
    }

    /** The fuel store; only usable, and only fed by hoppers, while the refinery is formed. */
    public @Nullable RefineryFuelbox fuelbox() {
        return formed() ? fuelbox : null;
    }

    private boolean canUseStores(PlayerEntity player) {
        return world != null && world.getBlockEntity(pos) == this && formed()
            && player.squaredDistanceTo(pos.toCenterPos()) <= SMITH_REACH * SMITH_REACH;
    }

    private void fuelboxChanged() {
        markDirty();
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

    /** The pot's load before a melt; only usable while the refinery is formed. */
    public @Nullable RefineryCrucible crucible() {
        return formed() ? crucible : null;
    }

    /** What the pot holds, for drawing it; empty while unformed. */
    public RefineryCrucible contents() {
        return crucible;
    }

    /** ME's forge alloys (every alloying recipe with more than one ingredient that gives a real metal); server only. */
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
        if (!(world instanceof ServerWorld serverWorld)) {
            return List.of();
        }
        List<AlloyingRecipe> found = new ArrayList<>();
        for (RecipeEntry<AlloyingRecipe> entry : serverWorld.getRecipeManager().getAllOfType(SmithingRecipes.FORGE)) {
            AlloyingRecipe recipe = entry.value();
            MetalTypes metal = RefineryCrucible.metal(recipe.getAlloyResult());
            if (recipe.inputs.size() > 1 && metal != null && metal != MetalTypes.CHICKEN_NUGGY && metal != MetalTypes.EMPTY
                && !meltDown(recipe, metal)) {
                found.add(recipe);
            }
        }
        return found;
    }

    private void crucibleChanged() {
        if (!changing) {
            sync();
        }
    }

    public void openCrucible(ServerPlayerEntity player) {
        if (melt != null) {
            player.sendMessage(Text.translatable("message.middle-earth.refinery.too_hot"), true);
        } else if (formed()) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, inventory, user) ->
                new RefineryCrucibleScreenHandler(syncId, inventory, crucible, this::begin), Text.translatable("container.middle-earth.refinery_crucible")));
        }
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

    /** How far the pot is tipped, 0..1, {@code poured} ticks after the pull. */
    public static float tilt(float poured) {
        if (poured < 0 || poured >= POUR_TICKS) {
            return 0;
        }
        if (poured < TIP) {
            return ease(poured / TIP);
        }
        return poured < HOLD_END ? 1 : 1 - ease((poured - HOLD_END) / (POUR_TICKS - HOLD_END));
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    public static boolean streaming(float poured) {
        return poured >= STREAM_START && poured < STREAM_END;
    }

    /** Ticks after a band clears at which its slag nugget {@code k} leaves the spout. */
    public static int slagStart(int k) {
        return k * NUGGET_GAP;
    }

    /**
     * Where a slag nugget is {@code age} ticks after it leaves the spout, in model pixels: it slides down the 22.5 degree
     * spout, drops in an arc into the basin and sinks to the floor.
     */
    public static Vec3d nuggetAt(float age) {
        double y0 = 22.5, z0 = 8;
        double y1 = 21 - 14 * Math.sin(Math.toRadians(22.5)) + 1.5, z1 = 8 - 14 * Math.cos(Math.toRadians(22.5));
        if (age < SLIDE) {
            double k = age / SLIDE;
            return new Vec3d(24, y0 + (y1 - y0) * k, z0 + (z1 - z0) * k);
        }
        double t = Math.min(age - SLIDE, NUGGET_SPLASH - SLIDE);
        double y = y1 - 0.0625 * t * t, z = z1 - 0.3 * t;
        if (age > NUGGET_SPLASH) {
            y = Math.max(BASIN_FLOOR, WATER - 0.2 * (age - NUGGET_SPLASH));
        }
        return new Vec3d(24, y, z);
    }

    private static int splashAge() {
        double y1 = 21 - 14 * Math.sin(Math.toRadians(22.5)) + 1.5;
        return SLIDE + (int) Math.ceil(Math.sqrt((y1 - WATER) / 0.0625));
    }

    private boolean formed() {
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
        long poured = time - hearth.pourAt;
        if (streaming(poured) && poured % 6 == 0) {
            // the pot's lip where the metal leaves it, with the pot tipped
            Vec3d lip = RefineryLayout.toWorld(pos, front, 35, 24, 24 + (world.random.nextDouble() - 0.5) * 3);
            Vec3d out = RefineryLayout.toWorld(BlockPos.ORIGIN, front, 24 + (world.random.nextDouble() - 0.3) * 0.3, 0,
                24 + (world.random.nextDouble() - 0.5) * 0.3).subtract(0.5, 0, 0.5);
            world.addParticleClient(ParticleTypeRegistryME.MOLTEN_SPARK, lip.x, lip.y, lip.z, out.x, 0.03 + world.random.nextDouble() * 0.02, out.z);
        }
        if (hearth.melt != null) {
            // the client runs the same heat model between the server's corrections
            BlockState bars = world.getBlockState(RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(BARS)));
            boolean fire = bars.getBlock() instanceof RefineryPartBlock && bars.get(RefineryPartBlock.LIT);
            hearth.melt.stepHeat(0.05, fire);
            hearth.melt.work(0.05, time);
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
        // the chimney smokes while the fire in the fuelbox burns
        BlockState bars = world.getBlockState(RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(BARS)));
        if (bars.getBlock() instanceof RefineryPartBlock && bars.get(RefineryPartBlock.LIT)) {
            chimneySmoke(world, RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(CHIMNEY)));
        }
        if (!hearth.mould.isEmpty() && time % 8 == 0) {
            Vec3d mould = RefineryLayout.toWorld(pos, front, 56 + (world.random.nextDouble() - 0.5) * 5, 12.5,
                24 + (world.random.nextDouble() - 0.5) * 5);
            world.addParticleClient(ParticleTypes.SMOKE, mould.x, mould.y, mould.z, 0, 0.02, 0);
        }
    }

    /**
     * ME's chimney smoke and crackle at its rate, but rising from the flue's mouth: the 6px opening at the top of the
     * cell, not from mid-block as the free-standing chimney does, which left puffs inside the model.
     */
    private static void chimneySmoke(World world, BlockPos chimney) {
        var random = world.random;
        if (random.nextInt(400) == 0) {
            world.playSoundClient(chimney.getX() + 0.5, chimney.getY() + 0.5, chimney.getZ() + 0.5, SoundEvents.BLOCK_CAMPFIRE_CRACKLE,
                SoundCategory.BLOCKS, 0.5F + random.nextFloat(), random.nextFloat() * 0.7F + 0.6F, false);
        }
        if (random.nextFloat() < 0.11F) {
            for (int i = random.nextInt(2) + 2; i > 0; i--) {
                world.addImportantParticleClient(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true,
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
        changing = true;
        theme = found;
        for (int i : order(true)) {
            BlockPos at = RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(i));
            parts[i] = world.getBlockState(at);
            world.setBlockState(at, RefineryPartBlock.of(found, i, front).with(RefineryPartBlock.LIT, i == BARS && fuelbox.hasFuel()), QUIET);
        }
        pouring = false;
        world.setBlockState(pos, state.with(RefineryHearthBlock.FORMED, true).with(RefineryHearthBlock.THEME, found), Block.NOTIFY_ALL);
        relight(front);
        changing = false;
        sync();
    }

    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    /** Cells to swap: the levers and plate before what they hang on when forming, after it when restoring. */
    private static List<Integer> order(boolean attachmentsFirst) {
        List<Integer> first = new ArrayList<>(), rest = new ArrayList<>();
        for (int i = 0; i < RefineryLayout.PARTS.size(); i++) {
            RefineryLayout.Kind kind = RefineryLayout.PARTS.get(i).kind();
            if (kind != RefineryLayout.Kind.HEARTH && kind != RefineryLayout.Kind.MOUTH) {
                (i == POUR || i == PLATE ? first : rest).add(i);
            }
        }
        if (attachmentsFirst) {
            first.addAll(rest);
            return first;
        }
        rest.addAll(first);
        return rest;
    }

    /** Puts the build back. {@code broken} is a cell being broken: it is not restored, its block drops instead. */
    private void unform(ServerWorld world, @Nullable BlockPos broken, @Nullable PlayerEntity breaker) {
        Direction front = front();
        changing = true;
        for (int i : order(false)) {
            BlockState original = parts[i] != null ? parts[i] : Blocks.AIR.getDefaultState();
            BlockPos at = RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(i));
            if (at.equals(broken)) {
                // the cell gives back what it was built from, if the tool used could have mined that block
                if (!original.isAir() && (breaker == null || !breaker.isCreative() && breaker.canHarvest(original))) {
                    Block.dropStacks(original, world, at, null, breaker, breaker == null ? ItemStack.EMPTY : breaker.getMainHandStack());
                }
                continue;
            }
            BlockState now = world.getBlockState(at);
            if (now.getBlock() instanceof RefineryPartBlock && RefineryPartBlock.hearth(now, at).equals(pos)) {
                world.setBlockState(at, restored(i, original), Block.NOTIFY_ALL);
            }
        }
        Arrays.fill(parts, null);
        pouring = false;
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof RefineryHearthBlock) {
            world.setBlockState(pos, state.with(RefineryHearthBlock.FORMED, false), Block.NOTIFY_ALL);
        }
        theme = null;
        // the fuel spills out of the fuelbox
        ItemScatterer.spawn(world, RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(BARS)), fuelbox.stacks());
        fuelbox.stacks().clear();
        // and the pot's load out of its mouth; a running melt is lost, the basin's nuggets and the mould's piece drop
        BlockPos mouth = RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(MOUTH));
        ItemScatterer.spawn(world, mouth, crucible.getHeldStacks());
        crucible.getHeldStacks().clear();
        ItemScatterer.spawn(world, RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(BASIN)), basin);
        basin.clear();
        if (!mould.isEmpty()) {
            ItemScatterer.spawn(world, mouth.getX(), mouth.getY(), mouth.getZ(), mould);
            mould = ItemStack.EMPTY;
        }
        boolean lost = melt != null;
        melt = null;
        relight(front);
        changing = false;
        for (ServerPlayerEntity player : nearby(world)) {
            player.sendMessage(Text.translatable(lost ? "message.middle-earth.refinery.melt_lost" : "message.middle-earth.refinery.broken"), true);
        }
        markDirty();
    }

    /**
     * Has the light at every cell worked out afresh. Swapping blocks that give off no light never does this on its own,
     * so light saved there earlier (an old build made the Hearth and pot glow) would otherwise stay for good.
     */
    private void relight(Direction front) {
        if (world == null) {
            return;
        }
        for (RefineryLayout.Part part : RefineryLayout.PARTS) {
            world.getLightingProvider().checkBlock(RefineryLayout.at(pos, front, part));
        }
    }

    private BlockState restored(int i, BlockState original) {
        if (original.isOf(Blocks.LEVER) && i == POUR) {
            return original.with(LeverBlock.POWERED, false);
        }
        return original;
    }

    private static boolean powered(@Nullable BlockState lever) {
        return lever != null && lever.contains(LeverBlock.POWERED) && lever.get(LeverBlock.POWERED);
    }

    public void partBroken(BlockPos at, PlayerEntity player) {
        if (world instanceof ServerWorld serverWorld && formed() && !changing) {
            unform(serverWorld, at, player);
        }
    }

    /** A part's block went some other way (explosion, command). */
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
        if (RefineryLayout.inside(p, RefineryShapes.POUR_LEVER, 3)) {
            return Control.POUR_LEVER;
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
            case POUR_LEVER -> {
                // one pull tips the pot for a whole pour; the lever springs back with it. Only a running melt pours.
                lever(serverWorld, POUR, true);
                if (time - pourAt < POUR_TICKS || !mould.isEmpty() || melt == null) {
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
                // the first puff at a loaded, cold pot asks to begin (the crucible screen holds the Begin button)
                if (melt == null && !pouring && crucible.melt() != null) {
                    openCrucible(player);
                    return;
                }
                pump();
            }
            case MOULD -> takeFromMould(serverWorld, player);
        }
        sync();
    }

    /** The finished piece goes into the mould: the ring, hot, or the next ingot. Once all are poured the melt is over. */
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
            if (ingot != null) {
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
        Vec3d at = RefineryLayout.toWorld(pos, front(), 56, 12, 24);
        if (RefineryTongsItem.isHot(mould)) {
            ItemStack tongs = RefineryTongsItem.emptyTongs(player);
            if (tongs == null) {
                RefineryTongsItem.burn(world, player);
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
        if (!(world instanceof ServerWorld serverWorld) || !formed() || melt != null || pouring) {
            return;
        }
        RefineryCrucible.Melt load = crucible.melt();
        if (load == null) {
            return;
        }
        if (!knows(player)) {
            player.sendMessage(Text.translatable("message.middle-earth.refinery.unknown"), true);
            return;
        }
        int cost = RefineryMelt.fea(load);
        if (!player.isCreative() && player.experienceLevel < cost) {
            player.sendMessage(Text.translatable("message.middle-earth.refinery.need_levels", cost), true);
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
        melt = RefineryMelt.begin(load, metals, crucible.alloyCount(), crucible.hasOre(), crucible.getStack(RefineryCrucible.METALS),
            crucible.getStack(RefineryCrucible.METALS + 1), cost, serverWorld.getTime(), serverWorld.random);
        changing = true;
        crucible.getHeldStacks().clear();
        changing = false;
        player.closeHandledScreen();
        Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
        world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.BLOCK_FIRE_AMBIENT, SoundCategory.BLOCKS, 1.0F, 0.8F);
        player.sendMessage(Text.translatable("message.middle-earth.refinery.begun"), true);
        sync();
    }

    private void tickMelt(ServerWorld world) {
        double dt = 0.05;
        boolean fire = burnFuel(dt);
        melt.stepHeat(dt, fire);
        RefineryMelt.Band cleared = melt.work(dt, world.getTime());
        if (cleared != null) {
            slag(cleared, world.getTime());
            Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
            world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.BLOCK_LAVA_POP, SoundCategory.BLOCKS, 0.8F, 0.9F);
            sync();
        } else if (melt.takeRuined()) {
            // the round burnt: the metal spits and the impurity stays
            Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
            world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.BLOCKS, 1.0F, 0.6F);
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, pot.x, pot.y + 0.2, pot.z, 12, 0.2, 0.1, 0.2, 0.02);
            sync();
        } else if (world.getTime() % SYNC_EVERY == 0) {
            sync();
        }
    }

    /** Pays for {@code dt} seconds of fire from the fuelbox, an item at a time; false once there is nothing left to burn. */
    private boolean burnFuel(double dt) {
        double left = melt.fuel() - melt.burn(dt);
        while (left <= 0) {
            ItemStack taken = ItemStack.EMPTY;
            for (int i = 0; i < RefineryFuelbox.SIZE && taken.isEmpty(); i++) {
                if (!fuelbox.getStack(i).isEmpty()) {
                    taken = fuelbox.removeStack(i, 1);
                }
            }
            if (taken.isEmpty()) {
                melt.fuel(0);
                return false;
            }
            left += RefineryFuelbox.worth(taken);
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

    private void lever(ServerWorld world, int cell, boolean on) {
        BlockPos at = RefineryLayout.at(pos, front(), RefineryLayout.PARTS.get(cell));
        world.playSound(null, at, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.3F, on ? 0.6F : 0.5F);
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
        // the client never needs the kept blocks or the fuel, and this goes out several times a second during a melt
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
        view.put("mould", ItemStack.OPTIONAL_CODEC, mould);
        Inventories.writeData(view.get("basin"), basin);
        view.putLong("slag_at", slagAt);
        view.putInt("slag_count", slagCount);
        view.put("slag_item", ItemStack.OPTIONAL_CODEC, slagItem);
        if (melt != null) {
            melt.write(view);
        }
        view.putLong("pump_at", pumpAt);
        view.putLong("pour_at", pourAt);
        if (!forClient) {
            Inventories.writeData(view.get("fuelbox"), fuelbox.stacks());
        }
        Inventories.writeData(view.get("crucible"), crucible.getHeldStacks());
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
        mould = view.read("mould", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        basin.clear();
        Inventories.readData(view.getReadView("basin"), basin);
        slagAt = view.getLong("slag_at", -1000);
        slagCount = view.getInt("slag_count", 0);
        slagItem = view.read("slag_item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        melt = RefineryMelt.read(view);
        pumpAt = view.getLong("pump_at", -100);
        pourAt = view.getLong("pour_at", -1000);
        fuelbox.stacks().clear();
        Inventories.readData(view.getReadView("fuelbox"), fuelbox.stacks());
        crucible.getHeldStacks().clear();
        Inventories.readData(view.getReadView("crucible"), crucible.getHeldStacks());
    }
}
