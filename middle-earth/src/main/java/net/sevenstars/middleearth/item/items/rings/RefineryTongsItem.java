package net.sevenstars.middleearth.item.items.rings;

import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeveledCauldronBlock;
import net.sevenstars.middleearth.features.smithing.block.QuenchingBarrelBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeStation;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AbstractShapingAnvilBlock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlockEntity;
import net.sevenstars.middleearth.features.smithing.datagen.HotMetalsModel;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import org.jetbrains.annotations.Nullable;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.sevenstars.middleearth.features.smithing.heat.HeatSource;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;

/**
 * Smith's tongs: the safe way to move hot metal. The held piece lives in the container component. Using the tongs
 * (in either hand, so the hammer can stay in the main hand) lifts a hot piece off a shaping anvil, out of the forge
 * or out of the refinery's mould, and sets the held piece onto an empty anvil, into a free forge input, or quenches it
 * in a water cauldron; sneak-use lets the piece go into the inventory. Bare hands that grab a hot piece get burnt.
 */
public class RefineryTongsItem extends Item {
    // when each player last flinched from a hot pot; a second reach within FLINCH_BURN_TICKS burns. Server thread only.
    private static final Map<UUID, Long> LAST_FLINCH = new HashMap<>();
    private static final int FLINCH_BURN_TICKS = 30;

    public RefineryTongsItem(Settings settings) {
        super(settings);
    }

    public static ItemStack held(ItemStack tongs) {
        ContainerComponent container = tongs.get(DataComponentTypes.CONTAINER);
        return container == null ? ItemStack.EMPTY : container.copyFirstStack();
    }

    /** Rings need steel tongs; any tongs grip other hot metal. */
    public static boolean canGrip(ItemStack tongs, ItemStack piece) {
        return tongs.isOf(ToolItemsME.STEEL_SMITHING_TONGS) || !(piece.getItem() instanceof RingItem);
    }

