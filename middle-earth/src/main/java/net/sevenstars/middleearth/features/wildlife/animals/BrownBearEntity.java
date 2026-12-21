package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.entity.AnimationState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.PolarBearEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

// Brown bear: a polar bear's temper (neutral, angry when hurt or near its cubs) on the
// assets repo's Beorning model. Rearing up to warn plays the model's roar.
public class BrownBearEntity extends PolarBearEntity {
    public final AnimationState roarState = new AnimationState();

    public BrownBearEntity(EntityType<? extends PolarBearEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createBrownBearAttributes() {
        return PolarBearEntity.createPolarBearAttributes().add(EntityAttributes.MAX_HEALTH, 34.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (getEntityWorld().isClient()) roarState.setRunning(isWarning(), age);
    }

    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity mate) {
        return EastAnimals.BROWN_BEAR.create(world, SpawnReason.BREEDING);
    }
}
