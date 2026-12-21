package net.sevenstars.middleearth.features.cooking.hearth;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.CookingItems;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlockEntity;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.wheel.HudView;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Clicks on a coal forge's coals that concern a grille or a crockpot: laying a grille in (an empty bed only), food on
 * and off it, lifting it out again by crouching empty-handed over a bare grille, and setting a crockpot in the coals or
 * on an empty grille. Runs on both sides like ForgeClicks; the client
 * has no recipes, so it accepts any food it has room for and lets the server decide.
 */
public final class HearthCooking {
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".hearth.";
    private static final String HUD = "hud." + MiddleEarth.MOD_ID + ".hearth.";

    private HearthCooking() {}

    /** The click's outcome when the grille decides it, else null to let the forge go on as usual. */
    public static @Nullable Boolean click(World world, PlayerEntity player, CoalForgeBlockEntity forge, BlockHitResult hit) {
        ItemStack main = player.getMainHandStack();
        HearthGrille grille = forge.grille();
        net.sevenstars.middleearth.features.cooking.pot.PotKind kind = net.sevenstars.middleearth.features.cooking.pot.PotKind.of(main);
        // a pot goes down in bare coals, or stands on an empty grille
        if (kind != null && forge.pot() == null) {
            if (grille != null ? !grille.isEmpty() : forge.crucible() != null || forge.bed().pieces().stream().anyMatch(stack -> !stack.isEmpty())) {
                if (!world.isClient()) player.sendMessage(Text.translatable(LANG + "clear_for_pot"), true);
                return false;
            }
            if (!world.isClient()) {
                forge.setPot(kind);
                if (!player.isCreative()) main.decrement(1);
                sound(world, forge.getPos(), SoundEvents.BLOCK_DECORATED_POT_PLACE, 0.9F);
            }
            return true;
        }
        if (forge.pot() != null) {
            return net.sevenstars.middleearth.features.cooking.pot.PotClicks.click(world, player, forge, forge.getPos(), hit.getSide());
        }
        if (main.isOf(CookingItems.HEARTH_GRILLE)) {
            if (grille != null) return false;
            if (forge.crucible() != null || forge.bed().pieces().stream().anyMatch(stack -> !stack.isEmpty())) {
                if (!world.isClient()) player.sendMessage(Text.translatable(LANG + "clear_for_grille"), true);
                return false;
            }
            if (!world.isClient()) {
                forge.setGrille(new HearthGrille());
                if (!player.isCreative()) main.decrement(1);
                sound(world, forge.getPos(), SoundEvents.BLOCK_CHAIN_PLACE, 0.9F);
            }
            return true;
        }
        if (grille == null) return null;
        Vec3d local = hit.getPos().subtract(Vec3d.of(forge.getPos()));
        if (main.isEmpty()) {
            int spot = grille.nearest(local, true);
            if (spot >= 0) {
                if (!world.isClient()) {
                    player.getInventory().offerOrDrop(grille.take(spot));
                    forge.changed();
                    sound(world, forge.getPos(), SoundEvents.ENTITY_ITEM_PICKUP, 1.2F);
                }
                return true;
            }
            if (!player.isSneaking()) return false;
            if (!world.isClient()) {
                forge.setGrille(null);
                player.getInventory().offerOrDrop(new ItemStack(CookingItems.HEARTH_GRILLE));
                sound(world, forge.getPos(), SoundEvents.BLOCK_CHAIN_BREAK, 0.9F);
            }
            return true;
        }
        // smithing tools and pieces have no place on a grille
        if (RefineryTongsItem.isTongs(main) || CrucibleTongsItem.isCrucibleTongs(main) || main.isOf(SmithingItems.CRUCIBLE)
            || RefineryTongsItem.heatable(main)) return false;
        if (!grille.hasFree()) {
            if (!world.isClient()) player.sendMessage(Text.translatable(LANG + "full"), true);
            return false;
        }
        if (!(world instanceof ServerWorld server)) return true;
        if (HearthGrille.recipe(server, main).isEmpty()) {
            player.sendMessage(Text.translatable(LANG + "wont_cook"), true);
            return false;
        }
        // crouching lays one on every free spot
        int spot = grille.nearest(local, false);
        do {
            ItemStack from = player.isCreative() ? main.copy() : main;
            if (!grille.put(server, spot, from)) break;
            spot = grille.nearest(local, false);
        } while (player.isSneaking() && spot >= 0 && !main.isEmpty());
        forge.changed();
        sound(world, forge.getPos(), SoundEvents.BLOCK_CAMPFIRE_CRACKLE, 1.0F);
        return true;
    }

    /** The hover HUD over a grille: the food on it, its heat state and how far the cooking has come. */
    public static HudView hud(CoalForgeBlockEntity forge) {
        HearthGrille grille = forge.grille();
        List<ItemStack> items = grille.food().stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
        HearthGrille.Heat heat = grille.heat(forge.burning());
        Text text = items.isEmpty() ? Text.translatable(HUD + "empty")
            : Text.translatable(HUD + heat.name().toLowerCase(java.util.Locale.ROOT));
        float progress = heat == HearthGrille.Heat.COOKING ? grille.progress() : -1F;
        return new HudView(items, List.of(), null, progress, text);
    }

    private static void sound(World world, BlockPos pos, net.minecraft.sound.SoundEvent sound, float pitch) {
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, 0.6F, pitch);
    }
}
