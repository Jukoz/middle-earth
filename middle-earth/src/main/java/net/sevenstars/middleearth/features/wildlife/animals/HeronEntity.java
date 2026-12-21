package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

// Grey heron: stands still in the shallows for long spells, steps slowly along the shore and
// flies off when a player comes within ten blocks. Shares the ravens' flight and spawn cap.
public class HeronEntity extends RavenEntity {
    public HeronEntity(EntityType<? extends AnimalEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createHeronAttributes() {
        return createRavenAttributes()
            .add(EntityAttributes.MAX_HEALTH, 10.0)
            .add(EntityAttributes.FLYING_SPEED, 0.5)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.18);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new EscapeDangerGoal(this, 1.4));
        goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 10.0F, 1.2, 1.6));
        goalSelector.add(3, new WanderAroundGoal(this, 0.6, 200));
        goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
        goalSelector.add(5, new LookAroundGoal(this));
    }
}
