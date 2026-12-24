package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcBobberEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.features.npcs.settlement.Errands;
import org.jetbrains.annotations.Nullable;

// On a bank it casts, waits and reels in, with nothing on the line
public class FishGoal extends BoutGoal {
    private static final int BOUT = 500;
    // Ticks the line is out, and between two casts
    private static final int WAIT = 100, WAIT_SPREAD = 80, REST = 30;
    // Vanilla's rod with the line out, which it shows only for a player
    private static final Identifier CAST_ROD = MiddleEarth.id("fishing_rod_cast");

    private @Nullable BlockPos water;
    // On the water or on its way there, null with the line in
    private @Nullable NpcBobberEntity bobber;

    public FishGoal(NpcEntity npc) {
        super(npc, BOUT);
    }

    @Override
    protected boolean finds(BlockPos place) {
        water = npc.duties().doing(Duties.Kind.FISH) ? Errands.water(npc.getEntityWorld(), place).orElse(null) : null;
        return water != null;
    }

    // The bobber can go by itself, as when its chunk unloads
    @Override
    protected boolean lasts() {
        return npc.getEntityWorld().getFluidState(water).isIn(FluidTags.WATER) && (bobber == null || !bobber.isRemoved());
    }

    @Override
    protected Vec3d aim() {
        return Vec3d.ofCenter(water);
    }

    @Override
    protected Item tool() {
        return Items.FISHING_ROD;
    }

    @Override
    protected int stroke(ServerWorld world) {
        npc.swingHand(Hand.MAIN_HAND);
        if(bobber == null) {
            castOut();
            npc.playSound(SoundEvents.ENTITY_FISHING_BOBBER_THROW, 0.5f, 1);
            return WAIT + npc.getRandom().nextInt(WAIT_SPREAD + 1);
        }
        reelIn();
        npc.playSound(SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE, 0.5f, 1);
        return REST;
    }

    @Override
    public void stop() {
        if(bobber != null)
            reelIn();
        super.stop();
    }

    private void castOut() {
        bobber = NpcBobberEntity.cast(npc, water);
        showRod(CAST_ROD);
    }

    private void reelIn() {
        bobber.discard();
        bobber = null;
        showRod(Items.FISHING_ROD.getComponents().get(DataComponentTypes.ITEM_MODEL));
    }

    private void showRod(Identifier model) {
        ItemStack held = npc.getMainHandStack();
        if(held.isOf(Items.FISHING_ROD))
            held.set(DataComponentTypes.ITEM_MODEL, model);
    }
}
