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
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.special.fireBlocks.ChimneyBlock;
import net.sevenstars.middleearth.block.special.fireBlocks.ToggleableFireBlockEntity;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.items.rings.RingKnowledge;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingMetalRegistry;
import net.sevenstars.middleearth.sound.SoundsME;
import org.jetbrains.annotations.Nullable;

/**
 * The refinery's controller. Unformed, it re-checks the build once a second and forms it when whole and a player who
 * knows "Of Metals Refined" is near: every cell is swapped for a {@link RefineryPartBlock} and the replaced blocks are
 * kept here. Formed, it runs the controls (levers, bellows, pour and mould) and puts the blocks back when any part goes.
 * Control state is timestamped in world ticks and synced so the client can animate it.
 */
public class RefineryHearthBlockEntity extends BlockEntity {
    public enum Control { POUR_LEVER, BELLOWS, MOULD }

    public static final int PUMP_TICKS = 30;
    public static final int LEVER_TICKS = 4;
    // the pour, in ticks from the pull: the pot tips over TIP, holds, then returns; metal runs from STREAM_START to STREAM_END
    public static final int TIP = 20, HOLD_END = 60, POUR_TICKS = 80, STREAM_START = 18, STREAM_END = 62;
    public static final float POT_TILT = 0.45F;
    // slag nuggets leave the spout every NUGGET_GAP ticks while the metal runs, and live NUGGET_LIFE ticks
    public static final int NUGGET_GAP = 12, NUGGET_LIFE = 70;
    private static final int SLIDE = 26;
    private static final double WATER = 10, BASIN_FLOOR = 3;
    /** Age at which a nugget drops into the basin water. */
    public static final int NUGGET_SPLASH = splashAge();
    private static final int CHECK_EVERY = 20;
    private static final int NAG_EVERY = 200;
    private static final double SMITH_REACH = 8;
    private static final int RING_PURITY = 60;
    private static final int HOT = 100;
    private static final int POUR = RefineryLayout.index(RefineryLayout.Kind.POUR_LEVER);
    private static final int PLATE = RefineryLayout.index(RefineryLayout.Kind.PLATE);
    private static final int CHIMNEY = RefineryLayout.index(RefineryLayout.Kind.CHIMNEY);

    private final BlockState[] parts = new BlockState[RefineryLayout.PARTS.size()];
    private @Nullable RefineryTheme theme;
    private long nextNag;
    private boolean changing;
    private boolean relit;

    private boolean pouring, mouldFull;
    private long pumpAt = -100, pourAt = -1000;

