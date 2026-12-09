package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.jetbrains.annotations.Nullable;

/**
 * Every right-click on a Foundry, by the section it lands on ({@link CrucibleSection}):
 * <ul>
 * <li>the winch: turns the crank, lowering the lid or pouring one mould's worth</li>
 * <li>the crucible: Locking Crucible Tongs lift the pot out or set one in; anything that can still make a recipe goes in the pot, anything else (an empty hand, tongs) opens the wheel;
 * crouch for the whole stack</li>
 * <li>the hearth: fuel goes in the fuelbox (crouch for the stack); anything else opens the fuelbox</li>
 * <li>the bench: tongs take a cast piece (a bare hand burns); with the mould empty, a click with anything turns to the next mould</li>
 * </ul>
 * Runs on the server; the client just swings and sends the use.
 */
public final class CrucibleClicks {
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".crucible.";

    private CrucibleClicks() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            BlockState state = world.getBlockState(hit.getBlockPos());
            if (player.isSpectator() || !(state.getBlock() instanceof CrucibleBlock)) return ActionResult.PASS;
            if (hand != Hand.MAIN_HAND) return ActionResult.FAIL;
            if (world instanceof ServerWorld server && player instanceof ServerPlayerEntity serverPlayer) {
                click(server, serverPlayer, state, hit);
            } else if (offHandTake(player, CrucibleBlock.hearthOf(world, hit.getBlockPos(), state))) {
                return RefineryTongsItem.swingOffHand(world, player);
            }
            return ActionResult.SUCCESS;
        });
    }

    // the click takes the bench's cast with the off hand's tongs, so that hand swings
    private static boolean offHandTake(PlayerEntity player, @Nullable CrucibleBlockEntity crucible) {
        return crucible != null && !crucible.cast().isEmpty()
            && CrucibleSection.at(crucible, player, crucible.phaseTick(), 0) == CrucibleSection.BENCH
            && RefineryTongsItem.emptyTongs(player) == player.getOffHandStack();
    }

    private static void click(ServerWorld world, ServerPlayerEntity player, BlockState state, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        CrucibleBlockEntity crucible = CrucibleBlock.hearthOf(world, pos, state);
        if (crucible == null) return;
        ItemStack main = player.getMainHandStack();
        boolean offTongs = main.isEmpty() && RefineryTongsItem.isTongs(player.getOffHandStack());
        ItemStack tongs = RefineryTongsItem.isTongs(main) ? main : offTongs ? player.getOffHandStack() : ItemStack.EMPTY;

        CrucibleSection section = CrucibleSection.at(crucible, player, crucible.phaseTick(), 0);
        if (section == null) return;
        switch (section) {
            case WINCH -> {
                Text refused = crucible.crank(world);
                if (refused != null) player.sendMessage(refused, true);
            }
            case CRUCIBLE -> {
                // crucible tongs lift the pot out or set one in; with no pot there is nothing else to do here
                if (CrucibleTongsItem.isCrucibleTongs(main)) crucible.tongs(world, player, main);
                else if (!crucible.hasPot()) {
                    if (!main.isOf(net.sevenstars.middleearth.features.smithing.SmithingItems.CRUCIBLE) || !crucible.setPot(world, player, main))
                        player.sendMessage(Text.translatable(LANG + "no_pot"), true);
                }
                // what can't go in opens the wheel instead
                else if (!tongs.isEmpty() || !crucible.insert(world, main, player.isSneaking())) ActionWheels.open(player, WheelTarget.block(pos, hit.getSide()));
            }
            case HEARTH -> {
                if (world.getFuelRegistry().isFuel(main) && tongs.isEmpty()) {
                    if (!crucible.insertFuel(world, main, player.isSneaking())) player.sendMessage(Text.translatable(LANG + "fuel_full"), true);
                } else {
                    crucible.openFuelbox(player);
                }
            }
            case BENCH -> {
                if (!crucible.cast().isEmpty()) {
                    // empty tongs in either hand take it, whatever the other hand holds; with none at all, it burns
                    ItemStack grip = RefineryTongsItem.emptyTongs(player);
                    if (grip != null) crucible.takeCast(world, player, grip);
                    else if (RefineryTongsItem.isTongs(main) || RefineryTongsItem.isTongs(player.getOffHandStack())) {
                        player.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.grip_one"), true);
                    } else crucible.takeCast(world, player, ItemStack.EMPTY);
                } else crucible.setMould(world, crucible.mould().next());
            }
            case FLUE -> {
            }
        }
    }
}
