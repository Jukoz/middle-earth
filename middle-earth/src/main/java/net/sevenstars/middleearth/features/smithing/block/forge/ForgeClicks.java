package net.sevenstars.middleearth.features.smithing.block.forge;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlockEntity;
import net.sevenstars.middleearth.features.cooking.CookingItems;
import net.sevenstars.middleearth.features.cooking.hearth.HearthCooking;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.HudView;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BiFunction;

/**
 * Right-clicks on a forge, by the part clicked. The fuel part (the 2-tall forge's lower half, a coal forge's walls):
 * fuel goes in, one or crouching up to a stack; anything else opens the fuelbox. The fire (the upper opening, the
 * coals): fuel goes in too; a heatable piece in the main hand is laid in, one a click; otherwise tongs (either hand)
 * take the hottest piece out when empty, lay theirs in on a tap, and hold it in the fire while the button is held
 * (ForgeHold, decided on the client). Runs on both sides from synced data.
 */
public final class ForgeClicks {
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".forge.";

    public enum Section { FIRE, FUEL }

    /** The client's answer to a forge right-click; AnvilGripClient sets it (one action per press, tap or hold). */
    public static BiFunction<PlayerEntity, BlockHitResult, ActionResult> clientUse = (player, hit) -> ActionResult.SUCCESS;

