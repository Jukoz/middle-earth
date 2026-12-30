package net.sevenstars.middleearth.entity.beasts.trolls;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.AnimationState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.sound.SoundsME;
import net.sevenstars.middleearth.utils.ItemTagsME;

public abstract class AbstractTrollEntity extends AbstractBeastEntity {
    // The smash wind-up lasts as long as the charge, so the smash lands as the charge ends
    public static final int WIND_UP_TICKS = 30;
    public static final int SMASH_COOLDOWN = 200;
    // Ticks into the smash animation where the downswing starts
    protected static final int DOWNSWING_TICK = 27;
    private static final double MAX_CHARGE_SPEED = 0.6; // Blocks per tick at the end of a charge
    private static final float CHARGE_DAMAGE = 10.0f;
    private static final double SMASH_REACH = 2.5;
    private static final double SMASH_RADIUS = 5.0;
    private static final double SMASH_HEIGHT = 1.5;
    // Flat bonus for a player rider, what Hard adds
    private static final float PLAYER_RIDER_DAMAGE_BONUS = 6.0f;

    public static final TrackedData<Boolean> SMASHING = DataTracker.registerData(AbstractTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    public final AnimationState smashingAnimationState = new AnimationState();
    private int smashingTime; // Used in server-side only
    private float smashingStrength; // Used in server-side only

    protected AbstractTrollEntity(EntityType<? extends AbstractTrollEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(SMASHING, false);
    }

    @Override
    public DispositionType getDisposition() {
        return DispositionType.EVIL;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isCommandItem(ItemStack stack) {
        return stack.isIn(ItemTagsME.BONES);
    }

    @Override
    public int chargeDuration() {
        return WIND_UP_TICKS;
    }

    @Override
    public int maxChargeCooldown() {
        return 300;
    }

    @Override
    public boolean canCharge() {
        LivingEntity target = this.getTarget();
        return super.canCharge() && !this.isSmashing() && target != null && this.squaredDistanceTo(target) > 20;
    }

    @Override
    public void startCharge() {
        super.startCharge();
        this.startSmash();
    }

    public boolean canSmash() {
        LivingEntity target = this.getTarget();
        return target != null && !this.isSmashing() && this.squaredDistanceTo(target) < 16;
    }

    @Override
    public void chargeAttack() {
        LivingEntity target = this.getTarget();

        if(!this.isTame() && !this.getEntityWorld().isClient()) { // Charge Attack for wild Troll
            if(target != null) {
                Vec3d direction = this.getEntityPos().relativize(target.getEntityPos()); // Vector from Troll to target entity
                this.setYaw((float) Math.toDegrees(Math.atan2(-direction.x, direction.z))); // Turning the troll into the right direction
                this.setChargeVelocity(direction);
            }
        }
        else if (this.getEntityWorld().isClient() && this.hasControllingPassenger()) { // Charge Attack for tamed Troll
            this.setChargeVelocity(this.getRotationVector());
        }

        if(this.getEntityWorld() instanceof ServerWorld serverWorld) {
            for(Entity entity : serverWorld.getOtherEntities(this, this.getBoundingBox().expand(0.2f, 0.0, 0.2f))) {
                if(this.canHitWithCharge(entity)
                        && entity.damage(serverWorld, attackSource(), CHARGE_DAMAGE + riderDamageBonus()) && entity instanceof LivingEntity living) {
                    knockAway(living, 1.5);
                }
            }
        }
    }

    // Starts as a stumble and eases into a run, so the speed rises with the square of the charge's progress
    private void setChargeVelocity(Vec3d direction) {
        double progress = MathHelper.clamp(1.0 - (double)(this.chargeTimeout - (maxChargeCooldown() - chargeDuration())) / chargeDuration(), 0.0, 1.0);
        this.setVelocity(direction
                .getHorizontal().normalize()
                .multiply(MAX_CHARGE_SPEED * progress * progress)
                .add(0, this.getVelocity().y, 0));
    }

    public void startSmash() {
        this.startSmash(this.random.nextBetween(75, 125));
    }

    // Percent; a rider's jump gives up to 100, AI rolls go to 125
    protected void startSmash(float strength) {
        this.setSmashing(true);
        this.smashingTime = this.age;
        this.smashingStrength = strength;
    }

    protected boolean skipToDownswing() {
        if(!this.isSmashing() || this.age - this.smashingTime >= DOWNSWING_TICK) {
            return false;
        }
        this.smashingTime = this.age - DOWNSWING_TICK;
        return true;
    }

    @Override
    public void tickMovement() {
        if(this.getEntityWorld() instanceof ServerWorld serverWorld && this.isAlive() && this.isSmashing() && this.age - this.smashingTime > WIND_UP_TICKS) {
            this.smashAttack(serverWorld);
        }
        super.tickMovement();
    }

    private void smashAttack(ServerWorld world) {
        // The fists land in front of the troll; everything within the radius and up to SMASH_HEIGHT off the ground is hit
        Vec3d impact = this.getEntityPos().add(Vec3d.fromPolar(0.0f, this.getBodyYaw()).multiply(SMASH_REACH));
        Box box = new Box(impact.subtract(SMASH_RADIUS, 0, SMASH_RADIUS), impact.add(SMASH_RADIUS, SMASH_HEIGHT, SMASH_RADIUS));

        double baseDamage = this.getAttributeBaseValue(EntityAttributes.ATTACK_DAMAGE);
        double weaponDamage = this.getWeaponStack().getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT)
                .applyOperations(EntityAttributes.ATTACK_DAMAGE, 0.0, EquipmentSlot.MAINHAND);
        float charge = this.smashingStrength / 100f;
        float damage = (float)((baseDamage + weaponDamage) * (0.4f + 0.6f * charge)) + riderDamageBonus();

        for(Entity entity : world.getOtherEntities(this, box)) {
            if(this.isValidTarget(entity) && isWithinSmashRadius(entity.getBoundingBox(), impact)) {
                if(entity.damage(world, attackSource(), damage) && entity instanceof LivingEntity living) {
                    knockAway(living, impact, 0.6 + 0.8 * charge);
                }
            }
        }
        // After the hits, a blocked one asks getWeaponDisableBlockingForSeconds
        this.setSmashing(false);

        spawnSmashParticles(world, BlockPos.ofFloored(impact));
        this.playSound(SoundsME.TROLL_SLAM, 1.5f, 1.0f);
    }

    private static void spawnSmashParticles(ServerWorld world, BlockPos impactBlock) {
        int radius = MathHelper.floor(SMASH_RADIUS);
        for(int x = -radius; x <= radius; x++) {
            for(int z = -radius; z <= radius; z++) {
                if(x * x + z * z > SMASH_RADIUS * SMASH_RADIUS) {
                    continue;
                }
                BlockPos ground = impactBlock.add(x, -1, z);
                BlockStateParticleEffect particles = new BlockStateParticleEffect(ParticleTypes.BLOCK, world.getBlockState(ground));
                world.spawnParticles(particles, ground.getX() + 0.5, impactBlock.getY(), ground.getZ() + 0.5, 7, 0.5, 0.3, 0.5, 0.2);
            }
        }
    }

    private static boolean isWithinSmashRadius(Box box, Vec3d impact) {
        double dx = Math.max(Math.max(box.minX - impact.x, impact.x - box.maxX), 0.0);
        double dz = Math.max(Math.max(box.minZ - impact.z, impact.z - box.maxZ), 0.0);
        return dx * dx + dz * dz <= SMASH_RADIUS * SMASH_RADIUS;
    }

    public void knockAway(LivingEntity target, double strength) {
        knockAway(target, this.getEntityPos(), strength);
    }

    private void knockAway(LivingEntity target, Vec3d origin, double strength) {
        Vec3d away = target.getEntityPos().subtract(origin).getHorizontal().normalize();
        target.takeKnockback(strength, -away.x, -away.z);
        // Player velocity is client authoritative unless flagged
        target.knockedBack = true;
    }

    // Fixed for a player rider, scales with difficulty for an NPC rider
    private float riderDamageBonus() {
        if(this.getControllingPassenger() instanceof PlayerEntity) {
            return PLAYER_RIDER_DAMAGE_BONUS;
        }
        return this.hasControllingPassenger() ? this.getEntityWorld().getDifficulty().getId() * 2 : 0.0f;
    }

    // Caused by the player, so world difficulty does not scale it. Dealt by the troll, so its charge and smash disable shields
    private DamageSource attackSource() {
        if(this.getControllingPassenger() instanceof PlayerEntity rider) {
            return this.getDamageSources().create(DamageTypes.PLAYER_ATTACK, this, rider);
        }
        return this.getDamageSources().mobAttack(this);
    }

    @Override
    public float getWeaponDisableBlockingForSeconds() {
        return this.isCharging() || this.isSmashing() ? 10.0f : 0f;
    }

    public boolean isSmashing() {
        return this.dataTracker.get(SMASHING);
    }

    private void setSmashing(boolean isSmashing) {
        this.dataTracker.set(SMASHING, isSmashing);
    }

    @Override
    protected void setupAnimationStates() {
        if(this.isSmashing()) {
            this.smashingAnimationState.startIfNotRunning(this.age);
        }
        else if(this.smashingAnimationState.getTimeInMilliseconds(this.age) >= 2000) {
            this.smashingAnimationState.stop();
        }
    }

    // The horse base class plays hoof sounds on jumps and landings
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if(sound == SoundEvents.ENTITY_HORSE_JUMP || sound == SoundEvents.ENTITY_HORSE_LAND) {
            sound = SoundsME.CAVE_TROLL_STEP;
        }
        else if(sound == SoundEvents.ENTITY_CAMEL_DASH) { // Remove weird charge sound
            return;
        }
        super.playSound(sound, volume, pitch);
    }
}
