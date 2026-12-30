package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.FuzzyTargeting;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcAlarm;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.Refuge;

import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

// Away from the enemy, then back to the refuge, and a stand against it once cornered. Vanilla's flee goal has no refuge, cover or cornering
public class FleeGoal extends Goal {
    // Blocks from the enemy: within NEAR it hops away, beyond CLEAR it is clear
    private static final double NEAR = 16;
    private static final double CLEAR = 24;
    // Blocks one hop may reach across and up or down, as vanilla's flee goal
    private static final int HOP = 16;
    private static final int HOP_Y = 7;
    // Blocks a hop's path must gain: vanilla hands back a path to the nearest point it can reach
    private static final double GAIN = 3;
    private static final int TRIES = 5;
    // Ticks of hops finding nowhere, with the enemy near, that count as cornered: a few misses by chance are not
    private static final int CORNER_TICKS = 40;
    // Ticks between tries while it stands with nowhere picked
    private static final int RETRY_INTERVAL = 5;
    // Blocks within which a cornered commoner faces its enemy and strikes one within reach, and never walks at it. Further off it flees again
    private static final double CLOSE = 8;
    // Ticks between blows, as vanilla's melee goal
    private static final int BLOW_INTERVAL = 20;

    private final NpcEntity npc;
    private final double speed;
    // Ticks to the next try for a hop once the last is walked
    private int retry;
    // World time of the first of the hops in a row that found nowhere, -1 when the last found a way
    private long missingSince = -1;
    // The enemy it stands against from then on, while that one is close
    private @Nullable UUID cornered;
    private int cooldown;

