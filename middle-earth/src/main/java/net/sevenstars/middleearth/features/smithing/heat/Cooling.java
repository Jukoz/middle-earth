package net.sevenstars.middleearth.features.smithing.heat;

import net.sevenstars.middleearth.features.smithing.block.forge.ForgeHold;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.features.smithing.metal.SmithingMetal;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;

/**
 * Hot metal cools on its own away from the fire: every piece and metal alike, slowly while glowing and ever faster as
 * it darkens, so a piece reads hot for most of its cooling. Full heat ({@link HeatSource#KEPT_MAX}) to cold takes four
 * minutes, the last 10 degrees five seconds. Hot things that are no smithing metal (the forge's dino nuggets) keep a
 * steady {@link #OTHER_SECONDS}. Once a second this cools players' inventories (pieces in tongs too, except one being held in
 * a fire or forge) and dropped items; set-down pieces and anvils call {@link #cool} from their own ticks. Server only.
 */
public final class Cooling {
    private static final float OTHER_SECONDS = 100F;
    /**
     * Degrees lost per second at heat h: RATE_AT_COLD * e^(-FALLOFF * h). Solved so that 120 to 0 takes 240 s and
     * 10 to 0 takes 5 s (120-85 in 135 s, 85-45 in 71 s, 45-10 in 28 s).
     */
    private static final double RATE_AT_COLD = 2.22273, FALLOFF = 0.0207586;

    private Cooling() {}

    /** Heat after {@code seconds} out of the fire from {@code start}, on the same curve in closed form (no rounding). */
    public static double after(double start, double seconds) {
        double left = Math.exp(FALLOFF * start) - RATE_AT_COLD * FALLOFF * Math.max(0, seconds);
        return left <= 1 ? 0 : Math.log(left) / FALLOFF;
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getTime() % 20 != 0) return;
            for (ServerPlayerEntity player : world.getPlayers()) {
                coolInventory(world, player);
            }
            for (Entity entity : world.iterateEntities()) {
                if (entity instanceof ItemEntity item && RefineryTongsItem.isHot(item.getStack())) {
                    ItemStack stack = item.getStack().copy();
                    if (cool(world, stack)) item.setStack(stack);
                }
            }
        });
    }

    private static void coolInventory(ServerWorld world, ServerPlayerEntity player) {
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (RefineryTongsItem.isTongs(stack)) {
                if (player.isUsingItem() && player.getActiveItem() == stack) continue; // in the fire
                if (ForgeHold.holds(player)) continue; // in a forge
                ItemStack piece = RefineryTongsItem.held(stack);
                if (cool(world, piece)) RefineryTongsItem.hold(stack, piece);
            } else {
                cool(world, stack);
            }
        }
    }

    /**
     * One second of cooling, in place; true when the stack changed. Heat is whole degrees, so a fractional loss is
     * rounded up by chance to keep the right average rate.
     */
    public static boolean cool(World world, ItemStack stack) {
        TemperatureDataComponent temperature = stack.get(DataComponentTypesME.TEMPERATURE_DATA);
        if (temperature == null) return false;
        double perSecond = SmithingMetal.of(world.getRegistryManager(), stack) == null ? HeatSource.KEPT_MAX / OTHER_SECONDS
            : RATE_AT_COLD * Math.exp(-FALLOFF * temperature.temperature());
        int loss = (int) perSecond + (world.random.nextDouble() < perSecond - (int) perSecond ? 1 : 0);
        if (loss <= 0) return false;
        int left = temperature.temperature() - loss;
        if (left <= 0) {
            stack.remove(DataComponentTypesME.TEMPERATURE_DATA);
        } else {
            stack.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(left));
        }
        return true;
    }
}
