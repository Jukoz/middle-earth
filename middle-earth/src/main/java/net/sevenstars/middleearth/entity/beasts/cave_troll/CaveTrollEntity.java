package net.sevenstars.middleearth.entity.beasts.cave_troll;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Dynamic;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.profiler.Profiler;
import net.minecraft.util.profiler.Profilers;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.gui.cavetroll.CaveTrollScreenHandler;
import net.minecraft.item.BannerItem;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.ai.brain.MemoryModulesME;
import net.sevenstars.middleearth.entity.beasts.trolls.AbstractTrollEntity;
import net.sevenstars.middleearth.entity.npcs.NpcEntity;
import net.sevenstars.middleearth.entity.spider.Pouncer;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.sound.SoundsME;
import net.sevenstars.middleearth.utils.SpawnUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// TODO Add sounds
public class CaveTrollEntity extends AbstractTrollEntity {
    public LootTable scavengeLootTable;
    public LootWorldContext lootWorldContext;
    private float enragedTime; // Used in server-side only
    private boolean riderJumpHeld; // Used in server-side only
    private static final byte SKIP_TO_DOWNSWING_STATUS = 100;
    private static final Identifier RIDER_REACH_ID = MiddleEarth.id("cave_troll_rider_reach");
    private static final double RIDER_REACH_BONUS = 3.0;
    private static final int SEATS = 3;
    private static final int RIDDEN_ABILITY_COOLDOWN = 120;

    // Ground covered per footfall, in blocks.
    public static final float WALK_STRIDE = 1.95f;
    public static final float RUN_STRIDE = 2.6f;