    public RefineryHearthBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistryME.REFINERY_HEARTH, pos, state);
    }

    public @Nullable RefineryTheme theme() {
        return theme;
    }

    public boolean pouring() {
        return pouring;
    }

    public boolean mouldFull() {
        return mouldFull;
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

    /** Ticks after the pull at which nugget {@code k} leaves the spout. */
    public static int nuggetStart(int k) {
        return STREAM_START + k * NUGGET_GAP;
    }

    public static int nuggets() {
        return (STREAM_END - STREAM_START + NUGGET_GAP - 1) / NUGGET_GAP;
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
            hearth.mouldFull = true;
            world.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.4F, 1.6F);
            hearth.sync();
        }
        if (Math.floorMod(world.getTime() + pos.asLong(), CHECK_EVERY) == 0) {
            hearth.check(serverWorld, state, null);
        }
    }

    /** Smoke, sparks and splashes the refinery gives off; client only. */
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
        for (int k = 0; k < nuggets(); k++) {
            if (poured == nuggetStart(k) + NUGGET_SPLASH) {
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
        // the chimney keeps smoking as the ME chimney it was built from does, if that was lit
        BlockState chimney = hearth.parts[CHIMNEY];
        if (chimney != null && chimney.contains(ChimneyBlock.LIT) && chimney.get(ChimneyBlock.LIT)) {
            ToggleableFireBlockEntity.clientTick(world, RefineryLayout.at(pos, front, RefineryLayout.PARTS.get(CHIMNEY)), chimney, null);
        }
        if (hearth.mouldFull && time % 8 == 0) {
            Vec3d mould = RefineryLayout.toWorld(pos, front, 56 + (world.random.nextDouble() - 0.5) * 5, 12.5,
                24 + (world.random.nextDouble() - 0.5) * 5);
            world.addParticleClient(ParticleTypes.SMOKE, mould.x, mould.y, mould.z, 0, 0.02, 0);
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
                : part.kind() != RefineryLayout.Kind.HEARTH && !(now.getBlock() instanceof RefineryPartBlock && now.get(RefineryPartBlock.CELL) == i)) {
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
            world.setBlockState(at, RefineryPartBlock.of(found, i, front, DecorativeBlockRegistryME.REFINERY_PART), QUIET);
        }
        pouring = false;
        mouldFull = false;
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
        mouldFull = false;
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof RefineryHearthBlock) {
            world.setBlockState(pos, state.with(RefineryHearthBlock.FORMED, false), Block.NOTIFY_ALL);
        }
        theme = null;
        relight(front);
        changing = false;
        for (ServerPlayerEntity player : nearby(world)) {
            player.sendMessage(Text.translatable("message.middle-earth.refinery.broken"), true);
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

    /** A part's block is being broken by a player. */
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
                // one pull tips the pot for a whole pour; the lever springs back with it
                lever(serverWorld, POUR, true);
                if (time - pourAt < POUR_TICKS || mouldFull) {
                    return;
                }
                pouring = true;
                pourAt = time;
                Vec3d pot = RefineryLayout.toWorld(pos, front(), 25, 24, 24);
                world.playSound(null, pot.x, pot.y, pot.z, SoundEvents.ITEM_BUCKET_EMPTY_LAVA, SoundCategory.BLOCKS, 0.8F, 1.1F);
            }
            case BELLOWS -> pump();
            case MOULD -> {
                if (!mouldFull) {
                    return;
                }
                mouldFull = false;
                ItemStack ring = ToolItemsME.ring(RingMetalRegistry.GOLD, RING_PURITY, 0);
                ring.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(HOT));
                player.getInventory().offerOrDrop(ring);
                Vec3d mould = RefineryLayout.toWorld(pos, front(), 56, 12, 24);
                world.playSound(null, mould.x, mould.y, mould.z, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.5F, 1.4F);
            }
        }
        sync();
    }

    private void lever(ServerWorld world, int cell, boolean on) {
        BlockPos at = RefineryLayout.at(pos, front(), RefineryLayout.PARTS.get(cell));
        world.playSound(null, at, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.3F, on ? 0.6F : 0.5F);
    }

    /** Pump the bellows like the ME bellows: once per stroke, no effect yet beyond the puff. */
    public void pump() {
        if (world == null || world.isClient() || !formed() || world.getTime() - pumpAt < PUMP_TICKS) {
            return;
        }
        pumpAt = world.getTime();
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
        List<RefineryLayout.Part> missing = RefineryLayout.missing(serverWorld, pos, front, found);
        if (missing.isEmpty()) {
            return;
        }
        RefineryLayout.Part next = missing.getFirst();
        Text where = Text.translatable("message.middle-earth.refinery.where." + next.where());
        Text message;
        if (found == null && (next.kind() == RefineryLayout.Kind.BASE)) {
            message = Text.translatable("message.middle-earth.refinery.base", where);
        } else if (next.kind() == RefineryLayout.Kind.MOUTH) {
            message = Text.translatable("message.middle-earth.refinery.clear", where);
        } else {
            BlockState wanted = RefineryLayout.wanted(next, found, front);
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
        return createNbt(registries);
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
        view.put("parts", BlockState.CODEC.listOf(), kept);
        view.putBoolean("pouring", pouring);
        view.putBoolean("mould_full", mouldFull);
        view.putLong("pump_at", pumpAt);
        view.putLong("pour_at", pourAt);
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
        mouldFull = view.getBoolean("mould_full", false);
        pumpAt = view.getLong("pump_at", -100);
        pourAt = view.getLong("pour_at", -1000);
    }
}