    public FleeGoal(NpcEntity npc, double speed) {
        this.npc = npc;
        this.speed = speed;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    // A blow starts it from any distance, as an archer's arrow does. The last hop is walked to its end
    @Override
    public boolean canStart() {
        LivingEntity enemy = npc.getTarget();
        forget(enemy);
        if(!fleeing(enemy))
            return false;
        return isCornered(enemy) || npc.footed() && (near(enemy) || struck() || !home());
    }

    @Override
    public boolean shouldContinue() {
        LivingEntity enemy = npc.getTarget();
        forget(enemy);
        if(!fleeing(enemy))
            return false;
        return isCornered(enemy) || npc.squaredDistanceTo(enemy) < CLEAR * CLEAR || struck() || !npc.getNavigation().isIdle() || !home();
    }

    @Override
    public void start() {
        missingSince = -1;
        if(isCornered(npc.getTarget()))
            stand();
        else
            hop();
    }

    @Override
    public boolean shouldRunEveryTick() {
        return true;
    }

    // A hop is walked to its end before the next, as vanilla's flee goal does
    @Override
    public void tick() {
        LivingEntity enemy = npc.getTarget();
        if(enemy == null)
            return;
        if(!isCornered(enemy)) {
            if(--retry <= 0 && npc.getNavigation().isIdle() && npc.footed())
                hop();
            return;
        }
        npc.lookAtEntity(enemy, 30, 30);
        npc.getLookControl().lookAt(enemy, 30, 30);
        if(--cooldown <= 0 && npc.isInAttackRange(enemy) && npc.faces(enemy) && npc.getVisibilityCache().canSee(enemy)) {
            cooldown = BLOW_INTERVAL;
            npc.strike(getServerWorld(npc), enemy);
        }
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
    }

    private boolean fleeing(@Nullable LivingEntity enemy) {
        return enemy != null && enemy.isAlive() && !npc.fights();
    }

    public boolean isCornered(@Nullable LivingEntity enemy) {
        return enemy != null && enemy.getUuid().equals(cornered);
    }

    // Cornered no longer, with that enemy gone or moved off
    private void forget(@Nullable LivingEntity enemy) {
        if(cornered != null && (!isCornered(enemy) || !close(enemy))) {
            cornered = null;
            missingSince = -1;
        }
    }

    private boolean close(LivingEntity enemy) {
        return npc.squaredDistanceTo(enemy) < CLOSE * CLOSE;
    }

    private void stand() {
        npc.getNavigation().stop();
        cooldown = 0;
    }

    private boolean near(LivingEntity enemy) {
        return npc.squaredDistanceTo(enemy) < NEAR * NEAR;
    }

    // Within two seconds, as long as vanilla remembers it
    private boolean struck() {
        return npc.getRecentDamageSource() != null;
    }

    // With no refuge, anywhere clear will do
    private boolean home() {
        return npc.household().refuge().map(refuge -> refuge.holds(npc)).orElse(true);
    }

    private void hop() {
        retry = RETRY_INTERVAL;
        LivingEntity enemy = npc.getTarget();
        Path path = choose(enemy);
        if(path != null)
            npc.getNavigation().startMovingAlong(path, speed);
        if(path != null || !near(enemy)) {
            missingSince = -1;
            return;
        }
        long now = npc.getEntityWorld().getTime();
        if(missingSince < 0)
            missingSince = now;
        else if(now - missingSince >= CORNER_TICKS && close(enemy)) {
            cornered = enemy.getUuid();
            stand();
        }
    }

    private @Nullable Path choose(LivingEntity enemy) {
        Optional<Refuge> refuge = npc.household().refuge();
        if(refuge.isPresent() && !near(enemy) && !refuge.get().holds(npc)) {
            Path path = back(enemy, refuge.get());
            // Nor does it stand under fire for want of a way back
            if(path != null || !struck())
                return path;
        }
        return away(enemy, refuge);
    }

    // Towards the nearest fighter of its own, or it would bring the enemy to a neighbour
    private @Nullable Path away(LivingEntity enemy, Optional<Refuge> refuge) {
        Optional<Vec3d> helper = NpcAlarm.helper(npc).map(NpcEntity::getEntityPos);
        Path path = pathTo(pos -> onItsSide(pos, enemy) && refuge.map(r -> r.keeps(npc, pos)).orElse(true),
                pos -> distance(pos, enemy.getEntityPos()) - helper.map(spot -> distance(pos, spot)).orElse(0.0));
        return path != null && distance(path, enemy.getEntityPos()) >= npc.distanceTo(enemy) + GAIN ? path : null;
    }

    // Nearest the middle, clear of the enemy
    private @Nullable Path back(LivingEntity enemy, Refuge refuge) {
        Path path = pathTo(pos -> onItsSide(pos, enemy) && refuge.keeps(npc, pos) && pos.getSquaredDistance(enemy.getEntityPos()) >= NEAR * NEAR, pos -> -pos.getSquaredDistance(refuge.centre()));
        return path != null && distance(path, refuge.centre()) + GAIN <= Math.sqrt(npc.squaredDistanceTo(refuge.centre())) && distance(path, enemy.getEntityPos()) >= NEAR ? path : null;
    }

    // So the way there does not pass the enemy
    private boolean onItsSide(BlockPos pos, LivingEntity enemy) {
        return pos.getSquaredDistance(npc.getEntityPos()) < pos.getSquaredDistance(enemy.getEntityPos());
    }

    // Vanilla's picker never keeps a spot scored minus infinity, and misses often. A spot is at most HOP away, so a way twice that is a detour not worth taking
    private @Nullable Path pathTo(Predicate<BlockPos> allowed, ToDoubleFunction<BlockPos> score) {
        Vec3d spot = null;
        for(int i = 0; i < TRIES && spot == null; i++)
            spot = FuzzyTargeting.find(npc, HOP, HOP_Y, pos -> allowed.test(pos) ? score.applyAsDouble(pos) : Double.NEGATIVE_INFINITY);
        Path path = spot == null ? null : npc.getNavigation().findPathTo(BlockPos.ofFloored(spot), 0, HOP * 2);
        return path == null || path.getEnd() == null ? null : path;
    }

    private static double distance(Path path, Vec3d to) {
        return distance(path.getEnd().getBlockPos(), to);
    }

    private static double distance(BlockPos from, Vec3d to) {
        return Math.sqrt(from.getSquaredDistance(to));
    }
}
