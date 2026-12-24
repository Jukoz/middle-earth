package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.features.npcs.settlement.Errands;
import org.jetbrains.annotations.Nullable;

// Draws its bow on an animal and looses it with no arrow
public class HuntGoal extends BoutGoal {
    private static final int BOUT = 200;
    // Blocks to its prey at most
    private static final int RANGE = 16;
    // Ticks the bow is held drawn, slower than in a fight on purpose, and between two shots
    private static final int DRAW = 40, REST = 40;

    private @Nullable AnimalEntity prey;

    public HuntGoal(NpcEntity npc) {
        super(npc, BOUT);
    }

    @Override
    protected boolean finds(BlockPos place) {
        prey = npc.duties().doing(Duties.Kind.HUNT) ? getServerWorld(npc).getClosestEntity(Errands.prey(npc, npc.getBoundingBox().expand(RANGE)),
                TargetPredicate.createNonAttackable().setBaseMaxDistance(RANGE), npc, npc.getX(), npc.getY(), npc.getZ()) : null;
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
    protected Item tool() {
        return Items.BOW;
    }

    @Override
    protected int stroke(ServerWorld world) {
        if(!npc.isUsingItem()) {
            npc.setCurrentHand(Hand.MAIN_HAND);
            return DRAW;
        }
        npc.clearActiveItem();
        RangedGoal.playLoose(npc);
        return REST;
    }

    @Override
    public void stop() {
        npc.clearActiveItem();
        super.stop();
    }
}
