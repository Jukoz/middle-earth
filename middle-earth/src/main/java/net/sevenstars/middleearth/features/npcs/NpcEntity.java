package net.sevenstars.middleearth.features.npcs;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.SharedConstants;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.component.type.BlocksAttacksComponent;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.StopAndLookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.consume.UseAction;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.seat.SeatEntity;
import net.sevenstars.middleearth.features.npcs.ai.CarryGoal;
import net.sevenstars.middleearth.features.npcs.ai.CompanyGoal;
import net.sevenstars.middleearth.features.npcs.ai.FishGoal;
import net.sevenstars.middleearth.features.npcs.ai.FleeGoal;
import net.sevenstars.middleearth.features.npcs.ai.GoHomeGoal;
import net.sevenstars.middleearth.features.npcs.ai.HuntGoal;
import net.sevenstars.middleearth.features.npcs.ai.MournGoal;
import net.sevenstars.middleearth.features.npcs.ai.OpenGoal;
import net.sevenstars.middleearth.features.npcs.ai.RangedGoal;
import net.sevenstars.middleearth.features.npcs.ai.RemountGoal;
import net.sevenstars.middleearth.features.npcs.ai.RestGoal;
import net.sevenstars.middleearth.features.npcs.ai.SearchGoal;
import net.sevenstars.middleearth.features.npcs.ai.ShieldGoal;
import net.sevenstars.middleearth.features.npcs.ai.SidearmGoal;
import net.sevenstars.middleearth.features.npcs.ai.SightGoal;
import net.sevenstars.middleearth.features.npcs.ai.SitGoal;
import net.sevenstars.middleearth.features.npcs.ai.StrikeGoal;
import net.sevenstars.middleearth.features.npcs.ai.StrollGoal;
import net.sevenstars.middleearth.features.npcs.ai.TalkGoal;
import net.sevenstars.middleearth.features.npcs.ai.ThreatGoal;
import net.sevenstars.middleearth.features.npcs.ai.WorkGoal;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.Mount;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.features.npcs.pathing.NpcMoveControl;
import net.sevenstars.middleearth.features.npcs.pathing.NpcNavigation;
import net.sevenstars.middleearth.features.npcs.pathing.NpcPathNodeMaker;
import net.sevenstars.middleearth.features.npcs.pathing.Openable;
import net.sevenstars.middleearth.features.npcs.pathing.WakeSpot;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
import net.sevenstars.middleearth.resources.datas.common.AffinityLevel;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.races.Race;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class NpcEntity extends PathAwareEntity {
    private static final TrackedData<Optional<NpcIdentity>> IDENTITY = DataTracker.registerData(NpcEntity.class, NpcTrackedData.NPC_IDENTITY);
    private static final TrackedData<Boolean> SPEAKING = DataTracker.registerData(NpcEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    // Blocks below its feet that one who steers strikes: from an elk to the ground, not from a troll
    private static final double REACH_DOWN = 1.5;
    // Blocks within which the way to an enemy is nothing but noise
    private static final double ON_TOP = 0.5;
    private static final String IDENTITY_KEY = "Identity";
    private static final String HOUSEHOLD_KEY = "Household";
    private static final String WILD_HOME_KEY = "WildHome";
    private static final String PARTY_KEY = "PartyLeader";
    private static final String SIDEARM_KEY = "Sidearm";
    private static final String STOWED_KEY = "Stowed";
    private static final String WOUNDED_KEY = "BadlyWounded";
    // Blocks it sees off guard
    public static final int BASE_SIGHT = 32;
    // Shares of its health: under the first it is badly wounded, until it is over the second
    private static final float WOUNDED = 0.3f, RECOVERED = 0.6f;
    // Speed of one that flees, or runs to hide or out of the rain
    private static final double RUN = 1;

    private final NpcAlarm alarm = new NpcAlarm();
    private NpcHousehold household = NpcHousehold.EMPTY;
    // Where it was born wild, null for an NPC from an egg, a summon or a household
    private @Nullable BlockPos wildHome;
    // Its leader's id, null when it leads or is alone. Not resolved, so a leader in another chunk or dead still names the party
    private @Nullable UUID party;
    // A resident or a wild one saved with a class the data no longer has: it gives up its bed, if it has one, and goes on its first tick
    private boolean classGone;
    private Race.Intelligence band = Race.Intelligence.CAREFUL;
    private boolean takesStairs;
    // What it swaps the weapon in its hand for, a blade beside a bow
    private ItemStack sidearm = ItemStack.EMPTY;
    // What it held before it took up its tool, null when it has none in hand
    private @Nullable ItemStack stowed;
    private final Duties duties = new Duties();
    private final LostMount lostMount = new LostMount();
    private boolean badlyWounded;
    // The age from which a shield that an axe's blow knocked down may be raised again
    private int shieldDownUntil;

    public NpcEntity(EntityType<NpcEntity> type, World world) {
        super(type, world);
        moveControl = new NpcMoveControl(this);
        setPathfindingPenalty(PathNodeType.WALKABLE_DOOR, NpcPathNodeMaker.OPENABLE_PENALTY);
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new NpcNavigation(this, world);
    }

    @Override
    protected void initGoals() {
        // Villager's set and order with a fight put before the day, speeds scaled up for the lower speed attribute
        goalSelector.add(0, new SwimGoal(this));
        // Out of fire and the like. Nobody runs from a blow by this goal. Vanilla's tag leaves out campfires
        goalSelector.add(1, new EscapeDangerGoal(this, 1.25, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES) {
            @Override
            protected boolean isInDanger() {
                return super.isInDanger() || isBurnt();
            }
        });
        // A commoner flees an enemy and stands its ground once cornered; an archer never strikes with its bow or crossbow
        goalSelector.add(2, new FleeGoal(this, RUN));
        goalSelector.add(2, new RemountGoal(this, RUN));
        goalSelector.add(3, new SidearmGoal(this));
        goalSelector.add(3, new RangedGoal(this, 1.0));
        goalSelector.add(3, new CompanyGoal(this));
        // The off-hand shield goes up against a shooter and down within reach, beside the melee goal
        goalSelector.add(4, new ShieldGoal(this));
        // At its own movement speed
        goalSelector.add(4, new StrikeGoal(this, 1.0));
        goalSelector.add(4, new OpenGoal(this));
        goalSelector.add(5, new RestGoal(this));
        goalSelector.add(6, new GoHomeGoal(this, 0.6, RUN));
        goalSelector.add(6, new MournGoal(this));
        goalSelector.add(6, new WorkGoal(this));
        goalSelector.add(6, new FishGoal(this));
        goalSelector.add(6, new HuntGoal(this));
        goalSelector.add(6, new CarryGoal(this));
        goalSelector.add(6, new SitGoal(this));
        goalSelector.add(6, new TalkGoal(this));
        goalSelector.add(7, new StrollGoal(this, 0.6));
        // Stands with a player who comes close, and now and then with another npc
        goalSelector.add(8, new StopAndLookAtEntityGoal(this, PlayerEntity.class, 3, 1));
        goalSelector.add(8, new StopAndLookAtEntityGoal(this, NpcEntity.class, 3, 0.01f));
        goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        goalSelector.add(9, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this) {
            // Vanilla also wants the attacker inside the home radius, which would tie a fighter to its post
            @Override
            protected boolean canTrack(@Nullable LivingEntity target, TargetPredicate predicate) {
                return target != null && predicate.test(getServerWorld(mob), mob, target);
            }

            // One struck goes further for it than it sees, as far as the chase
            @Override
            protected double getFollowRange() {
                return isFighter() ? NpcSchedule.CHASE_RADIUS : super.getFollowRange();
            }
        });
        targetSelector.add(2, new ThreatGoal(this));
        targetSelector.add(2, new SightGoal(this));
        targetSelector.add(3, new SearchGoal(this));
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.FOLLOW_RANGE, BASE_SIGHT)
                .add(EntityAttributes.ATTACK_DAMAGE, 1.0)
                // Lifts the swim push over vanilla's 0.003 velocity floor, to a villager's swim speed
                .add(EntityAttributes.WATER_MOVEMENT_EFFICIENCY, 0.25);
    }

    // Everything is set before it enters the world. With a bed it is a resident, and its home is set. A resident never rides
    public static NpcEntity spawn(ServerWorld world, RegistryEntry<NpcClass> npcClass, Optional<RegistryEntry<NpcJob>> job, NpcHousehold household, BlockPos pos) {
        return npcClass.value().entityType().spawn(world, npc -> {
            npc.setUp(npcClass, job, NpcNames.near(world, pos));
            npc.setHousehold(household);
        }, pos, SpawnReason.EVENT, true, false);
    }

    // Anchored where it was born, or at its leader's anchor, in its leader's party. Set before the mount, whose passengers follow their leader
    public static NpcEntity spawnWild(ServerWorld world, RegistryEntry<NpcClass> npcClass, BlockPos pos, @Nullable NpcEntity leader) {
        return npcClass.value().entityType().spawn(world, npc -> {
            npc.wildHome = leader == null ? pos : leader.wildHome;
            Set<String> taken = NpcNames.near(world, pos);
            if(leader != null) {
                npc.follow(leader);
                // A rider is not in the world yet when its passengers spawn
                taken.add(leader.identity().name());
            }
            npc.setUp(npcClass, Optional.empty(), taken);
            npc.spawnMount();
        }, pos, SpawnReason.EVENT, true, false);
    }

    public NpcAlarm alarm() {
        return alarm;
    }

    // What a party is known by: a member's is its leader's id, anyone else's is its own
    public UUID party() {
        return party == null ? getUuid() : party;
    }

    // Whoever it follows, it joins that one's party: a mount's passengers follow the band's leader, not the rider
    public void follow(NpcEntity leader) {
        party = leader.party();
    }

    public NpcHousehold household() {
        return household;
    }

    // To another npc, with a bubble over its head
    public boolean isSpeaking() {
        return dataTracker.get(SPEAKING);
    }

    public void setSpeaking(boolean speaking) {
        dataTracker.set(SPEAKING, speaking);
    }

    public Duties duties() {
        return duties;
    }

    public boolean isWild() {
        return wildHome != null;
    }

    // It belongs to a bed
    public boolean isResident() {
        return household.bed().isPresent();
    }

    // Of a resident
    public BlockPos bed() {
        return household.bed().orElseThrow();
    }

    // No longer a resident: wild where it stands, so it loiters there and goes like any wild NPC. The next setHome anchors it there
    public void leave() {
        household = NpcHousehold.EMPTY;
        wildHome = getBlockPos();
    }

    public @Nullable BlockPos wildHome() {
        return wildHome;
    }

    public void setHousehold(NpcHousehold household) {
        this.household = household;
        NpcSchedule.setHome(this);
    }

    public NpcIdentity identity() {
        return dataTracker.get(IDENTITY).orElseThrow();
    }

    // Not for an npc in the world, but one that is read or named before it is set up
    public boolean hasIdentity() {
        return dataTracker.get(IDENTITY).isPresent();
    }

    public void setUp(RegistryEntry<NpcClass> entry, Optional<RegistryEntry<NpcJob>> job) {
        setUp(entry, job, Set.of());
    }

    private void setUp(RegistryEntry<NpcClass> entry, Optional<RegistryEntry<NpcJob>> job, Set<String> taken) {
        // A command can change the class of one that wears another's gear. What a summon names itself is kept
        if(hasIdentity())
            for(EquipmentSlot slot : EquipmentSlot.VALUES)
                equipStack(slot, ItemStack.EMPTY);
        DynamicRegistryManager registries = getRegistryManager();
        NpcClass npcClass = entry.value();
        TexturePresetDataPool textures = registries.getOrThrow(DynamicRegistriesME.TEXTURE_PRESETS).getOrThrow(npcClass.texture()).value();
        EntityCategories category = textures.randomCategory(random);
        dataTracker.set(IDENTITY, Optional.of(new NpcIdentity(entry, job, NpcNames.roll(npcClass, category, taken, random), NpcTextureData.roll(textures.roll(category, random), random))));

        List<AttributeRoll> rolls = new ArrayList<>(getRace().npcAttributes(category));
        rolls.addAll(npcClass.attributes());
        AttributeRoll.clearModifiers(rolls, this);
        AttributeRoll.apply(rolls, this);

        Gear gear = npcClass.gear().get(random);
        if(job.isPresent())
            gear = gear.replacedBy(job.get().value().gear());
        gear.equip(this);
        stowed = null;
        setHealth(getMaxHealth());
    }

    private void spawnMount() {
        if(getEntityWorld() instanceof ServerWorld world)
            identity().npcClass().value().mount().ifPresent(mount -> mount.spawn(world, this));
    }

    public boolean isPrisoner() {
        return identity().job().filter(job -> job.matchesKey(NpcJobs.PRISONER)).isPresent();
    }

    public Race getRace() {
        return getRegistryManager().getOrThrow(DynamicRegistriesME.RACE).getOrThrow(identity().npcClass().value().race()).value();
    }

    public Faction faction() {
        return getRegistryManager().getOrThrow(DynamicRegistriesME.FACTION).getOrThrow(identity().npcClass().value().faction()).value();
    }

    private RegistryEntry<NpcClass> randomClass() {
        return Util.getRandom(getRegistryManager().getOrThrow(DynamicRegistriesME.NPC_CLASS).streamEntries().filter(this::isOfRace).toList(), random);
    }

    private boolean isOfRace(RegistryEntry<NpcClass> npcClass) {
        return npcClass.value().entityType() == getType();
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IDENTITY, Optional.empty());
        builder.add(SPEAKING, false);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        // Not the one it was rolled to stand in, or it would be read as one of that class
        if(!classGone)
            dataTracker.get(IDENTITY).ifPresent(identity -> view.put(IDENTITY_KEY, NpcIdentity.CODEC, identity));
        view.put(HOUSEHOLD_KEY, NpcHousehold.CODEC, household);
        if(wildHome != null)
            view.put(WILD_HOME_KEY, BlockPos.CODEC, wildHome);
        view.putNullable(PARTY_KEY, Uuids.INT_STREAM_CODEC, party);
        view.put(SIDEARM_KEY, ItemStack.OPTIONAL_CODEC, sidearm);
        view.putNullable(STOWED_KEY, ItemStack.OPTIONAL_CODEC, stowed);
        view.putBoolean(WOUNDED_KEY, badlyWounded);
        lostMount.write(view);
    }

    @Override
    protected void readCustomData(ReadView view) {
        // Before the health, which is judged by it
        badlyWounded = view.getBoolean(WOUNDED_KEY, false);
        super.readCustomData(view);
        household = view.read(HOUSEHOLD_KEY, NpcHousehold.CODEC).orElse(NpcHousehold.EMPTY);
        wildHome = view.read(WILD_HOME_KEY, BlockPos.CODEC).orElse(null);
        party = view.read(PARTY_KEY, Uuids.INT_STREAM_CODEC).orElse(null);
        sidearm = view.read(SIDEARM_KEY, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        stowed = view.read(STOWED_KEY, ItemStack.OPTIONAL_CODEC).orElse(null);
        lostMount.read(view);
        // One of another race, from a summon or an edit, is dropped
        restoreIdentity(view.read(IDENTITY_KEY, NpcIdentity.CODEC).filter(identity -> isOfRace(identity.npcClass())));
        // Saved at work, it takes its tool up again with the goal
        putAway();
        // Vanilla scales it only after its first step, and at full size a dwarf walks into the stair before it
        calculateDimensions();
    }

    private void restoreIdentity(Optional<NpcIdentity> saved) {
        if(saved.isPresent()) {
            // A spawner names a class and a job, and the rest is rolled
            if(NpcTextureData.NONE.equals(saved.get().textures()))
                setUp(saved.get().npcClass(), saved.get().job());
            else
                dataTracker.set(IDENTITY, saved);
        // An egg has set its class already
        } else if(!hasIdentity()) {
            setUp(randomClass(), Optional.empty());
            classGone = isResident() || isWild();
        }
    }

    // A summon or a spawner given only the id: its class came with the read, and its mount comes here
    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        EntityData initialized = super.initialize(world, difficulty, reason, data);
        // Nobody else sends away those of a spawner, which counts only the ones close to it
        if(reason == SpawnReason.SPAWNER)
            wildHome = getBlockPos();
        if(hasIdentity())
            spawnMount();
        return initialized;
    }

    // Vanilla calls this for every egg use, after initialize and before the NPC enters the world
    @Override
    protected void copyComponentsFrom(ComponentsAccess from) {
        super.copyComponentsFrom(from);
        RegistryEntry<NpcClass> entry = from.get(NpcComponents.NPC_CLASS);
        setUp(entry == null ? randomClass() : entry, Optional.empty());
        spawnMount();
    }

    // Only hostile mobs and players end a swing themselves: without this the arm never comes back and never swings again
    @Override
    public void tickMovement() {
        tickHandSwing();
        super.tickMovement();
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        lostMount.tick(world, this);
        // Out of a fight wounds heal as a horse's do, most of them by the next day
        if(getTarget() == null && random.nextInt(900) == 0)
            heal(1);
        if(onceASecond()) {
            Residents.check(world, this);
            duties.update(world, this);
            NpcSchedule.setHome(this);
        }
    }

    // Of those within the range that it can see
    public <T extends LivingEntity> @Nullable T closest(ServerWorld world, List<T> among, double range) {
        return world.getClosestEntity(among, TargetPredicate.createNonAttackable().setBaseMaxDistance(range), this, getX(), getY(), getZ());
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(health);
        badlyWounded = getHealth() < getMaxHealth() * (badlyWounded ? RECOVERED : WOUNDED);
    }

    public boolean isBadlyWounded() {
        return badlyWounded;
    }

    // Staggered
    public boolean onceASecond() {
        return (age + getId()) % 20 == 0;
    }

    // Off its bed and its seat. One loaded on either gets up before it fights
    public boolean isUp() {
        return !isSleeping() && !(getVehicle() instanceof SeatEntity);
    }

    // In the air it has no path to judge: knocked back by a blow, or on a hop
    public boolean footed() {
        return isOnGround() || isTouchingWater() || isClimbing();
    }

    // Vanilla lets an open trapdoor over a vanilla ladder be climbed; this also takes the mod's ladders
    @Override
    public boolean isClimbing() {
        BlockState state = getBlockStateAtPos();
        return super.isClimbing() || Openable.of(state, getEntityWorld().getBlockState(getBlockPos().down())) == Openable.HATCH && state.get(Properties.OPEN);
    }

    @Override
    public void tick() {
        if(classGone && getEntityWorld() instanceof ServerWorld world) {
            Residents.vacate(world, this, world.getTime());
            discard();
            return;
        }
        super.tick();
    }

    // Vanilla's current is stronger than an npc's walk at any depth, so ignore it in water one block deep
    @Override
    public boolean isPushedByFluids() {
        World world = getEntityWorld();
        BlockPos feet = getBlockPos();
        return super.isPushedByFluids() && (world.getBlockState(feet.down()).isOf(Blocks.WATER) || !world.getFluidState(feet.up()).isEmpty());
    }

    // Tall races stay as wide as their type, narrow enough for ladders and doors
    @Override
    protected EntityDimensions getBaseDimensions(EntityPose pose) {
        EntityDimensions base = super.getBaseDimensions(pose);
        return getScale() > 1 ? base.scaled(1 / getScale(), 1) : base;
    }

    @Override
    protected Text getDefaultName() {
        if(!hasIdentity())
            return super.getDefaultName();
        return Text.translatable(NpcIdentity.NAMED_KEY, identity().name(), title());
    }

    private Text title() {
        NpcIdentity identity = identity();
        // A trade replaces the class name and takes the faction's
        Optional<RegistryEntry<NpcJob>> trade = identity.job().filter(job -> job.value().isTrade());
        if(trade.isPresent())
            return Text.translatable(NpcJob.nameKey(trade.get().getKey().orElseThrow()),
                    Text.translatable(identity.npcClass().value().faction().getValue().toTranslationKey("faction")));
        return Text.translatable(NpcClass.nameKey(identity.npcClass().getKey().orElseThrow()));
    }

    // A commoner, whose routine is timid, runs from its enemy where a fighter goes for it
    public boolean isFighter() {
        return identity().routine() != Routine.TIMID_DAY;
    }

    // A resident fighter with no trade or duty. True of a wild one too, so callers also ask for its bed or work hours
    public boolean isGuard() {
        return isFighter() && identity().job().isEmpty();
    }

    // It has a target and goes for it. A commoner fights only a neutral that struck it
    public boolean fights() {
        LivingEntity target = getTarget();
        return target != null && (isFighter() || !NpcRelations.isEnemy(this, target));
    }

    // Calls the site's fighters whichever goal took the enemy. The home point is the chase ring's centre while it has a target
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        boolean fighting = getTarget() != null;
        super.setTarget(target);
        judgeRisk();
        if(fighting != (target != null))
            NpcSchedule.setHome(this);
        if(target != null && getEntityWorld() instanceof ServerWorld world)
            alarm.call(world, this, target);
    }

    // Nor the mount of a player it can't target, one in creative
    @Override
    public boolean canTarget(LivingEntity target) {
        return NpcSchedule.withinReach(this, target) && NpcRelations.regards(this, target) == AffinityLevel.HOSTILE && super.canTarget(target)
                && (!(target.getControllingPassenger() instanceof PlayerEntity rider) || super.canTarget(rider));
    }

    // The drop it takes, set with the target so the path maker reads a field per node: its race's while it fights
    private void judgeRisk() {
        band = fights() ? getRace().getIntelligence() : Race.Intelligence.CAREFUL;
    }

    // A stroll goes down no drop of more than a block, so none it can't climb back up. Not once it has a target: the melee goal searches before the stroll stops
    public void setTakesStairs(boolean takesStairs) {
        this.takesStairs = takesStairs;
    }

    @Override
    public int getSafeFallDistance() {
        return switch(band) {
            case RECKLESS -> getEntityWorld().getHeight();
            case RASH -> super.getSafeFallDistance();
            case CAREFUL -> takesStairs && getTarget() == null ? 1 : getSafeFallDistance(0);
        };
    }

    @Override
    public float getPathfindingPenalty(PathNodeType type) {
        // Vanilla only makes fire costly, so npcs walked through campfires
        if(type == PathNodeType.DAMAGE_FIRE && !isBurnt())
            return -1;
        return super.getPathfindingPenalty(type);
    }

    // An npc that is already burning has to be able to walk out
    private boolean isBurnt() {
        DamageSource source = getRecentDamageSource();
        return source != null && source.isIn(DamageTypeTags.IS_FIRE);
    }

    // Arrows are never short. Vanilla loads a crossbow only from this, and a mob has no quiver to look in
    @Override
    public ItemStack getProjectileType(ItemStack weapon) {
        return Gear.isRanged(weapon) ? new ItemStack(Items.ARROW) : ItemStack.EMPTY;
    }

    @Override
    public boolean isInAttackRange(LivingEntity entity) {
        return reaches(struckFor(entity));
    }

    // A rider can sit over its head, and then its mount will do
    private LivingEntity struckFor(LivingEntity enemy) {
        return !reaches(enemy) && enemy.getVehicle() instanceof LivingEntity mount ? mount : enemy;
    }

    // A spear's minimum reach is for a player's jab; a mob walks right up and could never strike
    // The striking hand's, not the item in use: a raised shield in the off hand does not shorten it
    private boolean reaches(LivingEntity entity) {
        AttackRangeComponent range = getStackInHand(nextHand()).get(DataComponentTypes.ATTACK_RANGE);
        return range == null ? super.isInAttackRange(entity) : getAttackBox(range.getEffectiveMaxRange(this)).intersects(entity.getBoundingBox());
    }

    // Vanilla's rider reaches no lower than its own feet, over the head of one on foot
    @Override
    protected Box getAttackBox(double reach) {
        Box box = super.getAttackBox(reach);
        return getControllingVehicle() != null ? box.withMinY(box.minY - REACH_DOWN) : box;
    }

    public boolean holdsRanged() {
        return Gear.isRanged(getMainHandStack());
    }

    // A blade to its bow or a bow to its blade. A command can leave it with two of a kind, and those are not swapped
    // Nor is a tool or a load, which putAway would write the bow over
    public boolean hasSidearm() {
        return stowed == null && !sidearm.isEmpty() && Gear.isRanged(sidearm) != holdsRanged();
    }

    public void setSidearm(ItemStack sidearm) {
        this.sidearm = sidearm;
    }

    public void swapSidearm() {
        clearActiveItem();
        ItemStack held = getMainHandStack();
        equipStack(EquipmentSlot.MAINHAND, sidearm);
        // Vanilla does this on the next tick, after a blow struck in this one
        exchangeModifiers(held, getMainHandStack());
        sidearm = held;
    }

    // Air empties its hand
    public void takeUp(Item tool) {
        if(stowed != null)
            return;
        stowed = getMainHandStack();
        equipStack(EquipmentSlot.MAINHAND, new ItemStack(tool));
    }

    // Back to what it held before
    public void putAway() {
        if(stowed == null)
            return;
        equipStack(EquipmentSlot.MAINHAND, stowed);
        stowed = null;
    }

    // A weapon in each hand
    public boolean dualWields() {
        return getMainHandStack().contains(DataComponentTypes.WEAPON) && getOffHandStack().contains(DataComponentTypes.WEAPON);
    }

    // The hand of the next blow, in turn when both hold a weapon
    private Hand nextHand() {
        return dualWields() && preferredHand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
    }

    // A blow of the hand it last swung. Vanilla knows only the main hand's
    @Override
    public ItemStack getWeaponStack() {
        return preferredHand == Hand.OFF_HAND ? getOffHandStack() : getMainHandStack();
    }

    // One that gets behind it is struck once it has turned. A rider turns only as far as its mount lets it
    public boolean faces(LivingEntity target) {
        Vec3d way = target.getEntityPos().subtract(getEntityPos());
        return hasVehicle() || way.horizontalLengthSquared() < ON_TOP * ON_TOP || Vec3d.fromPolar(0, getHeadYaw()).dotProduct(way) >= 0;
    }

    // The one it fights, or else the last to strike it
    @Nullable LivingEntity enemy() {
        return getTarget() != null ? getTarget() : getAttacker();
    }

    public void strike(ServerWorld world, LivingEntity target) {
        LivingEntity struck = struckFor(target);
        swingHand(nextHand());
        ItemStack held = getMainHandStack(), weapon = getWeaponStack();
        // An item's damage counts in the main hand only, so the off hand's stands in for it during the blow
        exchangeModifiers(held, weapon);
        tryAttack(world, struck);
        exchangeModifiers(weapon, held);
    }

    private void exchangeModifiers(ItemStack from, ItemStack to) {
        if(from == to)
            return;
        getAttributes().removeModifiers(inMainHand(from));
        getAttributes().addTemporaryModifiers(inMainHand(to));
    }

    private static Multimap<RegistryEntry<EntityAttribute>, EntityAttributeModifier> inMainHand(ItemStack stack) {
        Multimap<RegistryEntry<EntityAttribute>, EntityAttributeModifier> modifiers = HashMultimap.create();
        stack.applyAttributeModifiers(EquipmentSlot.MAINHAND, modifiers::put);
        return modifiers;
    }

    @Override
    protected boolean isInSameTeam(Entity other) {
        return NpcRelations.regards(this, other).isFriendly();
    }

    @Override
    public void setAttacker(@Nullable LivingEntity attacker) {
        super.setAttacker(attacker);
        if(attacker != null && getEntityWorld() instanceof ServerWorld world)
            alarm.struckBy(world, this, attacker);
    }

    // It turns to the player and says a word. Its walk ends, so that it stops to look.
    // In a fight, or with something to eat, draw or raise, the click is left to the item. A client does not know the target, so one in flight only says nothing
    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if(hand != Hand.MAIN_HAND || isSleeping() || isAttacking() || player.getStackInHand(hand).getUseAction() != UseAction.NONE)
            return super.interactMob(player, hand);
        if(!getEntityWorld().isClient() && getTarget() == null) {
            getNavigation().stop();
            lookAt(EntityAnchor.EYES, player.getEyePos());
            NpcSpeech.answer(this, player);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public ItemStack getPickBlockStack() {
        return NpcItems.npcEgg(identity().npcClass());
    }

    @Override
    protected int getExperienceToDrop(ServerWorld world) {
        return identity().npcClass().value().experience().get(random);
    }

    // A blow of a player's mount is the player's
    @Override
    protected @Nullable PlayerEntity setAttackingPlayer(DamageSource source) {
        if(source.getAttacker() != null && NpcRelations.judged(source.getAttacker()) instanceof PlayerEntity player)
            setAttacking(player, 100);
        return super.setAttackingPlayer(source);
    }

    // Only a player who is an enemy or has no faction is paid for the kill, one by fire or a fall soon after its blow too
    @Override
    protected void drop(ServerWorld world, DamageSource source) {
        PlayerEntity player = getAttackingPlayer();
        if(player != null && NpcRelations.rewards(this, player))
            super.drop(world, source);
    }

    // An axe's blow knocks a blocking shield down for its seconds, as vanilla does for a player alone
    @Override
    protected void takeShieldHit(ServerWorld world, LivingEntity attacker) {
        super.takeShieldHit(world, attacker);
        ItemStack shield = getBlockingItem();
        float seconds = attacker.getWeaponDisableBlockingForSeconds();
        if(shield != null && seconds > 0) {
            BlocksAttacksComponent blocks = shield.get(DataComponentTypes.BLOCKS_ATTACKS);
            blocks.applyShieldCooldown(world, this, seconds, shield);
            shieldDownUntil = age + (int) (seconds * blocks.disableCooldownScale() * SharedConstants.TICKS_PER_SECOND);
        }
    }

    public int shieldDownUntil() {
        return shieldDownUntil;
    }

    // The class's id names its table: middle-earth:dale.peasant rolls middle-earth:entities/dale.peasant. One given its own, as by a summon, rolls that
    @Override
    protected void dropLoot(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        if(!getLootTableKey().equals(getType().getLootTableKey())) {
            super.dropLoot(world, source, causedByPlayer);
            return;
        }
        dropLoot(world, source, causedByPlayer, RegistryKey.of(RegistryKeys.LOOT_TABLE, identity().npcClass().getKey().orElseThrow().getValue().withPrefixedPath("entities/")));
    }

    // Worn gear never drops
    @Override
    protected void dropEquipment(ServerWorld world, DamageSource source, boolean causedByPlayer) {
    }

    @Override
    public void onDeath(DamageSource source) {
        if(getControllingVehicle() instanceof MobEntity mount)
            Mount.release(mount, enemy());
        super.onDeath(source);
        if(getEntityWorld() instanceof ServerWorld world) {
            // Fire and falls have no attacker, and are the work of the player who struck it just before
            alarm.killedBy(world, this, source.getAttacker() == null ? getAttackingPlayer() : source.getAttacker());
            NpcAlarm.mourn(this);
        }
    }

    // Killed or discarded
    @Override
    protected void onRemoval(ServerWorld world, RemovalReason reason) {
        super.onRemoval(world, reason);
        // A discard does not wake a sleeper, and the bed would stay taken
        if(isSleeping())
            wakeUp();
        // Only the rider takes its mount, which is tame and would otherwise stay for good. A passenger on its back leaves it
        if(reason == RemovalReason.DISCARDED && getControllingVehicle() instanceof MobEntity mount)
            mount.discard();
        lostMount.letGo(world, this);
    }

    // On its way to another dimension, which does not wake a sleeper either
    @Override
    protected void removeFromDimension() {
        if(isSleeping())
            wakeUp();
        super.removeFromDimension();
    }

    public LostMount lostMount() {
        return lostMount;
    }

    // Every way off a mount ends here, one that goes with its mount or its own death too
    @Override
    public void dismountVehicle() {
        Entity vehicle = getVehicle();
        boolean steered = getControllingVehicle() != null;
        super.dismountVehicle();
        if(vehicle != null && isAlive() && !getEntityWorld().isClient())
            lostMount.thrownOff(vehicle, steered);
    }

    // Beside the bed where there is room now, not vanilla's pick of a crate top
    @Override
    public void wakeUp() {
        Optional<BlockPos> bed = getSleepingPosition();
        super.wakeUp();
        bed.flatMap(at -> WakeSpot.beside(this, at)).ifPresent(this::setPosition);
    }

    // The bed's next resident is due after the delay when this one dies, is discarded or leaves the world; unloading changes nothing
    // A dimension change reaches neither onRemoval nor death, so it is caught here
    @Override
    public void onRemove(RemovalReason reason) {
        super.onRemove(reason);
        if((reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION) && getEntityWorld() instanceof ServerWorld world) {
            Residents.vacate(world, this, world.getTime() + Residents.RESPAWN_TICKS);
            // Nobody else shuts the door it went through. By now its body no longer stands in it
            goalSelector.getGoals().stream().filter(goal -> goal.getGoal() instanceof OpenGoal).forEach(PrioritizedGoal::stop);
        }
    }

    // Its beast goes where it fits itself, under ceilings its rider does not
    @Override
    public boolean isInvulnerableTo(ServerWorld world, DamageSource source) {
        return source.isOf(DamageTypes.IN_WALL) && getVehicle() instanceof LivingEntity || super.isInvulnerableTo(world, source);
    }

    @Override
    public void tickRiding() {
        super.tickRiding();
        if(getControllingVehicle() instanceof PathAwareEntity mount) {
            bodyYaw = mount.bodyYaw;
            // Vanilla turns a ridden mob's own swim goal off, and the rider's lifts only the rider
            if(mount.getFluidHeight(FluidTags.WATER) > mount.getSwimHeight() || mount.isInLava())
                mount.getJumpControl().setActive();
        }
        else if(getVehicle() instanceof SeatEntity seat)
            bodyYaw = seat.getYaw();
    }

    @Override
    public boolean shouldControlVehicles() {
        return true;
    }

    // Only a wild NPC despawns, as a wild mob does. Vanilla's rule keeps a wild rider for good and lets an egg NPC walk off
    @Override
    public boolean cannotDespawn() {
        return !isWild();
    }

    // A lead would overwrite the home point every tick
    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canUsePortals(boolean allowVehicles) {
        return false;
    }

    // A walker is not pushed by other npcs: on a stair or ladder two push each other to a stop, and one at work by a door pushes it off the doorway
    // A horse in its stall has nowhere to yield to, and would pen in the groom who walked in beside it
    private boolean walksPast(Entity entity) {
        return getTarget() == null && !getNavigation().isIdle() && (entity instanceof NpcEntity || entity instanceof AbstractHorseEntity && !entity.hasPassengers());
    }

    @Override
    public void pushAwayFrom(Entity entity) {
        if(!walksPast(entity))
            super.pushAwayFrom(entity);
    }

    // The other's push moves both, so its side is skipped here too
    @Override
    protected void pushAway(Entity entity) {
        if(!walksPast(entity))
            super.pushAway(entity);
    }

    // Boats and minecarts pick up passengers with the plain call, which is only for getting back on. A forced call, as Mount makes, skips this
    @Override
    protected boolean canStartRiding(Entity entity) {
        return entity == lostMount.get(this) && super.canStartRiding(entity);
    }
}
