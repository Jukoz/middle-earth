package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// Vanilla's melee goal for one that fights, with a weapon in each hand striking in turn and sooner
public class StrikeGoal extends MeleeAttackGoal {
    // Ticks taken off vanilla's 20 between blows, so that a dagger in the off hand is worth having
    private static final int DUAL_HASTE = 6;
    // Blocks within which it stays on an enemy that has moved off a step
    private static final double CLOSE = 5;
    // Ticks between walks at one that has moved off: vanilla's next can be a second or two away
    private static final int REPATH = 5;
    // Blocks between the two at which it stops, or it walks on into its enemy. A mount takes longer to stop
    private static final double GAP = 0.3, MOUNTED_GAP = 0.8;

    private final NpcEntity npc;
    private final double speed;
    private int repath;

    // Not pausing when idle: that setting ends a fight with an enemy outside the home radius
    public StrikeGoal(NpcEntity npc, double speed) {
        super(npc, speed, false);
        this.npc = npc;
        this.speed = speed;
    }

    // Vanilla tries once a second, and a try in mid-air finds no path: an enemy whose blows knock it up as often would keep it from ever striking back
    @Override
    public boolean canStart() {
        return npc.fights() && npc.isUp() && (npc.footed() || npc.hasVehicle()) && super.canStart();
    }

    // Vanilla ends it as the walk does, right beside the enemy, and starts it again no sooner than a second on
    @Override
    public boolean shouldContinue() {
        return super.shouldContinue() || npc.fights() && npc.getTarget().isAlive() && isClose(npc.getTarget());
    }

    // To its very spot: a walk to within a block, as vanilla's, can end just out of reach
    @Override
    public void tick() {
        super.tick();
        LivingEntity target = npc.getTarget();
        if(target == null)
            return;
        EntityNavigation navigation = npc.getNavigation();
        repath--;
        if(hasClosedOn(target))
            navigation.stop();
        else if(repath <= 0 && navigation.isIdle() && !npc.isInAttackRange(target) && navigation.startMovingAlong(navigation.findPathTo(target, 0), speed))
            repath = REPATH;
    }

    // Mount to mount when they ride
    private boolean hasClosedOn(LivingEntity target) {
        if(npc.getControllingVehicle() instanceof CaveTrollEntity troll)
            return troll.hasClosedOn(target);
        double gap = npc.hasVehicle() ? MOUNTED_GAP : GAP;
        return npc.isInAttackRange(target) && npc.getRootVehicle().getBoundingBox().squaredMagnitude(target.getRootVehicle().getBoundingBox()) <= gap * gap;
    }

    private boolean isClose(LivingEntity target) {
        return npc.isInRange(target, CLOSE) && npc.getVisibilityCache().canSee(target);
    }

    @Override
    protected boolean isCooledDown() {
        return getCooldown() <= (npc.dualWields() ? DUAL_HASTE : 0);
    }

    @Override
    protected void attack(LivingEntity target) {
        if(canAttack(target) && npc.faces(target)) {
            resetCooldown();
            npc.strike(getServerWorld(npc), target);
        }
    }
}
