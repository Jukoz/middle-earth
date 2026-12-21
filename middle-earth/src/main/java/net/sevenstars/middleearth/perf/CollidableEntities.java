package net.sevenstars.middleearth.perf;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.Set;

/**
 * Moving entities ask the world for other entities they can't walk through. Only classes that override isCollidable
 * (boats, minecarts, shulkers and the like) can answer yes, and there are few of them, so the server keeps those in
 * a set and skips the search when none is near. -Dmiddleearth.collidableSet=false asks the world every time.
 */
public final class CollidableEntities {
    public static final boolean ENABLED = PerfSettings.flag("collidableSet", true);
    private static final Set<Entity> TRACKED = new ReferenceOpenHashSet<>();
    private static final ClassValue<Boolean> CAN_COLLIDE = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("isCollidable", Entity.class).getDeclaringClass() != Entity.class;
            } catch (NoSuchMethodException e) {
                return true;
            }
        }
    };

    private CollidableEntities() {
    }

    public static void track(Entity entity) {
        if (CAN_COLLIDE.get(entity.getClass())) TRACKED.add(entity);
    }

    public static void untrack(Entity entity) {
        TRACKED.remove(entity);
    }

    /** False only when no tracked collidable in this world touches the box, so the world search would find nothing. */
    public static boolean anyNear(World world, Entity self, Box box) {
        if (TRACKED.isEmpty()) return false;
        Box grown = box.expand(1.0E-7);
        for (Entity other : TRACKED) {
            if (other != self && other.getEntityWorld() == world && other.getBoundingBox().intersects(grown)) return true;
        }
        return false;
    }
}
