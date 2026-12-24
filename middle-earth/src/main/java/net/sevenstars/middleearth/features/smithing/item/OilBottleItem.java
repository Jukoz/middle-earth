package net.sevenstars.middleearth.features.smithing.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;

/**
 * A Bottle of Oil: a level of an oil cauldron or barrel, carried. Poured over a hot piece held in tongs in the other
 * hand, it quenches the piece on the spot; a bottle holds three such quenches (its durability bar), then it is an empty
 * glass bottle again. Only an untouched bottle can fill a vessel, so a vessel never gains part of a level.
 */
public class OilBottleItem extends Item {
    public static final int QUENCHES = 3;

    public OilBottleItem(Settings settings) {
        super(settings);
    }

    public static boolean full(ItemStack stack) {
        return stack.getDamage() == 0;
    }

    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        ItemStack bottle = player.getStackInHand(hand);
        ItemStack tongs = player.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
        if (!RefineryTongsItem.isTongs(tongs)) return ActionResult.PASS;
        ItemStack piece = RefineryTongsItem.held(tongs);
        if (piece.isEmpty() || !RefineryTongsItem.isHot(piece)) return ActionResult.PASS;
        if (world instanceof ServerWorld server) {
            // the piece hangs a little in front of the smith, below the eyes
            Vec3d at = player.getEyePos().add(player.getRotationVec(1F).multiply(0.8)).add(0, -0.5, 0);
            RefineryTongsItem.quench(server, at, tongs, piece, player, true);
            server.playSound(null, player.getBlockPos(), SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.PLAYERS, 0.6F, 1.1F);
            if (!player.isCreative()) {
                int used = bottle.getDamage() + 1;
                if (used >= QUENCHES) {
                    player.setStackInHand(hand, new ItemStack(Items.GLASS_BOTTLE));
                } else {
                    bottle.set(DataComponentTypes.DAMAGE, used);
                }
            }
        }
        return ActionResult.SUCCESS;
    }
}
