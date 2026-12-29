package net.sevenstars.middleearth.entity.beasts.trolls;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.AnimationState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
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
    static final byte SKIP_TO_DOWNSWING_STATUS = 100;
    private static final double MAX_CHARGE_SPEED = 0.6; // Blocks per tick at the end of a charge
    private static final float CHARGE_DAMAGE = 10.0f;
    // Flat bonus for a player rider, what Hard adds
    private static final float PLAYER_RIDER_DAMAGE_BONUS = 6.0f;

    public static final TrackedData<Boolean> SMASHING = DataTracker.registerData(AbstractTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    public final AnimationState smashingAnimationState = new AnimationState();
    private final TrollSmash smash = new TrollSmash(this);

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
        if(!(this.getEntityWorld() instanceof ServerWorld serverWorld)) {
            // A player rider steers from its client
            if(this.getControllingPassenger() instanceof PlayerEntity) {
                this.setChargeVelocity(this.getRotationVector());
            }
            return;
        }

        // A mob rider's troll runs at its target as a wild one does
        LivingEntity target = this.getTarget();
        boolean steersItself = !this.isTame() || this.getMobRider() != null;
        if(target != null && steersItself) {
            Vec3d direction = this.getEntityPos().relativize(target.getEntityPos()); // Vector from Troll to target entity
            this.setYaw((float) Math.toDegrees(Math.atan2(-direction.x, direction.z))); // Turning the troll into the right direction
            this.setChargeVelocity(direction);
        }

        for(Entity entity : serverWorld.getOtherEntities(this, this.getBoundingBox().expand(0.2f, 0.0, 0.2f))) {
            if(!this.isOwnSide(entity) && entity.damage(serverWorld, attackSource(), CHARGE_DAMAGE + riderDamageBonus()) && entity instanceof LivingEntity living) {
                knockAway(living, 1.5);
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
        this.smash.windUp(this.random.nextBetween(75, 125));
    }

    public TrollSmash smash() {
        return this.smash;
    }

    @Override
    public void tickMovement() {
        if(this.getEntityWorld() instanceof ServerWorld serverWorld) {
            this.smash.tick(serverWorld);
        }
        super.tickMovement();
    }

    public void knockAway(LivingEntity target, double strength) {
        knockAway(target, this.getEntityPos(), strength);
    }

    void knockAway(LivingEntity target, Vec3d origin, double strength) {
        Vec3d away = target.getEntityPos().subtract(origin).getHorizontal().normalize();
        target.takeKnockback(strength, -away.x, -away.z);
        // Player velocity is client authoritative unless flagged
        target.knockedBack = true;
    }

    // The stat a player would have holding the troll's weapon
    public double weaponStat(RegistryEntry<EntityAttribute> attribute, double base) {
        return this.getMainHandStack().getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT)
                .applyOperations(attribute, base, EquipmentSlot.MAINHAND);
    }

    // Fixed for a player rider, scales with difficulty for a mob rider
    public float riderDamageBonus() {
        if(this.getControllingPassenger() instanceof PlayerEntity) {
            return PLAYER_RIDER_DAMAGE_BONUS;
        }
        return this.getMobRider() != null ? this.getEntityWorld().getDifficulty().getId() * 2 : 0.0f;
    }

    // Player-sourced, so world difficulty does not scale it
    public DamageSource attackSource() {
        if(this.getControllingPassenger() instanceof PlayerEntity rider) {
            return this.getDamageSources().playerAttack(rider);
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

    void setSmashing(boolean isSmashing) {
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

    @Override
    public void handleStatus(byte status) {
        if(status == SKIP_TO_DOWNSWING_STATUS) {
            this.smashingAnimationState.start(this.age - TrollSmash.DOWNSWING_TICK);
        }
        else {
            super.handleStatus(status);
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
