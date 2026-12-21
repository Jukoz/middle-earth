package net.sevenstars.middleearth.features.world.fellowship;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LazyEntityReference;
import net.minecraft.entity.Ownable;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.player.PlayerEntity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Friendly fire between members: damage (which carries knockback with it) and harmful potion effects from a member,
 * their pet, or anything they threw or shot, never land on another member or that member's pets. Placed fire, lava
 * and TNT have no reliable owner and are not covered.
 */
public final class FellowshipFriendlyFire {
    private static final int OWNER_DEPTH = 4;

    private FellowshipFriendlyFire() {}

    public static boolean blocks(Entity target, @Nullable Entity source) {
        if (source == null)
            return false;
        UUID victim = side(target), attacker = side(source);
        return victim != null && attacker != null && !victim.equals(attacker) && Fellowships.sameFellowship(victim, attacker);
    }

    /** The player an entity fights for: itself, a pet's owner, or whoever shot, threw or cast it. */
    public static @Nullable UUID side(@Nullable Entity entity) {
        for (int i = 0; i < OWNER_DEPTH && entity != null; i++) {
            if (entity instanceof PlayerEntity player)
                return player.getUuid();
            if (entity instanceof Tameable pet) {
                // the owner may be offline, so go by the stored id
                LazyEntityReference<?> owner = pet.getOwnerReference();
                return owner == null ? null : owner.getUuid();
            }
            entity = entity instanceof Ownable owned ? owned.getOwner() : null;
        }
        return null;
    }
}
