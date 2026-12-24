package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.features.npcs.settlement.Errands;

import java.util.Comparator;

// Draws its bow on an animal and looses it with no arrow
public class HuntGoal extends WorkGoal {
    private static final int BOUT = 200;
    // Blocks to its prey at most
    private static final int RANGE = 16;
    // Ticks the bow is held drawn, and between two shots
    private static final int DRAW = 40, REST = 40;

    private AnimalEntity prey;

    public HuntGoal(NpcEntity npc) {
        super(npc, BOUT);
    }

    @Override
    protected boolean finds() {
        prey = npc.duties().doing(Duties.Kind.HUNT) ? Errands.prey(npc, npc.getBoundingBox().expand(RANGE)).stream()
                .filter(npc::canSee).min(Comparator.comparingDouble(npc::squaredDistanceTo)).orElse(null) : null;
        return prey != null;
    }

    @Override
    protected boolean lasts() {
        return prey.isAlive() && npc.isInRange(prey, RANGE);
    }

    @Override
    protected Vec3d aim() {
        return prey.getEyePos();
    }

    @Override
    protected int stroke(ServerWorld world) {
        if(!npc.isUsingItem()) {
            npc.setCurrentHand(Hand.MAIN_HAND);
            return DRAW;
        }
        npc.clearActiveItem();
        npc.playSound(SoundEvents.ENTITY_ARROW_SHOOT, 1, 1 / (npc.getRandom().nextFloat() * 0.4f + 0.8f));
        return REST;
    }

    @Override
    public void stop() {
        npc.clearActiveItem();
        super.stop();
    }
}
