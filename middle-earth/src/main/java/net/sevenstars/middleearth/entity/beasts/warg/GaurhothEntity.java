package net.sevenstars.middleearth.entity.beasts.warg;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.GoatEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.WolfSoundVariants;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.MiddleEarth;
import net.minecraft.util.Identifier;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.sevenstars.middleearth.entity.beasts.broadhoof.BroadhoofGoatEntity;
import net.sevenstars.middleearth.entity.beasts.great_horn.GreatHornEntity;
import net.sevenstars.middleearth.entity.goals.BeastActiveTargetGoal;
import net.sevenstars.middleearth.entity.goals.BeastRevengeGoal;
import net.sevenstars.middleearth.entity.goals.ChargeAttackGoal;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.ResourceItemsME;
import org.jetbrains.annotations.Nullable;

// The werewolves of Taur-nu-Fuin: a warg's body housing a fell spirit, larger, near black, never tamed or ridden. They
// hunt in packs in the dark under the pines, and the pack's howl when it finds its prey dims the sight of those near.
// Now and then a larger alpha, of Draugluin's kin, leads them.
// No common blow ends one: at no health left it falls writhing for a while and then rises again, unless its wounds are
// salted with silver while it lies there, or the felling blow itself is silver. It also mends slowly, unless silver-wounded.
public class GaurhothEntity extends WargEntity {
    private static final TrackedData<Boolean> ALPHA = DataTracker.registerData(GaurhothEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final float ALPHA_CHANCE = 0.08f;
    private static final int HOWL_COOLDOWN = 20 * 30;
    private static final double HOWL_RANGE = 24;
    private static final TrackedData<Boolean> DOWNED = DataTracker.registerData(GaurhothEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    public static final TagKey<Item> SALTING_SILVER = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "werewolf_salting_silver"));
    public static final TagKey<Item> SILVER_WEAPONS = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "silver_weapons"));
    private static final int DOWNED_TICKS = 20 * 20;
    private static final int REGEN_INTERVAL = 20 * 5;
    private static final int SILVER_WOUND_TICKS = 20 * 10;
    private int howlCooldown;
    private int downedTicks;
    private int silverWound;
    private int salted;
    // set only for the length of a damage call that may truly kill
    private boolean lethal;

    public GaurhothEntity(EntityType<? extends WargEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 10;
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return WargEntity.setAttributes()
                .add(EntityAttributes.MAX_HEALTH, 60.0d)
                .add(EntityAttributes.ATTACK_DAMAGE, 6.0d)
                .add(EntityAttributes.ARMOR, 6.0d)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.45d)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.6d)
                .add(EntityAttributes.FOLLOW_RANGE, 40.0d)
                .add(EntityAttributes.SCALE, 1.35d);
    }

    // in the dark like any monster: at night, or under the forest's own shade. They are the only monster in
    // Taur-nu-Fuin, so without a chance of their own they would fill the whole monster cap there
    private static final int NATURAL_SPAWN_ODDS = 6;

    public static boolean canSpawn(EntityType<GaurhothEntity> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        if (reason == SpawnReason.NATURAL && random.nextInt(NATURAL_SPAWN_ODDS) != 0) return false;
        return HostileEntity.canSpawnInDark(type, world, reason, pos, random);
    }

    // an animal favours grass and daylight; a monster favours the dark
    @Override
    public float getPathfindingFavor(BlockPos pos, WorldView world) {
        return -world.getPhototaxisFavor(pos);
    }

    @Override
    protected void initAttributes(Random random) {
        // fixed, unlike a warg's bred spread
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(3, new MeleeAttackGoal(this, 2, true));
        this.goalSelector.add(4, new PackChargeGoal(this, maxChargeCooldown()));
        this.goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
        this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        this.goalSelector.add(9, new LookAroundGoal(this));
        this.targetSelector.add(1, new BeastRevengeGoal(this, new Class[0]).setGroupRevenge());
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, (target, world) -> !GaurhothPelt.isDisguised(target, this)));
        this.targetSelector.add(10, new BeastActiveTargetGoal<>(this, BroadhoofGoatEntity.class, true));
        this.targetSelector.add(10, new BeastActiveTargetGoal<>(this, GreatHornEntity.class, true));
        this.targetSelector.add(11, new BeastActiveTargetGoal<>(this, SheepEntity.class, true));
        this.targetSelector.add(12, new BeastActiveTargetGoal<>(this, GoatEntity.class, true));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(ALPHA, false);
        builder.add(DOWNED, false);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putBoolean("Alpha", isAlpha());
        view.putInt("DownedTicks", isDowned() ? downedTicks : 0);
        view.putInt("Salted", salted);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        this.dataTracker.set(ALPHA, view.getBoolean("Alpha", false));
        this.downedTicks = view.getInt("DownedTicks", 0);
        this.salted = view.getInt("Salted", 0);
        this.dataTracker.set(DOWNED, downedTicks > 0);
    }

    public boolean isAlpha() {
        return this.dataTracker.get(ALPHA);
    }

    public boolean isDowned() {
        return this.dataTracker.get(DOWNED);
    }

    private int silverNeeded() {
        return isAlpha() ? 3 : 1;
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        // a shared no-baby pack data, else the horse base makes 1 in 5 of the pack a cub
        if (entityData == null) entityData = new PassiveEntity.PassiveData(false);
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        if (this.random.nextFloat() < ALPHA_CHANCE) {
            this.dataTracker.set(ALPHA, true);
            this.getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(100.0d);
            this.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE).setBaseValue(9.0d);
            this.getAttributeInstance(EntityAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.8d);
            this.getAttributeInstance(EntityAttributes.SCALE).setBaseValue(1.7d);
            this.setHealth(this.getMaxHealth());
        }
        return data;
    }

    @Override
    public void tick() {
        super.tick();
        if (howlCooldown > 0) howlCooldown--;
        if (!(this.getEntityWorld() instanceof ServerWorld world) || !this.isAlive()) return;
        if (isDowned()) {
            if (this.age % 30 == 0)
                this.playSound(SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.Type.ANGRY).whineSound().value(), 1.0f, 0.5f);
            if (--downedTicks <= 0) rise(world);
        } else if (silverWound > 0) {
            silverWound--;
        } else if (this.age % REGEN_INTERVAL == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.0f);
        }
    }

    @Override
    public boolean isImmobile() {
        return super.isImmobile() || isDowned();
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        boolean bypass = source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY);
        ItemStack weapon = source.getWeaponStack();
        boolean silver = weapon != null && weapon.isIn(SILVER_WEAPONS);
        if (isDowned() && !bypass) return false;
        if (silver) silverWound = SILVER_WOUND_TICKS;
        lethal = bypass || silver;
        try {
            return super.damage(world, source, amount);
        } finally {
            lethal = false;
        }
    }

    // a blow that would kill fells it instead, unless that blow may truly kill
    @Override
    public void setHealth(float health) {
        // only a lethal blow kills: fall damage and other routes that skip damage() just keep a fallen one fallen
        if (health <= 0 && !lethal && this.getEntityWorld() instanceof ServerWorld) {
            super.setHealth(1.0f);
            if (!isDowned()) fall();
            return;
        }
        super.setHealth(health);
    }

    private void fall() {
        this.dataTracker.set(DOWNED, true);
        downedTicks = DOWNED_TICKS;
        salted = 0;
        this.setTarget(null);
        this.getNavigation().stop();
        this.setCharging(false);
        this.setHasCharged(false);
        this.setVelocity(0, this.getVelocity().y, 0);
        this.playSound(SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.Type.ANGRY).hurtSound().value(), 2.0f, 0.4f);
    }

    private void rise(ServerWorld world) {
        this.dataTracker.set(DOWNED, false);
        salted = 0;
        super.setHealth(this.getMaxHealth() / 2);
        howlCooldown = 0;
        howl(world);
    }

    // silver on the wounds of a fallen one ends it; an alpha takes more
    private void salt(ServerWorld world, PlayerEntity player) {
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getBodyY(0.5), this.getZ(), 12, 0.4, 0.3, 0.4, 0.02);
        this.playSound(SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, 1.2f, 0.7f);
        if (++salted < silverNeeded()) return;
        lethal = true;
        try {
            super.damage(world, this.getDamageSources().playerAttack(player), Float.MAX_VALUE);
        } finally {
            lethal = false;
        }
        if (!this.isAlive()) this.dataTracker.set(DOWNED, false);
    }

    // finding its prey, the pack howls: a deep, drawn-out growl, and darkness on the sight of the players near
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        boolean fresh = target instanceof PlayerEntity && target != this.getTarget();
        super.setTarget(target);
        if (fresh && this.getEntityWorld() instanceof ServerWorld world) howl(world);
    }

    private void howl(ServerWorld world) {
        if (howlCooldown > 0) return;
        howlCooldown = HOWL_COOLDOWN;
        this.playSound(SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.Type.ANGRY).growlSound().value(), 3.0f, isAlpha() ? 0.45f : 0.55f);
        for (PlayerEntity player : world.getPlayers()) {
            if (player.isCreative() || player.isSpectator() || player.squaredDistanceTo(this) > HOWL_RANGE * HOWL_RANGE) continue;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 20 * 6, 0), this);
        }
    }

    // a fell spirit is never tamed, ridden, bred or fed
    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!isDowned() || !stack.isIn(SALTING_SILVER)) return ActionResult.PASS;
        if (this.getEntityWorld() instanceof ServerWorld world) {
            stack.decrementUnlessCreative(1, player);
            salt(world, player);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean canBreedWith(AnimalEntity other) {
        return false;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Override
    @Nullable
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return null;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return true;
    }

    @Override
    public boolean cannotDespawn() {
        return this.hasVehicle() || this.isPersistent() || this.hasCustomName() || this.isLeashed();
    }

    // an alpha's pelt and fangs are worth more
    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        if (!isAlpha()) return;
        this.dropStack(world, new ItemStack(EquipmentItemsME.GAURHOTH_PELT, 1 + this.random.nextInt(2)));
        this.dropStack(world, new ItemStack(ResourceItemsME.FANG, 1 + this.random.nextInt(2)));
    }

    // the warg's charge only starts on players of its own disposition; a Gaurhoth charges whatever it hunts
    private static class PackChargeGoal extends ChargeAttackGoal {
        private final GaurhothEntity wolf;

        PackChargeGoal(GaurhothEntity wolf, int maxCooldown) {
            super(wolf, wolf.getDisposition(), maxCooldown);
            this.wolf = wolf;
        }

        @Override
        public boolean canStart() {
            LivingEntity target = wolf.getTarget();
            return target != null && wolf.getChargeTimeout() == 0 && wolf.canCharge()
                    && wolf.getRandom().nextInt(toGoalTicks(40)) == 0
                    && wolf.squaredDistanceTo(target) < 12 * 12 && wolf.canSee(target);
        }
    }
}