    private static final float WALK_LOOP_SECONDS = 1.75f;
    private static final float RUN_LOOP_SECONDS = 1.25f;
    public static final float WALK_ANIMATION_SPEED = WALK_LOOP_SECONDS * 1000f / (6f * 50f * 2f * WALK_STRIDE);
    public static final float RUN_ANIMATION_SPEED = RUN_LOOP_SECONDS * 1000f / (6f * 50f * 2f * RUN_STRIDE);
    public static final TrackedData<Boolean> SCAVENGING = DataTracker.registerData(CaveTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    public static final TrackedData<Boolean> ROARING = DataTracker.registerData(CaveTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    public static final TrackedData<Boolean> SLEEPING = DataTracker.registerData(CaveTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    public static final TrackedData<Boolean> ENRAGED = DataTracker.registerData(CaveTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(CaveTrollEntity.class, TrackedDataHandlerRegistry.INTEGER);
    public final AnimationState chaseAnimationState = new AnimationState();
    public final AnimationState scavengingAnimationState = new AnimationState();
    public final AnimationState startSleepingAnimationState = new AnimationState();
    public final AnimationState sleepingAnimationState = new AnimationState();
    public final AnimationState stopSleepingAnimationState = new AnimationState();
    public final AnimationState roaringAnimationState = new AnimationState();

    public CaveTrollEntity(EntityType<? extends CaveTrollEntity> entityType, World world) {
        super(entityType, world);
        if(scavengeLootTable == null && !world.isClient()) {
            if(world instanceof ServerWorld serverWorld) {

                LootTable lootTable = serverWorld.getServer().getReloadableRegistries().getLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(MiddleEarth.MOD_ID, "gameplay/cave_troll_scavenging")));

                if(lootTable != null) {
                    scavengeLootTable = lootTable;

                    lootWorldContext = new LootWorldContext.Builder(serverWorld)
                            .add(LootContextParameters.THIS_ENTITY, this)
                            .add(LootContextParameters.ORIGIN, this.getEntityPos())
                            .build(LootContextTypes.CHEST);
                }

            }
        }
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return AnimalEntity.createAnimalAttributes()
                .add(EntityAttributes.MOVEMENT_SPEED, 0.1f)
                .add(EntityAttributes.MAX_HEALTH, 160.0)
                .add(EntityAttributes.ARMOR, 10.0)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(EntityAttributes.FOLLOW_RANGE, 28.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 10.0)
                .add(EntityAttributes.STEP_HEIGHT, 1.25)
                .add(EntityAttributes.FOLLOW_RANGE, 15.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(SCAVENGING, false);
        builder.add(ROARING, false);
        builder.add(SLEEPING, false);
        builder.add(ENRAGED, false);
        builder.add(VARIANT, 0);
    }

    @Override
    public void writeData(WriteView view) {
        super.writeData(view);
        view.putInt("Variant", this.getTypeVariant());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        this.dataTracker.set(VARIANT, view.getInt("Variant", 0));

        // Older saves hold given gear without the guaranteed drop. A troll saved with riders is an NPC mount, its saddle was never given
        if(this.isTame() && view.getListReadView(PASSENGERS_KEY).isEmpty()) {
            for(EquipmentSlot slot : List.of(EquipmentSlot.MAINHAND, EquipmentSlot.SADDLE)) {
                if(!this.getEquippedStack(slot).isEmpty()) {
                    this.setDropGuaranteed(slot);
                }
            }
        }
    }


    @Nullable
    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        CaveTrollVariant variant = Util.getRandom(CaveTrollVariant.values(), this.random);
        setVariant(variant);
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    public CaveTrollVariant getVariant() {
        return CaveTrollVariant.byId(this.getTypeVariant() & 255);
    }

    private int getTypeVariant() {
        return this.dataTracker.get(VARIANT);
    }

    private void setVariant(CaveTrollVariant variant) {
        this.dataTracker.set(VARIANT, variant.getId() & 255);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        Profiler profiler = Profilers.get();
        profiler.push("caveTrollBrain");
        this.getBrain().tick(world, this);
        profiler.swap("caveTrollActivityUpdate");
        CaveTrollBrain.updateActivities(this);
        profiler.pop();

        if(!this.isClientWorld() && this.isAffectedByDaylight()) {
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100));
        }

        super.mobTick(world);
    }

    private boolean isAffectedByDaylight() {
        if (this.getEntityWorld().getEnvironmentAttributes().getAttributeValue(EnvironmentAttributes.MONSTERS_BURN_GAMEPLAY, this.getEntityPos())) {
            float f = this.getBrightnessAtEyes();
            BlockPos blockPos = BlockPos.ofFloored(this.getX(), this.getEyeY(), this.getZ());
            boolean bl = this.isTouchingWaterOrRain() || this.inPowderSnow || this.wasInPowderSnow;
            return f > 0.5F && this.random.nextFloat() * 30.0F < (f - 0.4F) * 2.0F && !bl && this.getEntityWorld().isSkyVisible(blockPos);
        }
        return false;
    }

    @Override
    public void tryBonding(PlayerEntity player) {
        double rand = this.random.nextDouble();

        if(rand < 0.15 || (rand < 0.3 && this.getTameness() <= 0) || player.isInCreativeMode()) { // Tame success, chance is twice as high if the troll is feral
            this.tameBeast(player);
            this.getEntityWorld().sendEntityStatus(this, EntityStatuses.ADD_POSITIVE_PLAYER_REACTION_PARTICLES);

            this.chargeTimeout = 0;
        }
        else if(rand > 0.7) { // Tame failure (wake up, become enraged)
            this.enragedTime = this.age;
            this.setEnraged(true);
            this.getBrain().remember(MemoryModuleType.ATTACK_TARGET, player);
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 1200));
            this.getEntityWorld().sendEntityStatus(this, EntityStatuses.ADD_NEGATIVE_PLAYER_REACTION_PARTICLES);
        }
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        boolean isClient = this.isClientWorld();
        if(this.refusesRace(player)) {
            return ActionResult.CONSUME;
        }

