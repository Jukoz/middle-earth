package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.EntityTypeTagsME;

// The old thrush of Erebor: a small spotted songbird on the raven's model and flight.
// Shyer at close range than the ravens but quicker to settle.
public class ThrushEntity extends RavenEntity {
    public ThrushEntity(EntityType<? extends AnimalEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createThrushAttributes() {
        return createRavenAttributes().add(EntityAttributes.MAX_HEALTH, 3.0).add(EntityAttributes.FLYING_SPEED, 0.5);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new EscapeDangerGoal(this, 1.3));
        goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 4.0F, 1.0, 1.4));
        goalSelector.add(2, new FleeEntityGoal<>(this, LivingEntity.class, 4.0F, 1.0, 1.4, living -> living.getType().isIn(EntityTypeTagsME.WILD_PREDATORS)));
        goalSelector.add(3, new FlyGoal(this, 1.0));
        goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        goalSelector.add(5, new LookAroundGoal(this));
    }

    @Override
    protected float callPitch() {
        return 1.6F;
    }
}
