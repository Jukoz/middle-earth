package net.sevenstars.middleearth.entity.ghost;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

// A faded Noldorin warrior haunting the deep halls of Himring. It drifts about the spot it was laid in, barely there,
// until someone near it opens a grave, a chest or a dig spot. Then it comes for them through the walls, its touch
// slowing them and leaving them faintly aglow, until it has chased for HUNT_TICKS or they are CALM_DISTANCE away, when
// it fades back to its spot. Only blades of elven make (the ghost_bane tag) can hurt it, and a light held in the off
// hand (ghost_ward) keeps it at arm's length. It leaves nothing behind
public class HimringGhostEntity extends HostileEntity {
    public static final TagKey<Item> BANE = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("ghost_bane"));
    public static final TagKey<Item> WARD = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("ghost_ward"));
    private static final TrackedData<Boolean> ROUSED = DataTracker.registerData(HimringGhostEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final int HUNT_TICKS = 400;
    private static final double CALM_DISTANCE = 16;
    private static final double DISTURB_REACH = 12;
    private static final double WARD_DISTANCE = 4;
    private static final double WANDER = 3;
    private static final double HUNT_SPEED = 0.12;
    private static final double DRIFT_SPEED = 0.03;
    private static final int ATTACK_COOLDOWN = 30;
    private static final int TOUCH_TICKS = 60;

    private @Nullable BlockPos home;
    private @Nullable Vec3d drift;
    private int hunt;
    private int cooldown;

    public HimringGhostEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.setNoGravity(true);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 20.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 3.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.25)
                .add(EntityAttributes.FOLLOW_RANGE, CALM_DISTANCE);
    }

    // rouses the ghosts within reach of a disturbed grave, chest or dig spot against the one who disturbed it
    public static void disturb(ServerWorld world, BlockPos pos, PlayerEntity player) {
        if (player.isCreative() || player.isSpectator()) return;
        for (HimringGhostEntity ghost : world.getEntitiesByClass(HimringGhostEntity.class, new Box(pos).expand(DISTURB_REACH), ghost -> true)) {
            ghost.rouse(player);
        }
    }

    public boolean isRoused() {
        return dataTracker.get(ROUSED);
    }

    private void rouse(PlayerEntity player) {
        if (!isRoused()) playSound(SoundEvents.ENTITY_VEX_CHARGE, 1.0f, 0.5f);
        setTarget(player);
        hunt = HUNT_TICKS;
        dataTracker.set(ROUSED, true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(ROUSED, false);
    }

    // passes through walls the way a vex does
    @Override
    public void tick() {
        this.noClip = true;
        super.tick();
        this.noClip = false;
        this.setNoGravity(true);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (home == null) home = getBlockPos();
        if (cooldown > 0) cooldown--;
        LivingEntity target = getTarget();
        if (isRoused() && (target == null || !target.isAlive() || --hunt <= 0 || squaredDistanceTo(target) > CALM_DISTANCE * CALM_DISTANCE
                || target instanceof PlayerEntity player && (player.isCreative() || player.isSpectator()))) {
            fade(world);
            return;
        }
        if (isRoused() && target != null) hunt(world, target);
        else wander();
    }

    private void hunt(ServerWorld world, LivingEntity target) {
        getLookControl().lookAt(target, 30, 30);
        Vec3d to = target.getEyePos().subtract(0, 0.5, 0).subtract(getEntityPos());
        double distance = to.length();
        boolean warded = target.getOffHandStack().isIn(WARD) || target.getMainHandStack().isIn(WARD);
        if (warded && distance < WARD_DISTANCE) {
            // the light holds it off: back away and circle at the edge of it
            setVelocity(to.normalize().multiply(-HUNT_SPEED * 0.6));
            return;
        }
        setVelocity(distance < 1.2 ? Vec3d.ZERO : to.normalize().multiply(HUNT_SPEED));
        if (distance < 1.8 && cooldown == 0 && !warded) {
            cooldown = ATTACK_COOLDOWN;
            if (tryAttack(world, target)) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, TOUCH_TICKS, 1));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, TOUCH_TICKS, 0));
            }
        }
    }

    private void wander() {
        if (home == null) return;
        Vec3d at = getEntityPos();
        if (drift == null || at.squaredDistanceTo(drift) < 0.5 || random.nextInt(120) == 0) {
            drift = Vec3d.ofBottomCenter(home).add((random.nextDouble() * 2 - 1) * WANDER, random.nextDouble() * 0.6, (random.nextDouble() * 2 - 1) * WANDER);
        }
        Vec3d to = drift.subtract(at);
        setVelocity(to.lengthSquared() < 0.01 ? Vec3d.ZERO : to.normalize().multiply(DRIFT_SPEED));
        getLookControl().lookAt(drift.x, drift.y + 1.5, drift.z);
    }

    // gone in a breath of cold air, to drift about its own spot again
    private void fade(ServerWorld world) {
        world.spawnParticles(ParticleTypes.SOUL, getX(), getBodyY(0.5), getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_VEX_DEATH, SoundCategory.HOSTILE, 0.6f, 0.4f);
        setTarget(null);
        hunt = 0;
        dataTracker.set(ROUSED, false);
        if (home != null) refreshPositionAndAngles(Vec3d.ofBottomCenter(home), getYaw(), getPitch());
        setVelocity(Vec3d.ZERO);
    }

    // only a blow or shot from a weapon of elven make bites (thorns and the like do not); a struck ghost is roused
    // against whoever struck it
    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.damage(world, source, amount);
        ItemStack weapon = source.getWeaponStack();
        boolean struck = source.isOf(DamageTypes.PLAYER_ATTACK) || source.isIn(DamageTypeTags.IS_PROJECTILE);
        boolean bane = struck && weapon != null && weapon.isIn(BANE);
        if (source.getAttacker() instanceof PlayerEntity player && !player.isCreative() && !player.isSpectator()) rouse(player);
        if (!bane) {
            if (source.getAttacker() != null) playSound(SoundEvents.ENTITY_VEX_AMBIENT, 1.0f, 0.4f);
            return false;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public boolean handleFallDamage(double fallDistance, float damagePerDistance, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean canBreatheInWater() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_VEX_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return 0.5f + random.nextFloat() * 0.1f;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        if (home != null) view.putLong("Home", home.asLong());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        home = view.getOptionalLong("Home").map(BlockPos::fromLong).orElse(null);
    }
}
