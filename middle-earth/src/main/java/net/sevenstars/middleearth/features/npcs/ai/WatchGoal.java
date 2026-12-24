package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;

import java.util.EnumSet;

// A guard where its duties took it stands and looks out: the way it sees furthest, rather away from the middle of the site
public class WatchGoal extends Goal {
    private static final int LOOK = 80, LOOK_SPREAD = 80;
    private static final int WAYS = 8;
    private static final double VIEW = 16;
    // What facing straight out is worth, as a share of the full view
    private static final double OUTWARD = 0.5;

    private final NpcEntity npc;
    private Vec3d at;
    private long end;

    public WatchGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    // Once a second, and one try in three: a pause between looks, in which it can glance at someone passing
    @Override
    public boolean canStart() {
        return (npc.age + npc.getId()) % 20 == 0 && npc.getRandom().nextInt(3) == 0 && !npc.hasVehicle() && stands();
    }

    private boolean stands() {
        return npc.getTarget() == null && Duties.guards(npc) && npc.isInPositionTargetRange() && NpcSchedule.link(npc).filter(npc.getPositionTarget()::equals).isPresent();
    }

    @Override
    public boolean shouldContinue() {
        return npc.getEntityWorld().getTime() < end && stands();
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        at = lookout();
        end = npc.getEntityWorld().getTime() + LOOK + npc.getRandom().nextInt(LOOK_SPREAD + 1);
    }

    @Override
    public void tick() {
        npc.getLookControl().lookAt(at.x, at.y, at.z);
    }

    private Vec3d lookout() {
        Vec3d eyes = npc.getEyePos();
        Vec3d out = npc.household().refuge().map(site -> eyes.subtract(site.centre()).multiply(1, 0, 1).normalize()).orElse(Vec3d.ZERO);
        double turn = npc.getRandom().nextDouble();
        Vec3d best = eyes;
        double most = Double.NEGATIVE_INFINITY;
        for(int i = 0; i < WAYS; i++) {
            double angle = (i + turn) * MathHelper.TAU / WAYS;
            Vec3d way = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
            Vec3d end = eyes.add(way.multiply(VIEW));
            double seen = npc.getEntityWorld().raycast(new RaycastContext(eyes, end, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, npc)).getPos().distanceTo(eyes);
            double worth = seen / VIEW + OUTWARD * way.dotProduct(out);
            if(worth > most) {
                most = worth;
                best = end;
            }
        }
        return best;
    }
}
