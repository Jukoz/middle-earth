package net.sevenstars.middleearth.entity.beasts;

import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.inventory.StackWithSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.utils.PlayerUtil;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public abstract class AbstractBeastEntity extends AbstractHorseEntity {
    public static final TrackedData<Boolean> CHARGING = DataTracker.registerData(AbstractBeastEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    public static final TrackedData<Boolean> SITTING = DataTracker.registerData(AbstractBeastEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> CHEST = DataTracker.registerData(AbstractBeastEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> RUNNING = DataTracker.registerData(AbstractBeastEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> FIGHTING = DataTracker.registerData(AbstractBeastEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    // The tameness value ranges from 0-100, updating every in-game day. If it reaches 0, the beast will break free from its owner.
    private static final TrackedData<Integer> TAMENESS = DataTracker.registerData(AbstractBeastEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState attackAnimationState = new AnimationState();
    public final AnimationState chargeAnimationState = new AnimationState();
    public final AnimationState sittingAnimationState = new AnimationState();
    public final AnimationState startSittingAnimationState = new AnimationState();
    public final AnimationState stopSittingAnimationState = new AnimationState();

    protected int idleAnimationTimeout = 1000;
    protected int attackTicksLeft = 0;
    protected boolean hasCharged = false;

    protected int chargeTimeout; // ticking cooldown of the charge attack

    public static final int ATTACK_COOLDOWN = 10;
    public static final float RESISTANCE = 0.15f;
    private static final double RIDDEN_PUSH = 0.05;
    protected static final int STARTING_TAMENESS = 75;
    protected Vec3d targetDir = Vec3d.ZERO;

    // region Initializing
    protected AbstractBeastEntity(EntityType<? extends AbstractBeastEntity> entityType, World world) {
        super(entityType, world);
    }

    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(CHARGING, false);
        builder.add(SITTING, false);
        builder.add(CHEST, false);
        builder.add(RUNNING, false);
        builder.add(FIGHTING, false);
        builder.add(TAMENESS, STARTING_TAMENESS);
    }

    @Override
    protected void initGoals() {
    }

    protected abstract void setupAnimationStates();

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        if (!this.firstUpdate && CHARGING.equals(data)) {
            this.chargeTimeout = this.chargeTimeout == 0 ? maxChargeCooldown() : this.chargeTimeout;
        }
        super.onTrackedDataSet(data);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putBoolean("Sitting", this.isSitting());
        view.putBoolean("ChestedBeast", this.hasChest());
        view.putInt("Tameness", this.getTameness());
        if (this.hasChest()) {
            WriteView.ListAppender<StackWithSlot> listAppender = view.getListAppender("Items", StackWithSlot.CODEC);

            for (int i = 0; i < this.items.size(); i++) {
                ItemStack itemStack = this.items.getStack(i);
                if (!itemStack.isEmpty()) {
                    listAppender.add(new StackWithSlot(i, itemStack));
                }
            }
        }
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        this.setSitting(view.getBoolean("Sitting", false));
        this.setHasChest(view.getBoolean("ChestedBeast", false));
        this.setTameness(view.getInt("Tameness", STARTING_TAMENESS));
        this.onChestedStatusChanged();
        if (this.hasChest()) {
            for (StackWithSlot stackWithSlot : view.getTypedListView("Items", StackWithSlot.CODEC)) {
                if (stackWithSlot.isValidSlot(this.items.size())) {
                    this.items.setStack(stackWithSlot.slot(), stackWithSlot.stack());
                }
            }
        }
    }

    // endregion

    // region Conditions
    public abstract DispositionType getDisposition();

    public abstract List<RaceType> getCompatibleRaces();

    public abstract boolean usesTameness();

    public abstract boolean isCommandItem(ItemStack stack);
    public abstract boolean isBondingItem(ItemStack itemStack);
    public abstract boolean isFoodItem(ItemStack itemStack);

    public boolean isMountable() {
        return true;
    }

    protected boolean isTamable(PlayerEntity player) {
        return true;
    }

    public boolean canCarryChest() {
        return false;
    }

    public final boolean cannotFollowOwner() {
        return this.isSitting() || this.hasVehicle() || this.mightBeLeashed() || this.getOwner() != null && this.getOwner().isSpectator();
    }

    public boolean shouldAttackWhenMounted() {
        return false;
    }

    public boolean canCharge() {
        return !this.isSitting() && !this.hasPassengers();
    }

    @Override
    public boolean isPersistent() {
        return super.isPersistent() || isTame() || getTameness() <= 0;
    }

    protected boolean isClientWorld() {
        return this.getEntityWorld().isClient();
    }

    // Only the server knows the race. Answer a refused click with CONSUME, or vanilla still puts the saddle on
    protected boolean refusesRace(PlayerEntity player) {
        return !this.isClientWorld() && !player.isCreative() && !PlayerUtil.isOfRace(player, this.getCompatibleRaces());
    }

    public boolean isOwner(LivingEntity entity) {
        return this.getOwner() != null && this.getOwner() == entity;
    }

    /**
     * Checks an entity for beast-specific targeting criteria (LivingEntity, not a passenger, not its owner, not a creative player)
     * @param entity
     * @return isValidTarget
     */
    public boolean isValidTarget(Entity entity) {
        return entity instanceof LivingEntity livingEntity &&                           // Entity is LivingEntity
                !this.isOwnSide(livingEntity) &&                                        // Is not a passenger, its owner or a friend of its rider
                !(livingEntity instanceof PlayerEntity player && player.isCreative());  // Is not a creative player
    }

    protected boolean isOwnSide(Entity entity) {
        MobEntity rider = this.getMobRider();
        // super: getOwner here names only players, and an NPC may own it
        return this.getPassengerList().contains(entity) || entity == super.getOwner() ||
                rider != null && rider.isTeammate(entity);
    }
    // endregion

    // region Mob Rider
    // Only a saddled beast takes its steering from a mob, so a released one carries what is left of the party
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        LivingEntity controller = super.getControllingPassenger();
        return controller instanceof MobEntity && !this.hasSaddleEquipped() ? null : controller;
    }

    @Nullable
    public MobEntity getMobRider() {
        return this.getControllingPassenger() instanceof MobEntity rider ? rider : null;
    }

    // Back to its own ways once its rider is dead or lets it go. The enemy is the rider's
    public void release(@Nullable LivingEntity enemy) {
    }

    // A mob's pace is also its input, so a speed of 0.2 crawls. Under a mob rider the input is its own, as under a player
    @Override
    public void setMovementSpeed(float speed) {
        super.setMovementSpeed(speed);
        if(this.getMobRider() != null) {
            this.setForwardSpeed(speed > 0 ? this.getMobRiderInput() : 0.0f);
        }
    }

    // Set by eye: an elk covers about 0.35 blocks a tick with it and outruns one on foot
    protected float getMobRiderInput() {
        return 0.7f;
    }

    // As under a player: left to itself the body stays behind while it turns on the spot
    @Override
    protected void turnHead(float bodyRotation) {
        if(this.getMobRider() != null) {
            this.setBodyYaw(this.getYaw());
        }
        else {
            super.turnHead(bodyRotation);
        }
    }

    // Vanilla pushes nothing that carries a rider, and two ridden beasts end up inside each other
    @Override
    public boolean isPushable() {
        return super.isPushable() || this.getMobRider() != null;
    }

    @Override
    public void pushAwayFrom(Entity entity) {
        super.pushAwayFrom(entity);
        if(this.getMobRider() != null && entity instanceof AbstractBeastEntity beast && beast.hasPassengers()) {
            Vec3d away = this.getEntityPos().subtract(beast.getEntityPos()).getHorizontal().normalize();
            this.addVelocity(away.multiply(RIDDEN_PUSH));
        }
    }

    // A mob rider sits high, and its beast walks under ceilings that would smother it
    @Override
    public boolean isInvulnerableTo(ServerWorld world, DamageSource source) {
        return source.isOf(DamageTypes.IN_WALL) && this.getMobRider() != null || super.isInvulnerableTo(world, source);
    }
    // endregion

    // region DataTracker

    public int getTameness() {
        return this.dataTracker.get(TAMENESS);
    }
    public void setTameness(int tameness) {
        this.dataTracker.set(TAMENESS, tameness);
    }

    public boolean hasChest() {
        return this.dataTracker.get(CHEST);
    }

    public void setHasChest(boolean hasChest) {
        this.dataTracker.set(CHEST, hasChest);
    }

    public boolean isRunning() {
        return this.dataTracker.get(RUNNING);
    }

    public void setRunning(boolean running) {
        this.dataTracker.set(RUNNING, running);
    }

    public boolean isCharging() {
        return this.dataTracker.get(CHARGING);
    }

    public void setCharging(boolean charging) {
        this.dataTracker.set(CHARGING, charging);
    }

    public void startCharge() {
        this.setCharging(true);
        this.chargeTimeout = this.maxChargeCooldown();
    }

    public boolean isSitting() {
        return this.dataTracker.get(SITTING);
    }

    public void setSitting(boolean sitting) {
        this.dataTracker.set(SITTING, sitting);
    }

    public boolean isFighting() {
        return dataTracker.get(FIGHTING);
    }

    public void setFighting(boolean isFighting) {
        dataTracker.set(FIGHTING, isFighting);
    }

    // endregion

    // region Non-tracked Getters and Setters
    public boolean hasCharged() {
        return hasCharged;
    }

    public void setHasCharged(boolean hasCharged) {
        this.hasCharged = hasCharged;
    }

    public int getChargeTimeout() {
        return this.chargeTimeout;
    }

    public void setChargeTimeout(int chargeTimeout) {
        this.chargeTimeout = chargeTimeout;
    }

    @Override
    public int getJumpCooldown() {
        return this.chargeTimeout;
    }

    public double getMountedHeightOffset() {
        float f = Math.min(0.25F, this.limbAnimator.getSpeed());
        float g = this.limbAnimator.getSpeed(); // TODO : was this.limbAnimator.getPos();
        return (double)this.getHeight() - 0.19 + (double)(0.12F * MathHelper.cos(g * 1.5F) * 2.0F * f);
    }

    public PlayerEntity getOwner() {
        if(super.getOwner() instanceof PlayerEntity playerEntity)
            return playerEntity;
        return null;
    }

    public int maxChargeCooldown() {
        return 400;
    }
    public int chargeDuration() {
        return 20;
    }

    protected float getAttackDamage() {
        return (float)this.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
    }

    // endregion

    // region Equipment

    protected void dropInventory(ServerWorld world) {
        super.dropInventory(world);
        if (this.hasChest()) {
            this.dropItem(world, Blocks.CHEST);
            this.setHasChest(false);
        }
    }

    @Override
    public StackReference getStackReference(int mappedIndex) {
        return mappedIndex == 499 ? new StackReference() {
            @Override
            public ItemStack get() {
                return AbstractBeastEntity.this.hasChest() ? new ItemStack(Items.CHEST) : ItemStack.EMPTY;
            }

            @Override
            public boolean set(ItemStack stack) {
                if (stack.isEmpty()) {
                    if (AbstractBeastEntity.this.hasChest()) {
                        AbstractBeastEntity.this.setHasChest(false);
                        AbstractBeastEntity.this.onChestedStatusChanged();
                    }

                    return true;
                } else if (stack.isOf(Items.CHEST)) {
                    if (!AbstractBeastEntity.this.hasChest()) {
                        AbstractBeastEntity.this.setHasChest(true);
                        AbstractBeastEntity.this.onChestedStatusChanged();
                    }

                    return true;
                } else {
                    return false;
                }
            }
        } : super.getStackReference(mappedIndex);
    }

    public int getInventoryColumns() {
        return this.hasChest() ? 5 : 0;
    }

    private void addChest(PlayerEntity player, ItemStack chest) {
        this.setHasChest(true);
        this.playAddChestSound();
        chest.decrementUnlessCreative(1, player);
        this.onChestedStatusChanged();
    }

    protected void playAddChestSound() {
        this.playSound(SoundEvents.ENTITY_DONKEY_CHEST, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
    }

    // endregion

    // region Move Set and Behavior

    public void breakFree() {
        this.setTame(false);
        this.setOwner(null);
        this.setSitting(false);
    }

    @Override
    protected void jump(float strength, Vec3d movementInput) {
        if(this.isSitting()) {
            this.setSitting(false);
        }
        else if(this.chargeTimeout <= 0) {
            this.setCharging(true);
            this.chargeTimeout = maxChargeCooldown();
        }
    }

    @Override
    public boolean isAngry() {
        return false;
    }

    @Override
    public void startJumping(int height) {
        if(!this.isSitting()) {
            this.playSound(SoundEvents.ENTITY_CAMEL_DASH, 1.0f, 1.0f);
            this.setCharging(true);
        }
        else {
            this.setSitting(false);
        }
    }

    public void tryBonding(PlayerEntity player) {
        if(random.nextDouble() <= 0.1d || player.isInCreativeMode()) {
            this.tameBeast(player);
            this.getEntityWorld().sendEntityStatus(this, EntityStatuses.ADD_POSITIVE_PLAYER_REACTION_PARTICLES);

            this.chargeTimeout = 0;
        }
        else {
            this.getEntityWorld().sendEntityStatus(this, EntityStatuses.ADD_NEGATIVE_PLAYER_REACTION_PARTICLES);
        }
    }

    public void tameBeast(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity) {
            this.setOwner(player);
            this.setTame(true);
            Criteria.TAME_ANIMAL.trigger((ServerPlayerEntity)player, this);
        }
    }

    public void tameBeast(LivingEntity livingEntity) {
        this.setOwner(livingEntity);
        this.setTame(true);
    }

    // Heals or breeds. PASS if there was nothing to feed
    protected ActionResult tryFeed(PlayerEntity player, Hand hand, ItemStack itemStack) {
        if(!this.isBreedingItem(itemStack)) {
            return ActionResult.PASS;
        }

        boolean hurt = this.getHealth() < this.getMaxHealth();
        if(this.isClientWorld()) {
            // Only the server knows the race, so it does the feeding and swings the arm
            return hurt || !this.isBaby() ? ActionResult.SUCCESS_SERVER : ActionResult.PASS;
        }

        if(hurt) {
            FoodComponent foodComponent = itemStack.get(DataComponentTypes.FOOD);
            float f = foodComponent != null ? (float)foodComponent.nutrition() : 1.0f;
            itemStack.decrementUnlessCreative(1, player);
            this.heal(2.0f * f);
            return ActionResult.SUCCESS_SERVER;
        }
        if(this.getBreedingAge() == 0 && this.canEat()) {
            this.eat(player, hand, itemStack);
            this.lovePlayer(player);
            return ActionResult.SUCCESS_SERVER;
        }
        return ActionResult.PASS;
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack itemStack = player.getStackInHand(hand);

        if(isBondingItem(player.getStackInHand(hand)) && !this.isTame() && this.isTamable(player)) {
            if(!this.getEntityWorld().isClient()) {
                this.tryBonding(player);
                this.eat(player, hand, itemStack);
            }
            return ActionResult.SUCCESS_SERVER;
        }

        if(this.isTame()) {
            // Only the server knows the race and owner, so it also swings the arm
            if(this.isClientWorld() && (isFoodItem(itemStack) || isCommandItem(itemStack))) {
                return ActionResult.SUCCESS_SERVER;
            }

            if(isFoodItem(itemStack) && getOwner() == player) {
                int tamenessIncrease;

                FoodComponent component = itemStack.get(DataComponentTypes.FOOD);
                if(component != null) {
                    tamenessIncrease = component.nutrition();
                }
                else {
                    tamenessIncrease = 4;
                }

                this.setTameness(this.getTameness() + tamenessIncrease);
                if(this.getTameness() > 100) {
                    this.setTameness(100);
                }

                this.eat(player, hand, itemStack);
                playSound(SoundEvents.ENTITY_HORSE_EAT);
                return ActionResult.SUCCESS_SERVER;
            }

            if(isCommandItem(itemStack) && player == getOwner()) {
                this.setSitting(!isSitting());
                return ActionResult.SUCCESS_SERVER;
            }

            if (!this.hasChest() && itemStack.isOf(Items.CHEST) && canCarryChest()) {
                this.addChest(player, itemStack);
                return ActionResult.SUCCESS;
            }

            // Vanilla reports success for any item, which would keep unrelated ones from being used
            boolean canWear = this.canEquip(itemStack, EquipmentSlot.BODY) && !this.isWearingBodyArmor();
            boolean mountsOrOpensInventory = player.getMainHandStack().isEmpty() || player.shouldCancelInteraction();
            if((canWear || mountsOrOpensInventory) && !(isCommandItem(itemStack) || isBreedingItem(itemStack) || itemStack.isOf(Items.CHEST)) && this.isMountable()) {
                ActionResult result = super.interactMob(player, hand);
                return result == ActionResult.SUCCESS ? ActionResult.SUCCESS_SERVER : result;
            }
        }

        if(this.canEquip(itemStack, EquipmentSlot.SADDLE) && !this.hasStackEquipped(EquipmentSlot.SADDLE)) {
            if(!this.isClientWorld()) {
                itemStack.useOnEntity(player, this, hand);
            }
            return ActionResult.SUCCESS_SERVER;
        }

        return ActionResult.FAIL;
    }

    @Override
    public ActionResult interactHorse(PlayerEntity player, ItemStack stack) {
        return ActionResult.PASS;
    }

    // The server may still refuse the player's race, so the client must not take the armor from the hand
    @Override
    public void equipHorseArmor(PlayerEntity player, ItemStack stack) {
        if(!this.isClientWorld()) {
            super.equipHorseArmor(player, stack);
        }
    }

    @Override
    protected void putPlayerOnBack(PlayerEntity player) {
        ItemStack item = player.getStackInHand(Hand.MAIN_HAND);
        if(this.canAddPassenger(player) && item.isEmpty()) {
            super.putPlayerOnBack(player);
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if(!source.equals(getDamageSources().drown()) && !source.equals(getDamageSources().lava())
                && !source.equals(getDamageSources().cramming()) && !source.equals(getDamageSources().magic())) {
            amount *= (1 - RESISTANCE);
        }
        return super.damage(world, source, amount);
    }

    public void chargeAttack() {
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new BeastEntityNavigation(this, world);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity controllingPlayer) {
        return this.isSitting() ? 0 : super.getSaddledSpeed(controllingPlayer);
    }

    // endregion

    // region Tick Management
    @Override
    public void tick() {
        super.tick();

        if(this.getTarget() != null) {
            this.getLookControl().lookAt(this.getTarget());
        }

        if(this.isCharging()) {
            chargeAttack();
            if(!chargeAnimationState.isRunning()) {
                this.chargeAnimationState.start(this.age);
            }
        }
        if(this.chargeTimeout <= (maxChargeCooldown() - chargeDuration()) || !isCharging()) {
            this.setCharging(false);
            this.targetDir = Vec3d.ZERO;
        }
        if(!this.isCharging()) {
            this.chargeAnimationState.stop();
        }
        if(chargeTimeout > 0) {
            --this.chargeTimeout;
        }

        if(this.hasControllingPassenger() && !this.shouldAttackWhenMounted()) {
            this.setAttacker(null);
            this.setAttacking(false);
            this.setTarget(null);
        }

        if (this.getEntityWorld().isClient()) {
            setupAnimationStates();
        }

        if (!this.isClientWorld() && this.usesTameness() && isTame() && this.getOwner() != null) {
            if(this.getEntityWorld().getTimeOfDay() % 24000 == 6500) { // Tameness always decreases shortly after noon
                List<? extends PlayerEntity> players = this.getEntityWorld().getPlayers();
                if(players.contains(this.getOwner())) { // Check if owner is online
                    // Get amount of other beasts using the Tameness mechanic in a 25 block radius. The tameness decreases exponentially faster for each of them.
                    int affectingBeasts = this.getEntityWorld().getEntitiesByClass(AbstractBeastEntity.class, this.getBoundingBox().expand(25), (entity) -> entity.usesTameness() && entity.getOwner() == this.getOwner()).size();

                    // The number of entities includes itself, therefore the smallest value to decrease is at 10
                    this.setTameness(this.getTameness() - (int)(5 * Math.pow(2, affectingBeasts)));

                    if(this.getTameness() <= 0) { // Tameness is 0, break free
                        this.breakFree();
                    }
                }
            }
        }
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        if (this.attackTicksLeft > 0) {
            --this.attackTicksLeft;
        }
    }

    // endregion

    protected void setChildAttribute(PassiveEntity other, AbstractHorseEntity child, RegistryEntry<EntityAttribute> attribute, double min, double max) {
        double d = this.calculateAttributeBaseValue(this.getAttributeBaseValue(attribute), other.getAttributeBaseValue(attribute), min, max, this.random);
        child.getAttributeInstance(attribute).setBaseValue(d);
    }

    static double calculateAttributeBaseValue(double parentBase, double otherParentBase, double min, double max, Random random) {
        double g;
        if (max <= min) {
            throw new IllegalArgumentException("Incorrect range for an attribute");
        }
        parentBase = MathHelper.clamp(parentBase, min, max);
        otherParentBase = MathHelper.clamp(otherParentBase, min, max);
        double d = 0.15 * (max - min);
        double f = (parentBase + otherParentBase) / 2.0;
        double e = Math.abs(parentBase - otherParentBase) + d * 2.0;
        double h = f + e * (g = (random.nextDouble() + random.nextDouble() + random.nextDouble()) / 3.0 - 0.5);
        if (h > max) {
            double i = h - max;
            return max - i;
        }
        if (h < min) {
            double i = min - h;
            return min + i;
        }
        return h;
    }

    @Override
    public void handleStatus(byte status) {
        if (status == EntityStatuses.PLAY_ATTACK_SOUND) {
            this.attackTicksLeft = ATTACK_COOLDOWN;
            this.attackAnimationState.start(this.age);
        }
        if (status == EntityStatuses.ADD_POSITIVE_PLAYER_REACTION_PARTICLES) {
            this.spawnPlayerReactionParticles(true);
        } else if (status == EntityStatuses.ADD_NEGATIVE_PLAYER_REACTION_PARTICLES) {
            this.spawnPlayerReactionParticles(false);
        } else {
            super.handleStatus(status);
        }
    }

    @Override
    protected void updateLimbs(float posDelta) {
        float f = this.getPose() == EntityPose.STANDING ? Math.min(posDelta * 6.0f, 1.0f) : 0.0f;
        this.limbAnimator.updateLimbs(f, 0.2f, 1.0f);
    }
}