        ItemStack itemStack = player.getStackInHand(hand);
        if(this.isTame()) {
            boolean owner = isClient || this.isOwner(player);
            if(owner && isTrollWeapon(itemStack) && this.getMainHandStack().isEmpty()) { // Give the troll a weapon
                if(!isClient) {
                    this.giveGear(EquipmentSlot.MAINHAND, itemStack.copyAndEmpty());
                }
                return ActionResult.SUCCESS_SERVER;
            }
            if(owner && player.isSneaking() && itemStack.isEmpty() && !this.getMainHandStack().isEmpty()) { // Take weapon away from troll
                if(!isClient) {
                    player.giveOrDropStack(this.getMainHandStack().copyAndEmpty());
                }
                return ActionResult.SUCCESS_SERVER;
            }
            if(itemStack.isEmpty() && canAddPassenger(player)) { // Ride
                if(!isClient) {
                    putPlayerOnBack(player);
                }
                return ActionResult.SUCCESS_SERVER;
            }
        }

        return itemStack.isEmpty() ? ActionResult.PASS : super.interactMob(player, hand);
    }

    @Override
    public boolean canAddChest() {
        return !this.hasChest() && getPassengerList().size() < SEATS;
    }

    // Gear from a player always drops on death
    public void giveGear(EquipmentSlot slot, ItemStack stack) {
        this.equipStack(slot, stack);
        if(!stack.isEmpty()) {
            this.setDropGuaranteed(slot);
        }
    }

    // No horse armor
    @Override
    public boolean canUseSlot(EquipmentSlot slot) {
        return slot != EquipmentSlot.BODY && super.canUseSlot(slot);
    }

    // Animals never despawn, wild trolls do like other monsters
    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return true;
    }

    // A wild troll's hand only holds what it dug up
    @Override
    public boolean cannotDespawn() {
        return super.cannotDespawn() || this.hasPassengers() || this.hasChest() || !this.getBannerStack().isEmpty();
    }

    // The banner lives in the body slot
    public static boolean isBanner(ItemStack stack) {
        return stack.getItem() instanceof BannerItem || stack.isOf(WeaponItemsME.HELD_BANNER);
    }

    public ItemStack getBannerStack() {
        return this.getEquippedStack(EquipmentSlot.BODY);
    }

    // Mob equipment only drops by chance, the banner always does
    @Override
    protected void dropInventory(ServerWorld world) {
        super.dropInventory(world);
        ItemStack banner = this.getBannerStack();
        if(!banner.isEmpty()) {
            this.dropStack(world, banner.copy());
            this.equipStack(EquipmentSlot.BODY, ItemStack.EMPTY);
        }
    }

    public SimpleInventory getChestInventory() {
        return this.items;
    }

    @Override
    public void openInventory(PlayerEntity player) {
        if(!this.getEntityWorld().isClient() && (!this.hasPassengers() || this.hasPassenger(player)) && this.isTame()) {
            player.openHandledScreen(new ExtendedScreenHandlerFactory<Integer>() {
                @Override
                public Integer getScreenOpeningData(ServerPlayerEntity player) {
                    return CaveTrollEntity.this.getId();
                }

                @Override
                public Text getDisplayName() {
                    return CaveTrollEntity.this.getDisplayName();
                }

                @Override
                public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
                    return new CaveTrollScreenHandler(syncId, playerInventory, CaveTrollEntity.this, getChestInventory());
                }
            });
        }
    }

    @Override
    public boolean usesTameness() {
        return true;
    }

    public boolean isTrollWeapon(ItemStack itemStack) {
        return itemStack.isIn(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "troll_weapons")));
    }

    @Override
    protected boolean isTamable(PlayerEntity player) {
        return this.isSleeping() || player.isCreative();
    }

    @Override
    public boolean isMountable() { // This method only determines whether the entity is mountable via the usual horse method
        return false;
    }

    @Override
    public void tameBeast(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity) {
            this.tameBeast((LivingEntity) player);
            Criteria.TAME_ANIMAL.trigger((ServerPlayerEntity)player, this);
        }
    }

    @Override
    public void tameBeast(LivingEntity livingEntity) {
        if(!this.getEntityWorld().isClient()) {
            this.setTame(true);
            this.setTameness(75);
            this.stopSleeping();
            this.getBrain().remember(MemoryModulesME.TAME, true);
            this.getBrain().forget(MemoryModulesME.DIG_FOR_FOOD_COOLDOWN);
            this.getBrain().forget(MemoryModulesME.FOOD_EATEN_COUNT);
            this.getBrain().forget(MemoryModuleType.NEAREST_ATTACKABLE);
            this.getBrain().forget(MemoryModuleType.ATTACK_TARGET);
            this.getBrain().forget(MemoryModuleType.HURT_BY_ENTITY);
            this.setOwner(livingEntity);
        }

    }

    @Override
    public void tickMovement() {
        this.tickHandSwing();
        if(!this.getEntityWorld().isClient()) {
            if(this.getTargetInBrain() != null && !this.isSprinting()) {
                this.setSprinting(true);
            }
            else if(this.getTargetInBrain() == null && this.isSprinting()) {
                this.setSprinting(false);
            }

            // Space during a charge cuts it short with the smash
            boolean jumpHeld = this.getControllingPassenger() instanceof ServerPlayerEntity rider && rider.getPlayerInput().jump();
            if(jumpHeld && !this.riderJumpHeld && this.isCharging() && this.skipToDownswing()) {
                this.setCharging(false);
                this.getEntityWorld().sendEntityStatus(this, SKIP_TO_DOWNSWING_STATUS);
            }
            this.riderJumpHeld = jumpHeld;

            if(this.isEnraged() && this.age - this.enragedTime > 1200) {
                this.setEnraged(false);
            }

        }

        super.tickMovement();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if(this.isSitting()) {
            return false;
        }
        // A chest takes the last seat
        int saddleSeats = this.hasChest() ? SEATS - 1 : SEATS;
        return getPassengerList().size() < (this.hasSaddleEquipped() ? saddleSeats : 1);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        // The cooldown is shorter with a rider, so a charge from before would last too long
        if(this.getFirstPassenger() == passenger) {
            this.setCharging(false);
        }
        if(passenger instanceof PlayerEntity player) {
            EntityAttributeInstance reach = player.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
            if(reach != null && !reach.hasModifier(RIDER_REACH_ID)) {
                reach.addTemporaryModifier(new EntityAttributeModifier(RIDER_REACH_ID, RIDER_REACH_BONUS, EntityAttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if(passenger instanceof PlayerEntity player) {
            EntityAttributeInstance reach = player.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
            if(reach != null) {
                reach.removeModifier(RIDER_REACH_ID);
            }
        }
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity controllingPlayer) {
        if(!this.isSitting()) {
            return controllingPlayer.isSprinting() ? ((float)this.getAttributeValue(EntityAttributes.MOVEMENT_SPEED) * 1.8f) : ((float)this.getAttributeValue(EntityAttributes.MOVEMENT_SPEED) * 0.9f);
        }

        return super.getSaddledSpeed(controllingPlayer);
    }

    @Override
    protected float getNpcSaddledSpeed(NpcEntity controllingNpc) {
        if(!this.isSitting()) {
            return controllingNpc.isSprinting() ? ((float)this.getAttributeValue(EntityAttributes.MOVEMENT_SPEED) * 1.25f) : ((float)this.getAttributeValue(EntityAttributes.MOVEMENT_SPEED) * 0.2f);
        }

        return super.getNpcSaddledSpeed(controllingNpc);
    }

    @Override
    protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor)  {
        List<Entity> passengerList = this.getPassengerList();
        boolean saddled = this.hasSaddleEquipped();
        boolean sprinting = this.isCharging();

        if(this.getControllingPassenger() != null) {
            sprinting = this.getControllingPassenger().isSprinting() || this.isCharging();
        }

        float animationSpeed = Math.min(this.limbAnimator.getSpeed(), 1.0f);
        float animationProgress = this.limbAnimator.getAnimationProgress() * (MathHelper.PI / 180) * 18;
        // frequency is calculated by dividing the speed of the animation by the duration of the animation.
        float frequency = sprinting ? (RUN_ANIMATION_SPEED / RUN_LOOP_SECONDS) : (WALK_ANIMATION_SPEED / WALK_LOOP_SECONDS);

        if(passenger.equals(this.getControllingPassenger()) || !saddled) { // Passenger 1 - Controlling ============================================================================
            double y = sprinting ?
                    -MathHelper.cos(2 * frequency * animationProgress) * 0.06 * animationSpeed + 0.1 : // height when sprinting
                    MathHelper.sin(2 * frequency * animationProgress) * 0.02; // height when walking

            double side = sprinting ?
                    MathHelper.sin(frequency * animationProgress - (4f/15f)*MathHelper.PI) * 0.225 : // side-to-side movement when sprinting
                    MathHelper.sin(frequency * animationProgress) * 0.04; // side-to-side movement when walking

            double front = sprinting ?
                    0.35 : // front-back movement when sprinting
                    0; // front-back movement when walking

            if(!saddled) {
                y -= 0.32;
                front += 0.5;
            }

            if(this.getEntityWorld().isClient() && this.smashingAnimationState.isRunning()) {
                float time = (this.smashingAnimationState.getTimeInMilliseconds(this.age) / 2000.0F) * 2 * MathHelper.PI; // Goes from 0 to 2Pi over the duration of the animation
                if(this.smashingAnimationState.getTimeInMilliseconds(this.age) < 1000) {
                    front -= MathHelper.sin(time) * 0.3;
                }
                else {
                    front -= MathHelper.sin(time) * 2f;
                    y += MathHelper.sin(time) * 0.3f;
                }

            }

            double x = MathHelper.cos((float)Math.toRadians(this.getBodyYaw())) * side - MathHelper.sin((float)Math.toRadians(this.getBodyYaw())) * front;
            double z = MathHelper.sin((float)Math.toRadians(this.getBodyYaw())) * side + MathHelper.cos((float)Math.toRadians(this.getBodyYaw())) * front;

            return super.getPassengerAttachmentPos(passenger, dimensions, scaleFactor).add(x, y, z);
        }
        else { // Passenger 2 or 3 - Side ==============================================================================
            double y = sprinting ?
                    -MathHelper.cos(frequency * animationProgress) * 0.06 * animationSpeed : // height when sprinting
                    MathHelper.sin(frequency * animationProgress) * 0.02; // height when walking

            double side = sprinting ?
                    MathHelper.sin(frequency * animationProgress - (4f/15f)*MathHelper.PI) * 0.15 : // side-to-side movement when sprinting
                    MathHelper.sin(frequency * animationProgress) * 0.04; // side-to-side movement when walking

            double front = sprinting ?
                    0.35 : // front-back movement when sprinting
                    0; // front-back movement when walking

            if(passengerList.indexOf(passenger) == SEATS - 1) {   // The left passenger (2) moves inverted to the right one (1)
                y = -y;
            }

            y = sprinting ? y + 0.15 : y; // Add offset if sprinting

            if(this.getEntityWorld().isClient() && this.smashingAnimationState.isRunning()) {
                float time = (this.smashingAnimationState.getTimeInMilliseconds(this.age) / 2000.0F) * 2 * MathHelper.PI; // Goes from 0 to 2Pi over the duration of the animation
                if(this.smashingAnimationState.getTimeInMilliseconds(this.age) < 1000) {
                    front -= MathHelper.sin(time) * 0.3;
                }
                else {
                    front -= MathHelper.sin(time) * 1.8f;
                    y += MathHelper.sin(time) * 0.3f;
                }

            }

            double x = MathHelper.cos((float)Math.toRadians(this.getBodyYaw())) * side - MathHelper.sin((float)Math.toRadians(this.getBodyYaw())) * front;
            double z = MathHelper.sin((float)Math.toRadians(this.getBodyYaw())) * side + MathHelper.cos((float)Math.toRadians(this.getBodyYaw())) * front;

            return super.getPassengerAttachmentPos(passenger, dimensions, scaleFactor).add(x, y, z);
        }
    }

    @Override
    public boolean canSprintAsVehicle() {
        return true;
    }

    @Override
    protected void setupAnimationStates() {
        super.setupAnimationStates();

        if(this.isScavenging()) { // Looking for food
            this.scavengingAnimationState.startIfNotRunning(this.age);
        }
        else {
            this.scavengingAnimationState.stop();
        }

        if(this.isSitting()) { // Sitting
            this.startSittingAnimationState.startIfNotRunning(this.age);
        }
        else if(this.startSittingAnimationState.isRunning()) {
            this.startSittingAnimationState.stop();
            this.stopSittingAnimationState.startIfNotRunning(this.age);
        }
        if(this.stopSittingAnimationState.getTimeInMilliseconds(this.age) > 3000) {
            this.stopSittingAnimationState.stop();
        }

        if(this.isSleeping()) { // Sleeping
            if(!this.startSleepingAnimationState.isRunning() && !this.sleepingAnimationState.isRunning()) {
                this.startSleepingAnimationState.startIfNotRunning(this.age);
            }
            if (this.startSleepingAnimationState.getTimeInMilliseconds(this.age) > 5000) {
                this.sleepingAnimationState.startIfNotRunning(this.age);
                this.startSleepingAnimationState.stop();
            }
        }
        else if(this.startSleepingAnimationState.isRunning() || this.sleepingAnimationState.isRunning()) {
            this.startSleepingAnimationState.stop();
            this.sleepingAnimationState.stop();
            this.stopSleepingAnimationState.startIfNotRunning(this.age);
        }
        if(this.stopSleepingAnimationState.getTimeInMilliseconds(this.age) > 5000) {
            this.stopSleepingAnimationState.stop();
        }

        if(this.isRoaring()) {
            this.roaringAnimationState.startIfNotRunning(this.age);
        }
        else {
            this.roaringAnimationState.stop();
        }
    }

    @Override
    public int maxChargeCooldown() {
        return this.hasControllingPassenger() ? RIDDEN_ABILITY_COOLDOWN : super.maxChargeCooldown();
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        // The rider's own client only starts the cooldown on the ground
        if(!this.firstUpdate && this.getEntityWorld().isClient() && SMASHING.equals(data) && this.isSmashing()
                && this.hasControllingPassenger() && this.chargeTimeout == 0) {
            this.chargeTimeout = maxChargeCooldown();
        }
        super.onTrackedDataSet(data);
    }

    @Nullable
    @Override
    public LivingEntity getTarget() {
        return getTargetInBrain();
    }

    @Override
    protected void jump(float strength, Vec3d movementInput) {
        if(this.hasControllingPassenger() && this.getControllingPassenger().isSprinting()) {
            super.jump(strength, movementInput);
        }
        else if(this.hasControllingPassenger() && !this.getControllingPassenger().isSprinting()) {
            setChargeTimeout(maxChargeCooldown());
        }
    }

    @Override
    public void startJumping(int height) {
        if(this.isSitting()) {
            this.setSitting(false);
        }
        else if(this.hasControllingPassenger() && this.tryStartRiderJump(this.maxChargeCooldown())) {
            if(this.getControllingPassenger().isSprinting()) {
                this.setCharging(true);
            }
            else {
                this.playJumpSound();
            }
            this.startSmash(Math.min(height, 100));
        }
    }

    @Override
    public void handleStatus(byte status) {
        if(status == SKIP_TO_DOWNSWING_STATUS) {
            this.smashingAnimationState.start(this.age - DOWNSWING_TICK);
        }
        else {
            super.handleStatus(status);
        }
    }

    public void startSleeping() {
        if (this.hasVehicle()) {
            this.stopRiding();
        }

        this.setSleeping(true);
        this.setVelocity(Vec3d.ZERO);
        this.velocityDirty = true;

        this.brain.forget(MemoryModuleType.WALK_TARGET);
        this.brain.forget(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
    }

    public void stopSleeping() {
        this.setSleeping(false);
    }

    public boolean isSleeping() {
        return this.dataTracker.get(SLEEPING);
    }

    public void setSleeping(boolean isSleeping) {
        this.dataTracker.set(SLEEPING, isSleeping);
    }

    public boolean isEnraged() {
        return this.dataTracker.get(ENRAGED);
    }

    public void setEnraged(boolean isEnraged) {
        this.dataTracker.set(ENRAGED, isEnraged);
    }

    @Override
    public void setSitting(boolean sitting) {
        if(!this.getEntityWorld().isClient()) {
            if(sitting) {
                this.getBrain().remember(MemoryModulesME.SITTING, true);
                this.getBrain().forget(MemoryModuleType.WALK_TARGET);
            }
            else {
                this.getBrain().forget(MemoryModulesME.SITTING);
            }

            this.removeAllPassengers();
        }

        super.setSitting(sitting);
    }

    public boolean isScavenging() {
        return this.dataTracker.get(SCAVENGING);
    }

    public void setScavenging(boolean isDigging) {
        this.dataTracker.set(SCAVENGING, isDigging);
    }
    public boolean isRoaring() {
        return this.dataTracker.get(ROARING);
    }

    public void setRoaring(boolean isRoaring) {
        this.dataTracker.set(ROARING, isRoaring);
    }

    @Override
    protected Brain<?> deserializeBrain(Dynamic<?> dynamic) {
        return CaveTrollBrain.create(this, dynamic);
    }

    // The brain is always built by CaveTrollBrain.create, so the cast holds
    @SuppressWarnings("unchecked")
    @Override
    public Brain<CaveTrollEntity> getBrain() {
        return (Brain<CaveTrollEntity>)super.getBrain();
    }

    @Override
    public List<RaceType> getCompatibleRaces() {
        return ImmutableList.of(RaceType.SNAGA, RaceType.GOBLIN, RaceType.ORC, RaceType.URUK);
    }

    @Override
    public boolean isFoodItem(ItemStack itemStack) {
        return itemStack.isIn(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "troll_food")));
    }

    @Override
    public boolean isBondingItem(ItemStack itemStack) {
        return itemStack.isIn(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "chains")));
    }

    public static boolean shouldTarget(LivingEntity target) {
        return target instanceof NpcEntity || target instanceof PlayerEntity || target instanceof Pouncer;
    }

    @Override
    protected float calculateNextStepSoundDistance() {
        // distanceTraveled grows by 0.6 per block
        return this.distanceTraveled + (this.isRunningGait() ? RUN_STRIDE : WALK_STRIDE) * 0.6f;
    }

    public boolean isRunningGait() {
        return this.isSprinting() || this.isCharging() || (this.getControllingPassenger() != null && this.getControllingPassenger().isSprinting());
    }

    @Override
    protected void updateLimbs(float posDelta) {
        // Uncapped, so the legs keep pace with the ground at any speed
        this.limbAnimator.updateLimbs(posDelta * 6.0f, 0.2f, 1.0f);
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundsME.CAVE_TROLL_DEATH;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsME.CAVE_TROLL_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getEatSound() {
        return super.getEatSound();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsME.CAVE_TROLL_IDLE;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if(this.hasControllingPassenger() && this.getControllingPassenger().isSprinting()) {
            this.playSound(SoundsME.CAVE_TROLL_STEP, 1.5f, 1.0f);
        }
        else {
            this.playSound(SoundsME.CAVE_TROLL_STEP, 1.0f, 1.0f);
        }
    }

    @Nullable
    protected SoundEvent getRoarSound() {
        return SoundsME.CAVE_TROLL_ROAR;
    }

    public void playRoarSound() {
        this.playSound(this.getRoarSound());
    }

    public static boolean canSpawn(EntityType<CaveTrollEntity> type, ServerWorldAccess serverWorldAccess, SpawnReason spawnReason, BlockPos blockPos, Random random) {
        return SpawnUtil.canSpawn(blockPos, serverWorldAccess, spawnReason);
    }
}