    public static void tooWeak(PlayerEntity player) {
        player.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".smithing.steel_tongs"), true);
    }

    /** Empty tongs that can grip the piece, hands first, then the inventory; null when there are none. */
    private static @Nullable ItemStack grippingTongs(PlayerEntity player, ItemStack piece, boolean anyPiece) {
        for (Hand hand : Hand.values()) {
            ItemStack stack = player.getStackInHand(hand);
            if (isTongs(stack) && held(stack).isEmpty() && (anyPiece || canGrip(stack, piece))) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().getMainStacks()) {
            if (isTongs(stack) && held(stack).isEmpty() && (anyPiece || canGrip(stack, piece))) {
                return stack;
            }
        }
        return null;
    }

    /** Empty tongs in either hand, main hand first; null when the player has none. */
    public static @Nullable ItemStack emptyTongs(PlayerEntity player) {
        for (Hand hand : Hand.values()) {
            ItemStack stack = player.getStackInHand(hand);
            if (isTongs(stack) && held(stack).isEmpty()) {
                return stack;
            }
        }
        return null;
    }

    public static void hold(ItemStack tongs, ItemStack piece) {
        tongs.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(List.of(piece)));
    }

    public static boolean isTongs(ItemStack stack) {
        return stack.getItem() instanceof RefineryTongsItem;
    }

    /** One use's wear; tongs that break let go of their piece where the smith stands. */
    public static void wear(PlayerEntity player, ItemStack tongs) {
        World world = player.getEntityWorld();
        if (world.isClient()) {
            return;
        }
        ItemStack piece = held(tongs);
        if (player.getMainHandStack() == tongs || player.getOffHandStack() == tongs) {
            tongs.damage(1, player, player.getMainHandStack() == tongs ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        } else if (!player.isCreative() && world instanceof ServerWorld server
            && player instanceof ServerPlayerEntity serverPlayer) {
            tongs.damage(1, server, serverPlayer, item -> { });
        }
        if (tongs.isEmpty() && !piece.isEmpty()) {
            SetDownPieceEntity.setDown(world, new Vec3d(player.getX(), player.getY() + 0.1, player.getZ()),
                Vec3d.ZERO, piece, player.getYaw());
        }
    }

    // server only: the unrounded heat of the piece each player holds in a fire, and how long it has been in
    private static final Map<UUID, Float> HEATING = new HashMap<>();
    private static final Map<UUID, Integer> HEATING_TICKS = new HashMap<>();

    public static int temperature(ItemStack stack) {
        TemperatureDataComponent temperature = stack.get(DataComponentTypesME.TEMPERATURE_DATA);
        return temperature == null ? 0 : temperature.temperature();
    }

    /** The block the player aims at, lava and other fluids included. */
    private static @Nullable BlockHitResult aimed(PlayerEntity player) {
        HitResult hit = player.raycast(player.getBlockInteractionRange(), 0, true);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block : null;
    }

    /** A plain use with a heatable piece aimed at a heat source starts holding it in the fire. */
    public static boolean startHeating(World world, PlayerEntity player, Hand hand, ItemStack tongs) {
        ItemStack piece = held(tongs);
        BlockHitResult hit = aimed(player);
        if (player.isSneaking() || piece.isEmpty() || !heatable(piece) || hit == null
            || HeatSource.at(world, hit.getBlockPos()) == null) {
            return false;
        }
        HEATING.remove(player.getUuid());
        HEATING_TICKS.remove(player.getUuid());
        player.setCurrentHand(hand);
        return true;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack tongs, int remainingUseTicks) {
        if (!(world instanceof ServerWorld server) || !(user instanceof PlayerEntity player)) {
            return;
        }
        BlockHitResult hit = aimed(player);
        HeatSource source = hit == null ? null : HeatSource.at(world, hit.getBlockPos());
        ItemStack piece = held(tongs);
        if (source == null || piece.isEmpty()) {
            user.stopUsingItem();
            return;
        }
        UUID id = player.getUuid();
        int ticks = HEATING_TICKS.merge(id, 1, Integer::sum);
        float heat = source.heated(Math.max(HEATING.getOrDefault(id, 0F), temperature(piece)), false);
        if (HeatSource.burnsAway(heat)) {
            tongs.remove(DataComponentTypes.CONTAINER);
            burnAway(server, hit.getPos());
            user.stopUsingItem();
            return;
        }
        HEATING.put(id, heat);
        if (HeatSource.kept(heat) > temperature(piece)) {
            piece.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(HeatSource.kept(heat)));
            hold(tongs, piece);
        }
        source.effects(server, hit.getPos(), ticks);
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        HEATING.remove(user.getUuid());
        HEATING_TICKS.remove(user.getUuid());
        return false;
    }

    // the piece's heat changes every few ticks while held in a fire; don't re-equip the tongs each time
    @Override
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    /** A piece taken past BURNT (only lava gets there) is gone. */
    public static void burnAway(ServerWorld world, Vec3d at) {
        world.playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 1.0F, 0.8F);
        world.spawnParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 6, 0.1, 0.05, 0.1, 0.02);
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.02);
    }

    public static boolean isHot(ItemStack stack) {
        return stack.contains(DataComponentTypesME.TEMPERATURE_DATA);
    }

    /** A bare hand on hot metal: it sizzles and burns, and the piece stays where it was. */
    public static void burn(ServerWorld world, PlayerEntity player) {
        player.damage(world, world.getDamageSources().inFire(), 2);
        hiss(world, player.getEyePos().add(player.getRotationVector().multiply(0.6)));
    }

    /**
     * A hand reaching for something too hot to touch (a running melt): steam hisses and the hand jerks back. Reaching in
     * again straight after burns.
     */
    public static void flinch(ServerWorld world, PlayerEntity player, Vec3d hot) {
        long now = world.getTime();
        Long last = LAST_FLINCH.put(player.getUuid(), now);
        if (last != null && now - last <= FLINCH_BURN_TICKS && now >= last) {
            burn(world, player);
            return;
        }
        hiss(world, hot);
        player.takeKnockback(0.35, hot.x - player.getX(), hot.z - player.getZ());
        if (player instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(serverPlayer));
        }
    }

    private static void hiss(ServerWorld world, Vec3d at) {
        world.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.PLAYERS, 0.5F, 1.6F);
        world.spawnParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 6, 0.12, 0.08, 0.12, 0.02);
    }

    /**
     * For the anvil's slots: a cold piece comes out as usual. A hot one never reaches the cursor; empty tongs
     * anywhere in the inventory grab it, otherwise the hand is burnt and the piece drops at the smith's feet.
     */
    public static boolean canTakeBare(PlayerEntity player, Slot slot) {
        if (!isHot(slot.getStack())) {
            return true;
        }
        if (player.getEntityWorld() instanceof ServerWorld server) {
            ItemStack tongs = grippingTongs(player, slot.getStack(), false);
            if (tongs == null && grippingTongs(player, slot.getStack(), true) != null) {
                tooWeak(player);
                return false;
            }
            ItemStack piece = slot.takeStack(1);
            slot.markDirty();
            if (tongs != null) {
                hold(tongs, piece);
                wear(player, tongs);
                server.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.PLAYERS, 0.6F, 1.3F);
            } else {
                burn(server, player);
                SetDownPieceEntity.setDown(server, new Vec3d(player.getX(), player.getY() + 0.1, player.getZ()),
                    Vec3d.ZERO, piece, player.getYaw());
            }
        }
        return false;
    }

    /** Sneak-use on a block sets the piece down where the tongs point, lying flat. */
    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity user = context.getPlayer();
        ItemStack tongs = context.getStack();
        ItemStack piece = held(tongs);
        if (user == null || !user.isSneaking() || piece.isEmpty()) {
            return ActionResult.PASS;
        }
        World world = context.getWorld();
        if (!world.isClient()) {
            Vec3d at = context.getHitPos().add(Vec3d.of(context.getSide().getVector()).multiply(0.1));
            letGo(world, user, tongs, piece, at, Vec3d.ZERO);
        }
        return ActionResult.SUCCESS;
    }

    /** Sneak-use at the air lets the piece fall a little in front. */
    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack tongs = user.getStackInHand(hand);
        ItemStack piece = held(tongs);
        if (!user.isSneaking()) {
            return startHeating(world, user, hand, tongs) ? ActionResult.CONSUME : ActionResult.PASS;
        }
        if (piece.isEmpty()) {
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            Vec3d look = user.getRotationVec(1);
            letGo(world, user, tongs, piece, user.getEyePos().add(look.multiply(0.8)).subtract(0, 0.3, 0), look.multiply(0.15));
        }
        return ActionResult.SUCCESS;
    }

    private static void letGo(World world, PlayerEntity user, ItemStack tongs, ItemStack piece, Vec3d at,
                              Vec3d velocity) {
        tongs.remove(DataComponentTypes.CONTAINER);
        // a piece that has cooled in the tongs is simply put away
        if (isHot(piece)) {
            SetDownPieceEntity.setDown(world, at, velocity, piece, user.getYaw());
        } else {
            user.getInventory().offerOrDrop(piece);
        }
        world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.PLAYERS, 0.6F, 1.3F);
    }

    // runs on both sides from the same synced block entity data, so the client swings exactly when the server acts
    public static void registerEvents() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player.isSpectator()) {
                return ActionResult.PASS;
            }
            // stations have their own clicks; elsewhere a use holds the piece in a fire or quenches it in a cauldron
            // (otherwise it is left to set the piece down)
            BlockState target = world.getBlockState(hit.getBlockPos());
            if (target.getBlock() instanceof AbstractShapingAnvilBlock
                || target.getBlock() instanceof net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleBlock
                || ForgeStation.at(world, hit.getBlockPos()) != null) {
                return ActionResult.PASS; // AnvilClicks, CrucibleClicks and ForgeClicks handle every use of these
            }
            ItemStack tongs = player.getStackInHand(hand);
            boolean offHand = false;
            if (!isTongs(tongs)) {
                // tongs in the off hand work while the main hand holds the hammer
                if (hand != Hand.MAIN_HAND || !isTongs(player.getOffHandStack())) {
                    return ActionResult.PASS;
                }
                tongs = player.getOffHandStack();
                offHand = true;
            }
            // a plain use at a fire holds the piece in the flames, before the fire's own use (cooking, dousing)
            if (startHeating(world, player, offHand ? Hand.OFF_HAND : hand, tongs)) {
                return ActionResult.CONSUME;
            }
            if (!use(world, hit.getBlockPos(), tongs, player)) {
                return ActionResult.PASS;
            }
            wear(player, tongs);
            return offHand ? swingOffHand(world, player) : ActionResult.SUCCESS;
        });
    }

    /** The off hand holding the tongs swings instead of the main hand that was used. */
    public static ActionResult swingOffHand(World world, PlayerEntity player) {
        if (world.isClient()) {
            player.swingHand(Hand.OFF_HAND);
        }
        return ActionResult.CONSUME;
    }

    public static boolean offHandTongs(PlayerEntity player) {
        return !isTongs(player.getMainHandStack()) && isTongs(player.getOffHandStack());
    }

    private static boolean use(World world, BlockPos pos, ItemStack tongs, PlayerEntity player) {
        BlockState state = world.getBlockState(pos);
        ItemStack piece = held(tongs);
        if (state.getBlock() instanceof AbstractShapingAnvilBlock && world.getBlockEntity(pos) instanceof ShapingAnvilBlockEntity anvil) {
            return anvil(world, pos, anvil, tongs, piece);
        }
        if ((state.isOf(Blocks.WATER_CAULDRON) || state.isOf(net.sevenstars.middleearth.features.smithing.SmithingBlocks.OIL_CAULDRON)
            || QuenchingBarrelBlock.filled(state)) && isHot(piece)) {
            if (world instanceof ServerWorld server) {
                quench(server, pos, state, tongs, piece, player);
            }
            return true;
        }
        return false;
    }

    private static boolean anvil(World world, BlockPos pos, ShapingAnvilBlockEntity anvil, ItemStack tongs, ItemStack piece) {
        ItemStack onAnvil = anvil.getStack(0);
        if (piece.isEmpty() ? !isHot(onAnvil) || !canGrip(tongs, onAnvil) : !onAnvil.isEmpty()) {
            return false;
        }
        if (!world.isClient()) {
            if (piece.isEmpty()) {
                hold(tongs, anvil.removeStack(0));
            } else {
                anvil.setStack(0, piece);
                tongs.remove(DataComponentTypes.CONTAINER);
            }
            anvil.update();
            world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.6F, 1.3F);
        }
        return true;
    }

    public static boolean heatable(ItemStack stack) {
        return HotMetalsModel.items.contains(stack.getItem()) || HotMetalsModel.ingots.contains(stack.getItem())
            || HotMetalsModel.nuggets.contains(stack.getItem()) || RingItem.canHeat(stack);
    }

    /**
     * The piece cools at once and goes into the smith's inventory. A fully shaped hard part comes out finished. Water
     * loses a level, oil never runs out; the hotter the piece, the bigger the hiss, steam, smoke and (in oil) flame.
     */
    private static void quench(ServerWorld world, BlockPos pos, BlockState state, ItemStack tongs, ItemStack piece, PlayerEntity player) {
        boolean barrel = state.getBlock() instanceof QuenchingBarrelBlock;
        boolean oil = state.isOf(net.sevenstars.middleearth.features.smithing.SmithingBlocks.OIL_CAULDRON) || QuenchingBarrelBlock.oil(state);
        quench(world, new Vec3d(pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5), tongs, piece, player, oil);
        if (barrel) QuenchingBarrelBlock.drainWater(world, pos, state);
        else if (!oil) LeveledCauldronBlock.decrementFluidLevel(state, world, pos);
    }

    /** Quenches the piece in the tongs at a spot: a vessel's surface, or the piece itself when oil is poured over it. */
    public static void quench(ServerWorld world, Vec3d at, ItemStack tongs, ItemStack piece, PlayerEntity player, boolean oil) {
        int heat = temperature(piece);
        BlockPos pos = BlockPos.ofFloored(at);
        var progress = piece.get(DataComponentTypesME.SHAPING_PROGRESS);
        if (progress != null && progress.needed() > 0 && progress.done() >= progress.needed()) {
            piece = progress.target().copy();
        }
        piece.remove(DataComponentTypesME.TEMPERATURE_DATA);
        tongs.remove(DataComponentTypes.CONTAINER);
        player.getInventory().offerOrDrop(piece);
        float strength = Math.min(1F, heat / 120F);
        double x = at.x, y = at.y, z = at.z;
        world.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.4F + 0.8F * strength, 1.3F - 0.5F * strength);
        int puffs = 3 + Math.round(17 * strength);
        world.spawnParticles(oil ? ParticleTypes.SMOKE : ParticleTypes.POOF, x, y, z, puffs, 0.25, 0.05, 0.25, 0.03);
        if (heat >= 20) {
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, x, y, z, Math.round(puffs / 3F), 0.2, 0.1, 0.2, 0.02);
            if (oil) {
                world.spawnParticles(ParticleTypes.FLAME, x, y, z, Math.round(puffs / 2F), 0.25, 0.05, 0.25, 0.02 + 0.04 * strength);
                world.playSound(null, pos, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.BLOCKS, 0.3F + 0.5F * strength, 1.4F);
            }
        }
    }
}
