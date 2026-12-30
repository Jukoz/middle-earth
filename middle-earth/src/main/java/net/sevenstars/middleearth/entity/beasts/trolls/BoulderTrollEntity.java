package net.sevenstars.middleearth.entity.beasts.trolls;

import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;
import net.sevenstars.middleearth.entity.goals.*;
import net.sevenstars.middleearth.entity.projectile.boulder.BoulderEntity;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.sound.SoundsME;

import java.util.List;

public abstract class BoulderTrollEntity extends AbstractTrollEntity {
    private static final int THROW_COOLDOWN = 200;
    // Ticks into the throw animation where the arms swing
    private static final int THROW_RELEASE_TICK = 37;

    private int throwCooldown = 100;
    public final AnimationState throwingAnimationState = new AnimationState();

    private int throwingAnimationTimeout = 0;
    private int bondingTries = 0;
    private int bondingTimeout = 0;

    public static final TrackedData<Boolean> THROWING = DataTracker.registerData(BoulderTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    protected BoulderTrollEntity(EntityType<? extends BoulderTrollEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return AnimalEntity.createAnimalAttributes()
                .add(EntityAttributes.MOVEMENT_SPEED, 0.35f)
                .add(EntityAttributes.MAX_HEALTH, 120.0)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(EntityAttributes.ATTACK_SPEED, 0.9)
                .add(EntityAttributes.FOLLOW_RANGE, 28.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 10.0)
                .add(EntityAttributes.STEP_HEIGHT, 1.25)
                .add(EntityAttributes.JUMP_STRENGTH, 0.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(2, new BeastSitGoal(this));
        this.goalSelector.add(2, new TrollSmashGoal(this));
        this.goalSelector.add(3, new MeleeAttackGoal(this, 0.9f, false));
        this.goalSelector.add(4, new ChargeAttackGoal(this));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 1.0));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 6.0f));
        this.goalSelector.add(7, new LookAroundGoal(this));
        this.targetSelector.add(1, new BeastTrackOwnerAttackerGoal((AbstractBeastEntity) this));
        this.targetSelector.add(2, new BeastAttackWithOwnerGoal((AbstractBeastEntity)this));
        this.targetSelector.add(3, new BeastRevengeGoal(this, new Class[0]));
    }

    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(THROWING, false);
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        if(!this.firstUpdate && THROWING.equals(data)) {
            this.throwCooldown = this.throwCooldown == 0 ? THROW_COOLDOWN : this.throwCooldown;
        }
        super.onTrackedDataSet(data);
    }

    @Override
    protected void setupAnimationStates() {
        super.setupAnimationStates();
        if (this.idleAnimationTimeout <= 0) {
            this.idleAnimationTimeout = this.random.nextInt(40) + 80;
            this.idleAnimationState.start(this.age);
        } else {
            --this.idleAnimationTimeout;
        }
        if(this.isSitting()) {
            this.sittingAnimationState.startIfNotRunning(this.age);
        }
        else {
            this.sittingAnimationState.stop();
        }

        if(this.isThrowing() && this.throwingAnimationTimeout <= 0) {
            this.throwingAnimationTimeout = 100;
            this.throwingAnimationState.start(this.age);
        }else {
            --this.throwingAnimationTimeout;
        }
        if(isThrowing()) {
            this.setMovementSpeed(0);
        }

        if(!this.isThrowing()) {
            this.throwingAnimationState.stop();
        }
    }

    @Override
    public void tick() {
        super.tick();

        if(throwCooldown == 0 && this.getTarget() != null && !isSmashing()) {
            if(this.squaredDistanceTo(this.getTarget()) >= 25 && !this.hasPassengers() && canThrow()) {
                this.setThrowing(true);
                throwCooldown = THROW_COOLDOWN;
            }
        }
        if(this.isThrowing() && !this.getEntityWorld().isClient()) {
            tickThrow();
        }
        if(throwCooldown > 0) {
            --this.throwCooldown;
        }

        if (!this.getEntityWorld().isClient()) {
            if(this.bondingTimeout > 0) {
                this.bondingTimeout--;
            }
        }
    }

    private void tickThrow() {
        int throwTicks = THROW_COOLDOWN - this.throwCooldown;
        boolean holdingBoulder = throwTicks <= THROW_RELEASE_TICK;
        if(!canThrow() || throwTicks >= throwDuration() || holdingBoulder && this.getTarget() == null) {
            this.setThrowing(false);
            return;
        }
        if(holdingBoulder) {
            this.setVelocity(Vec3d.ZERO);
        }
        if(throwTicks == THROW_RELEASE_TICK) {
            throwAttack(this.getTarget());
        }
    }

    // Length of the throw animation in ticks
    protected abstract int throwDuration();

    // Trolls would otherwise walk on the horse hooves they inherit
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundsME.CAVE_TROLL_STEP, 1.5f, 1.0f);
    }

    @Override
    public List<RaceType> getCompatibleRaces() {
        return List.of();
    }

    @Override
    public boolean usesTameness() {
        return false;
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity controllingPlayer) {
        return (float)this.getAttributeValue(EntityAttributes.MOVEMENT_SPEED) * 0.5f;
    }

    @Override
    public boolean isFoodItem(ItemStack itemStack) {
        return false;
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        if(this.isSmashing()) {
            return false;
        }
        this.attackTicksLeft = ATTACK_COOLDOWN;
        this.getEntityWorld().sendEntityStatus(this, EntityStatuses.PLAY_ATTACK_SOUND);
        float f = this.getAttackDamage();
        float g = (int)f > 0 ? f / 2.0f + (float)this.random.nextInt((int)f) : f;
        boolean bl = target.damage(world, this.getDamageSources().mobAttack(this), g);
        if (bl) {
            double d;
            if (target instanceof LivingEntity) {
                LivingEntity livingEntity = (LivingEntity)target;
                d = livingEntity.getAttributeValue(EntityAttributes.KNOCKBACK_RESISTANCE);
            } else {
                d = 0.0;
            }
            double e = Math.max(0.0, 1.0 - d);
            target.setVelocity(target.getVelocity().multiply(1f + (0.8f * e))); //.add(0.0, (double)0.1f * e, 0.0));
        }
        this.playSound(SoundEvents.ENTITY_HOGLIN_ATTACK, 1.5f, 0.8f);
        return bl;
    }

    @Override
    public boolean shouldAttackWhenMounted() {
        return true;
    }

    public boolean canThrow() {
        return this.isAlive() && !this.isSitting();
    }

    @Override
    public boolean canCharge() {
        return super.canCharge() && !this.isThrowing();
    }

    public void setThrowing(boolean throwing) {
        this.dataTracker.set(THROWING, throwing);
    }

    public boolean isThrowing() {
        return this.dataTracker.get(THROWING);
    }

    @Override
    public boolean isBondingItem(ItemStack itemStack) {
        return false;
    }

    public int getBondingTimeout() {
        return bondingTimeout;
    }
    public void setBondingTimeout(int bondingTimeout) {
        this.bondingTimeout = bondingTimeout;
    }

    @Override
    public void tryBonding(PlayerEntity player) {

        if(player.isCreative()) {
            tameBeast(player);
            this.getEntityWorld().sendEntityStatus(this, EntityStatuses.ADD_POSITIVE_PLAYER_REACTION_PARTICLES);
            this.setChargeTimeout(0);
        }
        else if(this.getBondingTimeout() <= 0) {
            if(random.nextFloat() <= 0.4f) {
                this.bondingTries++;
                if(bondingTries == 3) {
                    tameBeast(player);
                    this.getEntityWorld().sendEntityStatus(this, EntityStatuses.ADD_POSITIVE_PLAYER_REACTION_PARTICLES);
                    this.setChargeTimeout(0);
                }
            }
            player.getMainHandStack().decrement(1);
            this.setBondingTimeout(40);

        }
    }

    private void throwAttack(LivingEntity target) {
        Vec3d rotationVec = this.getRotationVec(1.0f);
        BoulderEntity boulder = new BoulderEntity(EntitiesME.BOULDER, this.getEntityWorld());
        boulder.setOwner(this);
        boulder.setPosition(this.getX() + rotationVec.x * 2.0f, this.getBodyY(0.75f), this.getZ() + rotationVec.z * 2.0f);
        double x = target.getX() - boulder.getX();
        double y = target.getBodyY(0.3333333333333333) - boulder.getY();
        double z = target.getZ() - boulder.getZ();

        // Lift for the boulder's gravity (0.03) and drag (0.99) at launch speed 1.3, fitted up to the follow range
        double squaredDistance = x * x + z * z;
        double lift = squaredDistance * (0.0102 + 0.0000018 * squaredDistance);
        boulder.setVelocity(x, y + lift, z, 1.3f, 6 - this.getEntityWorld().getDifficulty().getId() * 2);
        this.getEntityWorld().spawnEntity(boulder);
    }
}
