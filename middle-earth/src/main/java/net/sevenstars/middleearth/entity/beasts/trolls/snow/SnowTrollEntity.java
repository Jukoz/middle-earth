package net.sevenstars.middleearth.entity.beasts.trolls.snow;

import net.sevenstars.middleearth.entity.beasts.trolls.BoulderTrollEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;
import net.sevenstars.middleearth.entity.goals.BeastActiveTargetGoal;
import net.sevenstars.middleearth.entity.goals.BeastRevengeGoal;
import net.sevenstars.middleearth.entity.goals.ChargeAttackGoal;
import net.sevenstars.middleearth.entity.goals.TrollSmashGoal;
import net.sevenstars.middleearth.entity.goals.TargetPlayerGoal;
import net.sevenstars.middleearth.entity.npcs.NpcEntity;

public class SnowTrollEntity extends BoulderTrollEntity {
    public SnowTrollEntity(EntityType<? extends SnowTrollEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return AnimalEntity.createAnimalAttributes()
                .add(EntityAttributes.MOVEMENT_SPEED, 0.35f)
                .add(EntityAttributes.MAX_HEALTH, 180.0)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(EntityAttributes.ATTACK_SPEED, 0.65)
                .add(EntityAttributes.FOLLOW_RANGE, 28.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 14.0)
                .add(EntityAttributes.STEP_HEIGHT, 1.25)
                .add(EntityAttributes.JUMP_STRENGTH, 0.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(1, new TrollSmashGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 0.9f, false));
        this.goalSelector.add(3, new ChargeAttackGoal(this));
        this.goalSelector.add(4, new WanderAroundFarGoal(this, 1.0));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 6.0f));
        this.goalSelector.add(6, new LookAroundGoal(this));
        this.targetSelector.add(1, new BeastRevengeGoal(this));
        this.targetSelector.add(2, new TargetPlayerGoal(this));
        this.targetSelector.add(4, new BeastActiveTargetGoal<>(this, NpcEntity.class, true));
        this.targetSelector.add(5, new BeastActiveTargetGoal<>(this, AnimalEntity.class, true,
                (target, world) -> !(target instanceof AbstractBeastEntity beast && beast.getDisposition() == this.getDisposition())));
    }

    @Override
    protected int throwDuration() {
        return 70;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        super.playStepSound(pos, state);
        this.playSound(SoundEvents.BLOCK_SNOW_STEP, 1.0f, 0.7f);
    }
}
