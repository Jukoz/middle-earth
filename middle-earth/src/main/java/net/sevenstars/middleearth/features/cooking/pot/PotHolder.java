package net.sevenstars.middleearth.features.cooking.pot;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Whatever holds a cooking pot: the pot's own block, or a coal forge with one set in its coals. */
public interface PotHolder {
    /** The pot, or null when this holder has none. */
    @Nullable CookPot pot();

    @Nullable PotKind potKind();

    boolean potHeated();

    /** The liquid's middle in world coordinates, for bubbles. */
    Vec3d potSurface();

    /** True when the pot sits in a hearth's coals and can be lifted out. */
    default boolean potLiftable() {
        return false;
    }

    /** Takes the (empty) pot off its hearth. */
    default void liftPot() {}

    void potChanged();

    static @Nullable PotHolder of(@Nullable BlockEntity entity) {
        return entity instanceof PotHolder holder && holder.pot() != null ? holder : null;
    }
}
