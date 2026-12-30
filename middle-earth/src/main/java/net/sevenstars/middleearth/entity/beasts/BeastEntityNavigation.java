package net.sevenstars.middleearth.entity.beasts;

import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public class BeastEntityNavigation extends MobNavigation {
    public BeastEntityNavigation(MobEntity mobEntity, World world) {
        super(mobEntity, world);
    }

    // Vanilla hands back the path under way when the last search had this target, even one for somewhere else
    @Override
    protected @Nullable Path findPathToAny(Set<BlockPos> targets, int range, boolean above, int distance, float length) {
        Path underWay = currentPath;
        if(underWay != null && !targets.contains(underWay.getTarget()))
            currentPath = null;
        Path path = super.findPathToAny(targets, range, above, distance, length);
        currentPath = underWay;
        return path;
    }

    @Override
    protected boolean isAtValidPosition() {
        return super.isAtValidPosition() && !((AbstractBeastEntity)entity).isSitting();
    }
}
