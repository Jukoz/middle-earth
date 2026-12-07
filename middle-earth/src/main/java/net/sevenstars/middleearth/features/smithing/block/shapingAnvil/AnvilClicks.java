package net.sevenstars.middleearth.features.smithing.block.shapingAnvil;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.item.SmithingHammerItem;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelTarget;

/**
 * Every right-click on an anvil, in one place:
 * <ul>
 * <li>hammer: opens the shape wheel</li>
 * <li>Shift with anything else: the whole cold stack comes off to the inventory; a hot piece only into empty tongs</li>
 * <li>tongs (in hand, or in the off hand behind the hammer or an empty hand): empty tongs take a single or hot
 * piece, or send a cold stack to the inventory; full tongs lay their piece down or add it to a matching cold stack</li>
 * <li>a hand holding something that can go on the anvil lays one down, else (or when it can't fit) takes one off</li>
 * </ul>
 * Hot pieces need tongs: a bare hand burns. Runs on the server; the client just swings and sends the use.
 */
public final class AnvilClicks {
    private AnvilClicks() {}

    /** The client's answer to an anvil right-click; AnvilGripClient sets it (one action per press, tap or grip). */
    public static java.util.function.BiFunction<PlayerEntity, BlockHitResult, ActionResult> clientUse = (player, hit) -> ActionResult.SUCCESS;

    /** Tongs in the off hand behind an empty hand or the hammer work the tongs. */
    public static boolean offHandTongs(PlayerEntity player) {
        ItemStack main = player.getMainHandStack();
        return !RefineryTongsItem.isTongs(main) && RefineryTongsItem.isTongs(player.getOffHandStack())
            && (main.isEmpty() || main.getItem() instanceof SmithingHammerItem);
    }

    public static void register() {
        // a hammer or tongs on an anvil holding a piece strikes (hammer) or does nothing (tongs), never breaks it
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            ItemStack main = player.getMainHandStack();
            boolean hammer = main.getItem() instanceof SmithingHammerItem;
            if (player.isSpectator() || !(hammer || RefineryTongsItem.isTongs(main))
                || !(world.getBlockState(pos).getBlock() instanceof AbstractShapingAnvilBlock)
                || !(world.getBlockEntity(pos) instanceof ShapingAnvilBlockEntity anvil) || anvil.getStack(0).isEmpty()) {
                return ActionResult.PASS;
            }
            if (hammer) AbstractShapingAnvilBlock.strike(world, pos, player);
            return ActionResult.SUCCESS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player.isSpectator() || !(world.getBlockState(hit.getBlockPos()).getBlock() instanceof AbstractShapingAnvilBlock)
                || !(world.getBlockEntity(hit.getBlockPos()) instanceof ShapingAnvilBlockEntity anvil)) {
                return ActionResult.PASS;
            }
            if (hand != Hand.MAIN_HAND) return ActionResult.FAIL;
            if (world.isClient()) return clientUse.apply(player, hit);
            if (world instanceof ServerWorld server && player instanceof ServerPlayerEntity serverPlayer) {
                click(server, serverPlayer, anvil, hit);
            }
            return ActionResult.SUCCESS;
        });
    }

    private static void click(ServerWorld world, ServerPlayerEntity player, ShapingAnvilBlockEntity anvil, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        if (AnvilGrip.grips(player, pos)) return;
        if (AnvilGrip.heldByOther(player, world, pos)) {
            player.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.in_use"), true);
            return;
        }
        ItemStack main = player.getMainHandStack();
        boolean offTongs = offHandTongs(player);
        ItemStack tongs = RefineryTongsItem.isTongs(main) ? main : offTongs ? player.getOffHandStack() : ItemStack.EMPTY;
        ItemStack on = anvil.getStack(0);

        if (main.getItem() instanceof SmithingHammerItem && !offTongs) {
            ActionWheels.open(player, WheelTarget.block(pos, hit.getSide()));
            return;
        }
        if (on.isEmpty() && (tongs.isEmpty() || RefineryTongsItem.held(tongs).isEmpty()) && !placeable(world, main)) {
            return;
        }

        if (player.isSneaking()) {
            if (RefineryTongsItem.isHot(on)) {
                if (!tongs.isEmpty() && RefineryTongsItem.held(tongs).isEmpty()) takeIntoTongs(world, player, anvil, tongs);
                else if (tongs.isEmpty()) RefineryTongsItem.burn(world, player);
            } else if (!on.isEmpty()) {
                toInventory(world, player, anvil, on.getCount());
            }
            return;
        }

        if (!tongs.isEmpty()) {
            ItemStack piece = RefineryTongsItem.held(tongs);
            if (piece.isEmpty()) {
                if (on.getCount() > 1 && !RefineryTongsItem.isHot(on)) toInventory(world, player, anvil, on.getCount());
                else if (!on.isEmpty()) takeIntoTongs(world, player, anvil, tongs);
            } else if (on.isEmpty()) {
                anvil.setStack(0, piece.copy());
                tongs.remove(DataComponentTypes.CONTAINER);
                done(world, player, tongs, pos);
            } else if (anvil.addCold(piece.copy())) {
                tongs.remove(DataComponentTypes.CONTAINER);
                done(world, player, tongs, pos);
            } else {
                player.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.full"), true);
            }
            return;
        }

        // a hand, or any other item
        if (placeable(world, main)) {
            if (on.isEmpty()) {
                anvil.setStack(0, main.split(1));
                placed(world, pos, 1);
                return;
            }
            if (anvil.addCold(main)) {
                placed(world, pos, anvil.getStack(0).getCount());
                return;
            }
        }
        if (RefineryTongsItem.isHot(on)) {
            RefineryTongsItem.burn(world, player);
        } else {
            toInventory(world, player, anvil, 1);
        }
    }

    /** A cold item a hand may lay on the anvil: soft metal to stack, anything with a shape, or an unfinished piece. */
    private static boolean placeable(ServerWorld world, ItemStack stack) {
        if (stack.isEmpty() || RefineryTongsItem.isHot(stack)) return false;
        return stack.isOf(ResourceItemsME.UNFINISHED_PIECE) || ShapingAnvilBlockEntity.stacksCold(world, stack)
            || ShapingAnvilBlockEntity.hasShape(world, stack.copyWithCount(1));
    }

    private static void toInventory(ServerWorld world, PlayerEntity player, ShapingAnvilBlockEntity anvil, int count) {
        player.getInventory().offerOrDrop(anvil.removeStack(0, count));
        world.playSound(null, anvil.getPos(), SoundEvents.BLOCK_CHAIN_HIT, SoundCategory.BLOCKS, 0.8f, 1.2f);
    }

    private static void takeIntoTongs(ServerWorld world, PlayerEntity player, ShapingAnvilBlockEntity anvil, ItemStack tongs) {
        if (!mayGrip(player, tongs, anvil.getStack(0))) return;
        RefineryTongsItem.hold(tongs, anvil.removeStack(0));
        anvil.update();
        done(world, player, tongs, anvil.getPos());
    }

    private static void done(ServerWorld world, PlayerEntity player, ItemStack tongs, BlockPos pos) {
        RefineryTongsItem.wear(player, tongs);
        world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.6F, 1.3F);
    }

    private static void placed(ServerWorld world, BlockPos pos, int count) {
        world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.8f, 1.0f + 0.1f * count);
    }

    // rings need steel tongs
    static boolean mayGrip(PlayerEntity player, ItemStack tongs, ItemStack piece) {
        if (RefineryTongsItem.canGrip(tongs, piece)) return true;
        RefineryTongsItem.tooWeak(player);
        return false;
    }
}
