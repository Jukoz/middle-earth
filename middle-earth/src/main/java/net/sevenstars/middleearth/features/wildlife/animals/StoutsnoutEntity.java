package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.entity.AnimationState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;
import net.sevenstars.middleearth.entity.goals.BeastRevengeGoal;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.utils.PlayerUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Stoutsnout, a stocky boar bred by the Dwarves of the Iron Hills and Erebor. Only a Dwarf, or a creative player,
 * can tame and ride one. It takes a saddle and saddlebags, and wears cosmetic tusk caps fitted with their material.
 */
public class StoutsnoutEntity extends AbstractBeastEntity {
    public static final String DWARVES_ONLY = "message." + MiddleEarth.MOD_ID + ".stoutsnout_boar.dwarves_only";
    private static final List<RaceType> RIDERS = List.of(RaceType.DWARF);
    private static final TrackedData<Integer> SKIN = DataTracker.registerData(StoutsnoutEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> TRIM = DataTracker.registerData(StoutsnoutEntity.class, TrackedDataHandlerRegistry.INTEGER);
    public static final int SKINS = 3;
    private static final float MIN_HEALTH = 30, MAX_HEALTH = 36;
    private static final double MIN_SPEED = 0.18, MAX_SPEED = 0.22, MIN_JUMP = 0.42, MAX_JUMP = 0.48;

    public final AnimationState sniffAnimationState = new AnimationState();
    public final AnimationState digAnimationState = new AnimationState();
    private int flourishTicks;

    public StoutsnoutEntity(EntityType<? extends AbstractBeastEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createStoutsnoutAttributes() {
        return AnimalEntity.createAnimalAttributes()
                .add(EntityAttributes.MAX_HEALTH, MIN_HEALTH)
                .add(EntityAttributes.MOVEMENT_SPEED, MIN_SPEED)
                .add(EntityAttributes.JUMP_STRENGTH, MIN_JUMP)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(EntityAttributes.ATTACK_DAMAGE, 4.0)
                .add(EntityAttributes.FOLLOW_RANGE, 24.0)
                .add(EntityAttributes.STEP_HEIGHT, 1.0)
                .add(EntityAttributes.SAFE_FALL_DISTANCE, 6.0);
    }

    @Override
    protected void initAttributes(Random random) {
        getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(MIN_HEALTH + random.nextInt(4) + random.nextInt(4));
        getAttributeInstance(EntityAttributes.MOVEMENT_SPEED).setBaseValue(MIN_SPEED + spread(random) * (MAX_SPEED - MIN_SPEED));
        getAttributeInstance(EntityAttributes.JUMP_STRENGTH).setBaseValue(MIN_JUMP + spread(random) * (MAX_JUMP - MIN_JUMP));
    }

    private static double spread(Random random) {
        return (random.nextDouble() + random.nextDouble() + random.nextDouble()) / 3.0;
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.6, false));
        goalSelector.add(3, new AnimalMateGoal(this, 1.0));
        goalSelector.add(4, new TemptGoal(this, 1.1, this::isBreedingItem, false));
        goalSelector.add(5, new WanderAroundFarGoal(this, 1.0));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        goalSelector.add(7, new LookAroundGoal(this));
        targetSelector.add(1, new BeastRevengeGoal(this, new Class[0]).setGroupRevenge());
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(SKIN, 0);
        builder.add(TRIM, 0);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("Skin", getSkin());
        view.putInt("Trim", getTrim().ordinal());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        dataTracker.set(SKIN, Math.floorMod(view.getInt("Skin", 0), SKINS));
        dataTracker.set(TRIM, StoutsnoutTrim.byIndex(view.getInt("Trim", 0)).ordinal());
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        dataTracker.set(SKIN, random.nextInt(SKINS));
        return super.initialize(world, difficulty, reason, data);
    }

    public int getSkin() {
        return dataTracker.get(SKIN);
    }

    public StoutsnoutTrim getTrim() {
        return StoutsnoutTrim.byIndex(dataTracker.get(TRIM));
    }

    public void setTrim(StoutsnoutTrim trim) {
        dataTracker.set(TRIM, trim.ordinal());
    }

    public static boolean mayHandle(PlayerEntity player) {
        return PlayerUtil.isOfRace(player, RIDERS) || player.isCreative();
    }

    /** Dwarf characters ride it too. */
    public static boolean mayRide(NpcEntity npc) {
        NpcClass npcClass = npc.getNpcClass();
        return npcClass != null && RaceRegistry.DWARF.getValue().equals(npcClass.getRace());
    }

