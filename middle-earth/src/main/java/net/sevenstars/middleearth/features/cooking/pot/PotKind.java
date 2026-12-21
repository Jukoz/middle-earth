package net.sevenstars.middleearth.features.cooking.pot;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.features.cooking.CookingBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * The cooking pots there are: only the crockpot now. Floor, rim and foot are in model pixels: where the liquid sits
 * empty and full, and the lowest point of the pot's body.
 */
public enum PotKind implements StringIdentifiable {
    CROCKPOT(1F, 1, 6.5F, 0);

    public final float speed, floor, rim, foot;

    PotKind(float speed, float floor, float rim, float foot) {
        this.speed = speed;
        this.floor = floor;
        this.rim = rim;
        this.foot = foot;
    }

    public Block block() {
        return CookingBlocks.CROCKPOT;
    }

    public static @Nullable PotKind of(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CookingPotBlock pot ? pot.kind : null;
    }

    /** The kind saved under {@code name}, or null for a retired pot (those vanish). */
    public static @Nullable PotKind byName(String name) {
        for (PotKind kind : values()) if (kind.asString().equals(name)) return kind;
        return null;
    }

    @Override
    public String asString() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
