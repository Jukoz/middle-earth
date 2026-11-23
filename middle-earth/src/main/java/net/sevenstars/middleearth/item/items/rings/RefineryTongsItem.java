package net.sevenstars.middleearth.item.items.rings;

import java.util.List;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeveledCauldronBlock;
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
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeBlock;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgePart;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AbstractShapingAnvilBlock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlockEntity;
import net.sevenstars.middleearth.features.smithing.datagen.HotMetalsModel;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import org.jetbrains.annotations.Nullable;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Smith's tongs: the safe way to move hot metal. The held piece lives in the container component. Using the tongs
 * (in either hand, so the hammer can stay in the main hand) lifts a hot piece off a shaping anvil, out of the forge
 * or out of the refinery's mould, and sets the held piece onto an empty anvil, into a free forge input, or quenches it
 * in a water cauldron; sneak-use lets the piece go into the inventory. Bare hands that grab a hot piece get burnt.
 */
public class RefineryTongsItem extends Item {
    private static final int FORGE_INPUTS = 4;

    public RefineryTongsItem(Settings settings) {
        super(settings);
    }

    public static ItemStack held(ItemStack tongs) {
        ContainerComponent container = tongs.get(DataComponentTypes.CONTAINER);
        return container == null ? ItemStack.EMPTY : container.copyFirstStack();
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

    public static boolean isHot(ItemStack stack) {
        return stack.contains(DataComponentTypesME.TEMPERATURE_DATA);
    }

    /** A bare hand on hot metal: a burn and a reminder, and the piece stays where it was. */
    public static void burn(ServerWorld world, PlayerEntity player) {
        player.damage(world, world.getDamageSources().inFire(), 2);
        player.sendMessage(Text.translatable("message.middle-earth.smithing.too_hot"), true);
    }

    /**
     * For the anvil's and forge's slots: a cold piece comes out as usual. A hot one never reaches the cursor; empty tongs
     * anywhere in the inventory grab it, otherwise the hand is burnt and the piece drops at the smith's feet.
     */
    public static boolean canTakeBare(PlayerEntity player, Slot slot) {
        if (!isHot(slot.getStack())) {
            return true;
        }
        if (player.getEntityWorld() instanceof ServerWorld server) {
            ItemStack tongs = emptyTongs(player);
            if (tongs == null) {
                for (ItemStack stack : player.getInventory().getMainStacks()) {
                    if (isTongs(stack) && held(stack).isEmpty()) {
                        tongs = stack;
                        break;
                    }
                }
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
        if (!user.isSneaking() || piece.isEmpty()) {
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
            // at an anvil or forge a plain use opens its screen and a crouching use works the tongs; elsewhere a
            // crouching use is left to set the piece down
            BlockState target = world.getBlockState(hit.getBlockPos());
            boolean station = target.getBlock() instanceof AbstractShapingAnvilBlock || target.getBlock() instanceof ForgeBlock;
            if (station != player.isSneaking()) {
                return ActionResult.PASS;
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
            if (!use(world, hit.getBlockPos(), tongs, player)) {
                // nothing to take or no room: don't let the crouching use drop the piece onto the station
                return station ? ActionResult.FAIL : ActionResult.PASS;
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
        if (state.getBlock() instanceof ForgeBlock) {
            BlockPos base = state.get(ForgeBlock.PART) == ForgePart.TOP ? pos.down() : pos;
            return world.getBlockEntity(base) instanceof ForgeBlockEntity forge && forge(world, base, forge, tongs, piece);
        }
        if (state.isOf(Blocks.WATER_CAULDRON) && isHot(piece)) {
            if (world instanceof ServerWorld server) {
                quench(server, pos, state, tongs, piece, player);
            }
            return true;
        }
        return false;
    }

    private static boolean anvil(World world, BlockPos pos, ShapingAnvilBlockEntity anvil, ItemStack tongs, ItemStack piece) {
        ItemStack onAnvil = anvil.getStack(0);
        if (piece.isEmpty() ? !isHot(onAnvil) : !onAnvil.isEmpty()) {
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

    /** Empty tongs take the hottest piece from the inputs or the cast output; full ones put it in a free input to heat. */
    private static boolean forge(World world, BlockPos pos, ForgeBlockEntity forge, ItemStack tongs, ItemStack piece) {
        int slot = -1;
        if (piece.isEmpty()) {
            int hottest = 0;
            for (int i = 1; i <= ForgeBlockEntity.OUTPUT_SLOT; i++) {
                var temperature = forge.getStack(i).get(DataComponentTypesME.TEMPERATURE_DATA);
                if (temperature != null && temperature.temperature() > hottest) {
                    hottest = temperature.temperature();
                    slot = i;
                }
            }
        } else if (heatable(piece)) {
            for (int i = 1; i <= FORGE_INPUTS; i++) {
                if (forge.getStack(i).isEmpty()) {
                    slot = i;
                    break;
                }
            }
        }
        if (slot < 0) {
            return false;
        }
        if (!world.isClient()) {
            if (piece.isEmpty()) {
                hold(tongs, forge.removeStack(slot, 1));
            } else {
                forge.setStack(slot, piece);
                tongs.remove(DataComponentTypes.CONTAINER);
            }
            forge.update();
            world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.6F, 1.3F);
        }
        return true;
    }

    private static boolean heatable(ItemStack stack) {
        return HotMetalsModel.items.contains(stack.getItem()) || HotMetalsModel.ingots.contains(stack.getItem())
            || HotMetalsModel.nuggets.contains(stack.getItem()) || RingItem.canHeat(stack);
    }

    /** The piece cools at once and, cool enough to hold, goes into the smith's inventory; the cauldron loses a level. */
    private static void quench(ServerWorld world, BlockPos pos, BlockState state, ItemStack tongs, ItemStack piece, PlayerEntity player) {
        piece.remove(DataComponentTypesME.TEMPERATURE_DATA);
        tongs.remove(DataComponentTypes.CONTAINER);
        player.getInventory().offerOrDrop(piece);
        LeveledCauldronBlock.decrementFluidLevel(state, world, pos);
        world.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 1.0F, 1.0F);
        world.spawnParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 8, 0.25, 0.05, 0.25, 0.04);
    }
}
