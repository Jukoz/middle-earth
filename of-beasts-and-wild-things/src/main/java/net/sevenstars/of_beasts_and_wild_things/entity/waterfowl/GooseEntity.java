package net.sevenstars.of_beasts_and_wild_things.entity.waterfowl;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.of_beasts_and_wild_things.item.ItemsWT;
import net.sevenstars.of_beasts_and_wild_things.sound.SoundEventWT;

/**
 * Fierce: an adult goose goes for anyone who comes within 4 blocks without seeds in hand, stands its ground when hit,
 * and gives up once they are 10 blocks off or show seeds (unless they hit it). Variants: greylag, white farm goose.
 * Borrows the swan's honks, pitched up.
 */
public class GooseEntity extends WaterfowlEntity {
    public GooseEntity(EntityType<? extends AnimalEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createGooseAttributes() {
        return AnimalEntity.createAnimalAttributes()
            .add(EntityAttributes.MAX_HEALTH, 8.0)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.25)
            .add(EntityAttributes.ATTACK_DAMAGE, 1.0);
    }

    @Override
    protected void initGoals() {
        super.initGoals();
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.3, false));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false,
            (target, world) -> target.squaredDistanceTo(this) < 16.0 && !holdsFood(target)) {
            @Override
            public boolean shouldContinue() {
                LivingEntity target = GooseEntity.this.getTarget();
                if (target != null && (target.squaredDistanceTo(GooseEntity.this) > 100.0
                    || holdsFood(target) && GooseEntity.this.getAttacker() != target)) return false;
                return super.shouldContinue();
            }
        });
    }

    @Override
    protected boolean panics() {
        return this.isBaby() || this.isOnFire();
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        return !this.isBaby() && super.canTarget(target);
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        world.sendEntityStatus(this, EntityStatuses.PLAY_ATTACK_SOUND);
        return super.tryAttack(world, target);
    }

    @Override
    protected int variantCount() {
        return 2;
    }

    @Override
    protected Item egg() {
        return ItemsWT.GOOSE_EGG;
    }

    @Override
    public float getSoundPitch() {
        return super.getSoundPitch() * 1.25F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEventWT.SWAN_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEventWT.SWAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEventWT.SWAN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEventWT.SWAN_STEP, 0.3F, 1.2F);
    }
}