    private ForgeClicks() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player.isSpectator() || ForgeStation.at(world, hit.getBlockPos()) == null) return ActionResult.PASS;
            if (hand != Hand.MAIN_HAND) return ActionResult.FAIL;
            if (world.isClient()) return clientUse.apply(player, hit);
            return act(world, player, hit) ? swing(world, player) : ActionResult.FAIL;
        });
        CrosshairHuds.registerSource(MiddleEarth.id("forge"), (context, args) -> {
            ForgeStation station = ForgeStation.at(context.world(), context.target().pos());
            HitResult hit = context.player().raycast(context.player().getBlockInteractionRange(), 0, false);
            if (station == null || !(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) return null;
            String hud = "hud." + MiddleEarth.MOD_ID + ".forge.";
            if (section(context.world(), block.getBlockPos(), block.getPos()) == Section.FUEL) {
                // the fuel by type and count, and the current fuel's burn
                FuelBox fuel = station.fuel();
                List<ItemStack> items = fuel.getHeldStacks().stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
                Text text = fuel.burning() ? Text.translatable(hud + "burning") : items.isEmpty() ? Text.translatable(hud + "no_fuel") : Text.empty();
                return new HudView(items, List.of(), null, fuel.burning() ? fuel.burnLeft() : -1F, text);
            }
            if (station instanceof CoalForgeBlockEntity forge && forge.pot() != null) return net.sevenstars.middleearth.features.cooking.pot.PotClicks.hud(forge, context.world());
            if (station instanceof CoalForgeBlockEntity forge && forge.grille() != null) return HearthCooking.hud(forge);
            CrucibleLoad pot = station.crucible();
            if (pot != null && (station.crucibleAlone() || station.onCrucible(block.getPos()))) {
                String crucible = "hud." + MiddleEarth.MOD_ID + ".crucible.";
                List<ItemStack> items = pot.inputs().stream().map(ItemStack::copy).toList();
                MetalTypes metal = pot.storage() > 0 ? MetalTypes.fromValue(pot.metal()) : null;
                List<ItemStack> out = metal == null || metal == MetalTypes.EMPTY ? List.of() : List.of(new ItemStack(metal.getIcon()));
                float heat = pot.heatAt(context.world().getTime());
                String ingots = String.format("%.1f", pot.storage() / 144F);
                float melt = station instanceof net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeBlockEntity large ? large.meltProgress() : -1F;
                if (melt >= 0) return new HudView(items, out, null, melt, Text.translatable(crucible + "melting"));
                Text text = station.crucibleWantsHeat(context.world()) && !station.burning() ? Text.translatable(hud + "no_fuel")
                    : pot.storage() > 0 ? Text.translatable(crucible + (heat > 0 ? "molten" : "cooled"), ingots)
                    : !items.isEmpty() ? Text.translatable(crucible + "unmelted") : Text.translatable(crucible + "vessel_empty");
                return new HudView(items, out, null, heat > 0 ? heat : -1F, text);
            }
            List<ItemStack> pieces = station.bed().pieces().stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
            boolean work = station.bed().wantsHeat() || ForgeHold.heldAt(context.world(), station.self().getPos());
            Text text = !work ? Text.empty() : station.burning() ? Text.translatable(hud + "heating") : Text.translatable(hud + "no_fuel");
            return new HudView(pieces, List.of(), null, text);
        });
    }

    /** Which part of a forge block a point on it belongs to. */
    public static Section section(World world, BlockPos pos, Vec3d at) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof ForgeBlock) return state.get(ForgeBlock.PART) == ForgePart.TOP ? Section.FIRE : Section.FUEL;
        if (state.getBlock() instanceof net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeBlock) {
            return at.y < net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeBlock.anchor(pos, state).getY() ? Section.FUEL : Section.FIRE;
        }
        if (!(state.getBlock() instanceof CoalForgeBlock)) return Section.FUEL;
        double x = at.x - pos.getX(), y = at.y - pos.getY(), z = at.z - pos.getZ();
        return CoalForgeBlock.inCoals(state, x, y, z) ? Section.FIRE : Section.FUEL;
    }

    /** A plain click (or the tap) on this forge does something; on the server it is done. */
    public static boolean act(World world, PlayerEntity player, BlockHitResult hit) {
        ForgeStation station = ForgeStation.at(world, hit.getBlockPos());
        if (station == null) return false;
        Section section = section(world, hit.getBlockPos(), hit.getPos());
        ItemStack main = player.getMainHandStack();
        BlockPos pos = station.self().getPos();
        if (FuelBox.isFuel(world, main) && !RefineryTongsItem.heatable(main)) {
            if (station.fuel().fits(world, main)) {
                if (!world.isClient()) {
                    int added = station.fuel().add(world, main, player.isSneaking());
                    if (!player.isCreative()) main.decrement(added);
                    world.playSound(null, pos, SoundEvents.BLOCK_GRAVEL_PLACE, SoundCategory.BLOCKS, 0.6F, 1.2F);
                }
                return true;
            }
            if (section == Section.FIRE) {
                if (!world.isClient()) player.sendMessage(Text.translatable(LANG + "fuel_full"), true);
                return false;
            }
        }
        if (section == Section.FUEL) {
            if (!world.isClient()) station.fuel().open(player, station.fuelboxName());
            return true;
        }
        if (station instanceof CoalForgeBlockEntity forge) {
            Boolean grille = HearthCooking.click(world, player, forge, hit);
            if (grille != null) return grille;
        }
        HeatBed bed = station.bed();
        if (station.takesCrucible() && (CrucibleTongsItem.isCrucibleTongs(main) || main.isOf(SmithingItems.CRUCIBLE))) {
            return crucibleClick(world, player, station, main);
        }
        // the Large Forge's crucible: items go in to melt; crouching empty-handed takes the unmelted load back
        if (station.onCrucible(hit.getPos())) {
            CrucibleLoad pot = station.crucible();
            if (main.isEmpty()) {
                if (!player.isSneaking() || pot.inputs().isEmpty()) return false;
                if (!world.isClient()) {
                    for (ItemStack in : pot.inputs()) player.getInventory().offerOrDrop(in.copy());
                    station.setCrucible(pot.withoutInputs());
                }
                return true;
            }
            if (!RefineryTongsItem.isTongs(main)) {
                if (world instanceof net.minecraft.server.world.ServerWorld server) {
                    CrucibleLoad next = net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleInputs.insert(server, pot, main,
                        player.isSneaking(), player.isCreative());
                    if (next == null) return false;
                    station.setCrucible(next);
                    world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_HIT, SoundCategory.BLOCKS, 0.5F, 1.3F);
                }
                return true;
            }
        }
        if (RefineryTongsItem.heatable(main) && !RefineryTongsItem.isTongs(main) && bed.free() >= 0 && (station.crucible() == null || !station.crucibleAlone())) {
            if (!world.isClient()) {
                bed.place(player.isCreative() ? main.copy() : main);
                placed(world, station);
            }
            return true;
        }
        Hand tongsHand = ForgeHold.tongsHand(player);
        if (tongsHand == null) return false;
        ItemStack tongs = player.getStackInHand(tongsHand);
        ItemStack piece = RefineryTongsItem.held(tongs);
        if (piece.isEmpty()) {
            if (bed.pieces().stream().allMatch(ItemStack::isEmpty)) return false;
            if (!RefineryTongsItem.canGrip(tongs, bed.hottest())) {
                if (!world.isClient()) RefineryTongsItem.tooWeak(player);
                return false;
            }
            if (!world.isClient()) {
                RefineryTongsItem.hold(tongs, bed.takeHottest());
                RefineryTongsItem.wear(player, tongs);
                placed(world, station);
            }
            return true;
        }
        if (!RefineryTongsItem.heatable(piece)) return false;
        if (station.crucible() != null && station.crucibleAlone()) {
            if (!world.isClient()) player.sendMessage(Text.translatable(LANG + "crucible_in"), true);
            return false;
        }
        if (bed.free() < 0) {
            if (!world.isClient()) player.sendMessage(Text.translatable(LANG + "full"), true);
            return false;
        }
        if (!world.isClient()) {
            bed.place(piece);
            tongs.remove(DataComponentTypes.CONTAINER);
            RefineryTongsItem.wear(player, tongs);
            placed(world, station);
        }
        return true;
    }

    // a crucible set in the hearth (from crucible tongs or a Crucible item by hand) or lifted out with empty crucible tongs;
    // it takes the whole bed, so only an empty one
    private static boolean crucibleClick(World world, PlayerEntity player, ForgeStation station, ItemStack main) {
        CrucibleLoad in = station.crucible();
        boolean tongs = CrucibleTongsItem.isCrucibleTongs(main);
        CrucibleLoad held = tongs ? CrucibleTongsItem.load(main) : main.getOrDefault(DataComponentTypesME.CRUCIBLE_LOAD, CrucibleLoad.EMPTY);
        if (tongs && held == null) {
            if (in == null) return false;
            if (!world.isClient()) {
                CrucibleTongsItem.hold(main, in);
                station.setCrucible(null);
                placed(world, station);
            }
            return true;
        }
        if (in != null || station.crucibleAlone() && station.bed().pieces().stream().anyMatch(stack -> !stack.isEmpty())) {
            if (!world.isClient()) player.sendMessage(Text.translatable(LANG + (in != null ? "crucible_in" : "clear_for_crucible")), true);
            return false;
        }
        if (!world.isClient()) {
            station.setCrucible(held);
            if (tongs) CrucibleTongsItem.hold(main, null);
            else if (!player.isCreative()) main.decrement(1);
            placed(world, station);
        }
        return true;
    }

    /** The click would lay the tongs' piece in or hold it there: a tap or a hold decides which. */
    public static boolean tapOrHold(World world, PlayerEntity player, BlockHitResult hit) {
        ForgeStation station = ForgeStation.at(world, hit.getBlockPos());
        if (station == null || section(world, hit.getBlockPos(), hit.getPos()) != Section.FIRE) return false;
        ItemStack main = player.getMainHandStack();
        if (CrucibleTongsItem.isCrucibleTongs(main) || main.isOf(SmithingItems.CRUCIBLE)) return false;
        if (station instanceof CoalForgeBlockEntity forge && (forge.grille() != null || forge.pot() != null || main.isOf(CookingItems.HEARTH_GRILLE)
            || net.sevenstars.middleearth.features.cooking.pot.PotKind.of(main) != null)) return false;
        if (FuelBox.isFuel(world, main) && !RefineryTongsItem.heatable(main) && station.fuel().fits(world, main)) return false;
        if (RefineryTongsItem.heatable(main) && !RefineryTongsItem.isTongs(main) && station.bed().free() >= 0) return false;
        return ForgeHold.canHold(player, ForgeHold.tongsHand(player));
    }

    /** Swings the hand the click used: the tongs' off hand when they did the work. */
    public static ActionResult swing(World world, PlayerEntity player) {
        @Nullable Hand tongs = ForgeHold.tongsHand(player);
        boolean offHand = tongs == Hand.OFF_HAND && !RefineryTongsItem.heatable(player.getMainHandStack())
            && !FuelBox.isFuel(world, player.getMainHandStack());
        return offHand ? RefineryTongsItem.swingOffHand(world, player) : ActionResult.SUCCESS;
    }

    private static void placed(World world, ForgeStation station) {
        station.changed();
        world.playSound(null, station.self().getPos(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.6F, 1.3F);
    }
}