    // the server alone decides who rides, so /ride and every other mounting path keeps to Dwarves;
    // no other creature is carried
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (!getEntityWorld().isClient()) {
            boolean fits = passenger instanceof PlayerEntity player ? mayHandle(player)
                : passenger instanceof NpcEntity npc && mayRide(npc);
            if (!fits) return false;
        }
        return super.canAddPassenger(passenger);
    }

    /** Shears take the trim off before anything else on the boar, the saddle included. */
    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.isOf(Items.SHEARS) && isTame() && getTrim() != StoutsnoutTrim.NONE && (getEntityWorld().isClient() || mayHandle(player))) {
            if (!getEntityWorld().isClient()) {
                setTrim(StoutsnoutTrim.NONE);
                stack.damage(1, player, hand.getEquipmentSlot());
                getEntityWorld().playSoundFromEntity(null, this, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.NEUTRAL, 1.0F, 1.0F);
            }
            return ActionResult.SUCCESS;
        }
        return super.interact(player, hand);
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (isClientWorld()) return stack.isEmpty() ? super.interactMob(player, hand) : ActionResult.PASS;

        if (!mayHandle(player)) {
            if (stack.isEmpty() || isBondingItem(stack)) {
                player.sendMessage(Text.translatable(DWARVES_ONLY), true);
                return ActionResult.SUCCESS_SERVER;
            }
            return ActionResult.PASS;
        }
        if (isTame()) {
            if (isBreedingItem(stack)) {
                if (getHealth() < getMaxHealth()) {
                    stack.decrementUnlessCreative(1, player);
                    heal(4.0F);
                    return ActionResult.SUCCESS_SERVER;
                }
                if (getBreedingAge() == 0 && canEat()) {
                    eat(player, hand, stack);
                    lovePlayer(player);
                    return ActionResult.SUCCESS_SERVER;
                }
            }
            StoutsnoutTrim trim = StoutsnoutTrim.of(stack);
            if (trim != StoutsnoutTrim.NONE && trim != getTrim() && !isBaby()) {
                setTrim(trim);
                stack.decrementUnlessCreative(1, player);
                playSound(SoundEvents.ENTITY_ITEM_FRAME_ADD_ITEM, 1.0F, 1.0F);
                return ActionResult.SUCCESS_SERVER;
            }
        }
        return super.interactMob(player, hand);
    }

    @Override
    protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        return super.getPassengerAttachmentPos(passenger, dimensions, scaleFactor).add(0, isSitting() ? -0.3 : 0, 0);
    }

    @Override
    @Nullable
    public PassiveEntity createChild(ServerWorld world, PassiveEntity mate) {
        StoutsnoutEntity child = Stoutsnouts.STOUTSNOUT_BOAR.create(world, SpawnReason.BREEDING);
        if (child != null) {
            int skin = random.nextInt(9) < 8 ? (random.nextBoolean() ? getSkin() : ((StoutsnoutEntity) mate).getSkin()) : random.nextInt(SKINS);
            child.dataTracker.set(SKIN, skin);
            setChildAttributes(mate, child);
        }
        return child;
    }

    @Override
    protected void setChildAttributes(PassiveEntity other, AbstractHorseEntity child) {
        setChildAttribute(other, child, EntityAttributes.MAX_HEALTH, MIN_HEALTH, MAX_HEALTH);
        setChildAttribute(other, child, EntityAttributes.MOVEMENT_SPEED, MIN_SPEED, MAX_SPEED);
        setChildAttribute(other, child, EntityAttributes.JUMP_STRENGTH, MIN_JUMP, MAX_JUMP);
    }

    @Override
    public EntityDimensions getBaseDimensions(EntityPose pose) {
        return isBaby() ? getType().getDimensions().scaled(0.5F) : super.getBaseDimensions(pose);
    }

    @Override
    public boolean canBreedWith(AnimalEntity other) {
        return other instanceof StoutsnoutEntity && other != this && canBreed() && ((StoutsnoutEntity) other).canBreed();
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.isOf(Items.CARROT) || stack.isOf(Items.POTATO);
    }

    @Override
    public boolean isBondingItem(ItemStack stack) {
        return isBreedingItem(stack);
    }

    @Override
    public boolean isFoodItem(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isCommandItem(ItemStack stack) {
        return stack.isOf(Items.STICK);
    }

    @Override
    public boolean usesTameness() {
        return false;
    }

    @Override
    public DispositionType getDisposition() {
        return DispositionType.GOOD;
    }

    @Override
    public List<RaceType> getCompatibleRaces() {
        return RIDERS;
    }

    @Override
    public boolean canCharge() {
        return false;
    }

    @Override
    public boolean canSprintAsVehicle() {
        return true;
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity rider) {
        float speed = (float) getAttributeValue(EntityAttributes.MOVEMENT_SPEED);
        return isSitting() ? super.getSaddledSpeed(rider) : rider.isSprinting() ? speed : speed * 0.6F;
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        if (isSitting()) getNavigation().stop();
    }

    /** Sleeping while sat, waking on standing, and now and then a sniff or a dig while standing idle. */
    @Override
    protected void setupAnimationStates() {
        if (isSitting()) {
            startSittingAnimationState.startIfNotRunning(age);
        } else if (startSittingAnimationState.isRunning()) {
            startSittingAnimationState.stop();
            stopSittingAnimationState.start(age);
        }

        boolean idle = isOnGround() && !isSitting() && !hasPassengers() && getVelocity().horizontalLengthSquared() < 1.0E-4;
        if (!idle || --flourishTicks <= 0) {
            sniffAnimationState.stop();
            digAnimationState.stop();
        }
        if (idle && flourishTicks <= 0 && random.nextInt(500) == 0) {
            boolean sniff = random.nextBoolean();
            (sniff ? sniffAnimationState : digAnimationState).start(age);
            flourishTicks = sniff ? 80 : 35;
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_PIG_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_HOGLIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_HOGLIN_DEATH;
    }

    @Override
    protected SoundEvent getAngrySound() {
        return SoundEvents.ENTITY_HOGLIN_ANGRY;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ENTITY_PIG_STEP, 0.2F, 0.85F);
    }

    @Override
    public float getSoundPitch() {
        return isBaby() ? 1.3F : 0.8F;
    }
}
