package net.sevenstars.middleearth.features.npcs;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.StopAndLookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.consume.UseAction;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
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
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.ai.FleeGoal;
import net.sevenstars.middleearth.features.npcs.ai.GoHomeGoal;
import net.sevenstars.middleearth.features.npcs.ai.OpenGoal;
import net.sevenstars.middleearth.features.npcs.ai.RangedGoal;
import net.sevenstars.middleearth.features.npcs.ai.RestGoal;
import net.sevenstars.middleearth.features.npcs.ai.ShieldGoal;
import net.sevenstars.middleearth.features.npcs.ai.SightGoal;
import net.sevenstars.middleearth.features.npcs.ai.StandGoal;
import net.sevenstars.middleearth.features.npcs.ai.StrollGoal;
import net.sevenstars.middleearth.features.npcs.ai.ThreatGoal;
import net.sevenstars.middleearth.features.npcs.ai.WorkGoal;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.Mount;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.features.npcs.pathing.NpcMoveControl;
import net.sevenstars.middleearth.features.npcs.pathing.NpcNavigation;
import net.sevenstars.middleearth.features.npcs.pathing.Openable;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
import net.sevenstars.middleearth.resources.datas.common.AffinityLevel;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class NpcEntity extends PathAwareEntity {
    private static final TrackedData<Optional<NpcIdentity>> IDENTITY = DataTracker.registerData(NpcEntity.class, NpcTrackedData.NPC_IDENTITY);
    private static final TrackedData<Optional<NpcTextureData>> TEXTURES = DataTracker.registerData(NpcEntity.class, NpcTrackedData.NPC_TEXTURE_DATA);
    private static final String IDENTITY_KEY = "Identity";
    private static final String TEXTURES_KEY = "Textures";
    private static final String HOUSEHOLD_KEY = "Household";
    private static final String WILD_HOME_KEY = "WildHome";
    private static final String PARTY_KEY = "PartyLeader";

    // Tall races stay narrow enough for ladders and doors
    private static final float MAXIMUM_WIDTH = 0.6f;

    private final NpcAlarm alarm = new NpcAlarm();
    private NpcHousehold household = NpcHousehold.EMPTY;
    // Where it was born wild, null for an NPC from an egg, a summon or a household
    private @Nullable BlockPos wildHome;
    // Its leader's id, null when it leads or is alone. Not resolved, so a leader in another chunk or dead still names the party
    private @Nullable UUID party;
    // Stood against from then on
    private @Nullable LivingEntity cornered;
    private Race.Intelligence band = Race.Intelligence.RASH;
    private boolean takesStairs;

    public enum Stance { FIGHT, FLEE, STAND }

    public NpcEntity(EntityType<NpcEntity> type, World world) {
        super(type, world);
        moveControl = new NpcMoveControl(this);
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
        // A commoner flees an enemy; an archer never strikes with its bow or crossbow; a cornered commoner stands its ground
        goalSelector.add(2, new FleeGoal(this));
        goalSelector.add(3, new RangedGoal(this));
        // The off-hand shield goes up against a shooter and down within reach, beside the melee goal
        goalSelector.add(4, new ShieldGoal(this));
        // At its own movement speed. Not pausing when idle: that setting ends a fight with an enemy outside the home radius
        goalSelector.add(4, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            public boolean canStart() {
                return stance() == Stance.FIGHT && super.canStart();
            }
        });
        goalSelector.add(4, new StandGoal(this));
        goalSelector.add(4, new OpenGoal(this));
        goalSelector.add(5, new RestGoal(this));
        goalSelector.add(6, new GoHomeGoal(this));
        goalSelector.add(6, new WorkGoal(this));
        goalSelector.add(7, new StrollGoal(this));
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
        });
        targetSelector.add(2, new ThreatGoal(this));
        targetSelector.add(2, new SightGoal(this));
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.FOLLOW_RANGE, 32.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 1.0)
                // Lifts the swim push over vanilla's 0.003 velocity floor, to a villager's swim speed
                .add(EntityAttributes.WATER_MOVEMENT_EFFICIENCY, 0.25);
    }

    // Everything is set before it enters the world. With a bed it is a resident, and its home is set. A resident never rides
    public static @Nullable NpcEntity spawn(ServerWorld world, RegistryEntry<NpcClass> npcClass, Optional<RegistryEntry<NpcJob>> job, NpcHousehold household, BlockPos pos) {
        return npcClass.value().entityType().spawn(world, npc -> {
            npc.setUp(npcClass, job, household.bed().isEmpty());
            npc.setHousehold(household);
        }, pos, SpawnReason.EVENT, true, false);
    }

    // Anchored where it was born, or at its leader's anchor, in its leader's party. Set before setUp, which spawns the mount and its passengers
    public static @Nullable NpcEntity spawnWild(ServerWorld world, RegistryEntry<NpcClass> npcClass, BlockPos pos, @Nullable NpcEntity leader) {
        return npcClass.value().entityType().spawn(world, npc -> {
            npc.wildHome = leader == null ? pos : leader.wildHome;
            if(leader != null)
                npc.follow(leader);
            npc.setUp(npcClass, Optional.empty(), true);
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

    // For the debug lines' label
    public List<String> runningGoals() {
        return goalSelector.getGoals().stream().filter(PrioritizedGoal::isRunning).map(goal -> goal.getGoal().getClass())
                .map(type -> type.isAnonymousClass() ? type.getSuperclass().getSimpleName() : type.getSimpleName()).toList();
    }

    public NpcHousehold household() {
        return household;
    }

    public boolean isWild() {
        return wildHome != null;
    }

    // It belongs to a bed
    public boolean isResident() {
        return household.bed().isPresent();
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

    public Optional<NpcIdentity> getIdentity() {
        return dataTracker.get(IDENTITY);
    }

    public Optional<NpcTextureData> getTextures() {
        return dataTracker.get(TEXTURES);
    }

    public void setUp(RegistryEntry<NpcClass> entry, Optional<RegistryEntry<NpcJob>> job, boolean mounted) {
        DynamicRegistryManager registries = getRegistryManager();
        NpcClass npcClass = entry.value();
        TexturePresetDataPool textures = registries.getOrThrow(DynamicRegistriesME.TEXTURE_PRESETS).getOrThrow(npcClass.texture()).value();
        EntityCategories category = textures.randomCategory(random);
        dataTracker.set(IDENTITY, Optional.of(new NpcIdentity(entry, job)));
        dataTracker.set(TEXTURES, Optional.of(NpcTextureData.roll(textures.roll(category, random), random)));

        List<AttributeRoll> rolls = new ArrayList<>(getRace().npcAttributes(category));
        rolls.addAll(npcClass.attributes());
        AttributeRoll.apply(rolls, this);

        Gear gear = npcClass.gear().get(random);
        if(job.isPresent())
            gear = gear.replacedBy(job.get().value().gear());
        gear.equip(this);
        setHealth(getMaxHealth());
        if(mounted && getEntityWorld() instanceof ServerWorld world)
            npcClass.mount().ifPresent(mount -> mount.spawn(world, this));
    }

    public boolean isPrisoner() {
        return getIdentity().flatMap(NpcIdentity::job).filter(job -> job.matchesKey(NpcJobs.PRISONER)).isPresent();
    }

    public Race getRace() {
        return getRegistryManager().getOrThrow(DynamicRegistriesME.RACE).getOrThrow(RegistryKey.of(DynamicRegistriesME.RACE, EntityType.getId(getType()))).value();
    }

    public Optional<Faction> getFaction() {
        return getIdentity().map(identity -> getRegistryManager().getOrThrow(DynamicRegistriesME.FACTION).getOrThrow(identity.npcClass().value().faction()).value());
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
        builder.add(TEXTURES, Optional.empty());
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        getIdentity().ifPresent(identity -> view.put(IDENTITY_KEY, NpcIdentity.CODEC, identity));
        getTextures().ifPresent(textures -> view.put(TEXTURES_KEY, NpcTextureData.CODEC, textures));
        view.put(HOUSEHOLD_KEY, NpcHousehold.CODEC, household);
        if(wildHome != null)
            view.put(WILD_HOME_KEY, BlockPos.CODEC, wildHome);
        view.putNullable(PARTY_KEY, Uuids.INT_STREAM_CODEC, party);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        // One of another race, from a summon or an edit, is dropped and rolled again
        view.read(IDENTITY_KEY, NpcIdentity.CODEC).filter(identity -> isOfRace(identity.npcClass())).ifPresent(identity -> dataTracker.set(IDENTITY, Optional.of(identity)));
        view.read(TEXTURES_KEY, NpcTextureData.CODEC).ifPresent(textures -> dataTracker.set(TEXTURES, Optional.of(textures)));
        household = view.read(HOUSEHOLD_KEY, NpcHousehold.CODEC).orElse(NpcHousehold.EMPTY);
        wildHome = view.read(WILD_HOME_KEY, BlockPos.CODEC).orElse(null);
        party = view.read(PARTY_KEY, Uuids.INT_STREAM_CODEC).orElse(null);
    }

    // Vanilla calls this for every egg use, after initialize and before the NPC enters the world
    @Override
    protected void copyComponentsFrom(ComponentsAccess from) {
        super.copyComponentsFrom(from);
        RegistryEntry<NpcClass> entry = from.get(NpcComponents.NPC_CLASS);
        setUp(entry == null ? randomClass() : entry, Optional.empty(), true);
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
        // Out of a fight wounds heal as a horse's do, most of them by the next day
        if(getTarget() == null && random.nextInt(900) == 0)
            heal(1);
        // Once a second, staggered
        if((age + getId()) % 20 == 0) {
            Residents.check(world, this);
            NpcSchedule.setHome(this);
        }
    }

    // Vanilla lets an open trapdoor over a vanilla ladder be climbed; this also takes the mod's ladders
    @Override
    public boolean isClimbing() {
        BlockState state = getBlockStateAtPos();
        return super.isClimbing() || Openable.of(state, getEntityWorld().getBlockState(getBlockPos().down())) == Openable.HATCH && state.get(Properties.OPEN);
    }

    // From a summon or a spawner, with a class or bare. A resident's class is gone from the data, so its bed is due and rolls the next one
    @Override
    public void tick() {
        super.tick();
        if((getIdentity().isEmpty() || getTextures().isEmpty()) && getEntityWorld() instanceof ServerWorld world) {
            if(isResident()) {
                Residents.vacate(world, this, world.getTime());
                discard();
            } else
                setUp(getIdentity().map(NpcIdentity::npcClass).orElseGet(this::randomClass), getIdentity().flatMap(NpcIdentity::job), true);
        }
    }

    // Vanilla's current is stronger than an npc's walk at any depth, so ignore it in water one block deep
    @Override
    public boolean isPushedByFluids() {
        World world = getEntityWorld();
        BlockPos feet = getBlockPos();
        return super.isPushedByFluids() && (world.getBlockState(feet.down()).isOf(Blocks.WATER) || !world.getFluidState(feet.up()).isEmpty());
    }

    @Override
    protected EntityDimensions getBaseDimensions(EntityPose pose) {
        EntityDimensions base = super.getBaseDimensions(pose);
        float width = base.width() * getScale();
        return width > MAXIMUM_WIDTH ? base.scaled(MAXIMUM_WIDTH / width, 1) : base;
    }

    @Override
    protected Text getDefaultName() {
        return getIdentity().<Text>map(identity -> {
            // A trade replaces the class name and takes the faction's
            Optional<RegistryEntry<NpcJob>> trade = identity.job().filter(job -> job.value().category() == NpcJob.Category.TRADE);
            if(trade.isPresent())
                return Text.translatable(NpcJob.nameKey(trade.get().getKey().orElseThrow()),
                        Text.translatable(identity.npcClass().value().faction().getValue().toTranslationKey("faction")));
            return Text.translatable(NpcClass.nameKey(identity.npcClass().getKey().orElseThrow()));
        }).orElseGet(super::getDefaultName);
    }

    // A commoner, whose routine is timid, runs from its enemy where a fighter goes for it
    public boolean isFighter() {
        return getIdentity().filter(identity -> !identity.routine().timid()).isPresent();
    }

    // A commoner fights only a neutral that struck it
    public Stance stance() {
        LivingEntity target = getTarget();
        if(isFighter() || target != null && !NpcRelations.isEnemy(this, target))
            return Stance.FIGHT;
        return target != null && target == cornered ? Stance.STAND : Stance.FLEE;
    }

    public void corner() {
        cornered = getTarget();
        judgeRisk();
    }

    // Calls the site's fighters whichever goal took the enemy. The home point is the chase ring's centre from the first target to the last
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

    @Override
    public boolean canTarget(LivingEntity target) {
        return NpcSchedule.withinReach(this, target) && NpcRelations.regards(this, target) == AffinityLevel.HOSTILE && super.canTarget(target);
    }

    // What it will walk into, set with the target so the path maker reads a field per node: its race's band while it fights,
    // careful while it flees or stands, rash with no target
    private void judgeRisk() {
        band = getTarget() == null ? Race.Intelligence.RASH
                : stance() == Stance.FIGHT ? getRace().getIntelligence()
                : Race.Intelligence.CAREFUL;
    }

    // While a path is planned that goes down no drop of more than a block
    public void setTakesStairs(boolean takesStairs) {
        this.takesStairs = takesStairs;
    }

    @Override
    public int getSafeFallDistance() {
        return switch(band) {
            case RECKLESS -> getEntityWorld().getHeight();
            case RASH -> takesStairs ? 1 : super.getSafeFallDistance();
            case CAREFUL -> getSafeFallDistance(0);
        };
    }

    @Override
    public float getPathfindingPenalty(PathNodeType type) {
        return switch(band) {
            case RECKLESS -> type == PathNodeType.LAVA ? 0 : super.getPathfindingPenalty(type);
            // Vanilla only makes fire costly, so calm npcs walked through campfires
            case RASH -> type == PathNodeType.DAMAGE_FIRE && getTarget() == null && !isBurnt() ? -1 : super.getPathfindingPenalty(type);
            case CAREFUL -> type == PathNodeType.DAMAGE_FIRE ? -1 : super.getPathfindingPenalty(type);
        };
    }

    // An npc that is already burning has to be able to walk out
    private boolean isBurnt() {
        DamageSource source = getRecentDamageSource();
        return source != null && source.isIn(DamageTypeTags.IS_FIRE);
    }

    // Arrows are never short. Vanilla loads a crossbow only from this, and a mob has no quiver to look in
    @Override
    public ItemStack getProjectileType(ItemStack weapon) {
        return weapon.getItem() instanceof RangedWeaponItem ? new ItemStack(Items.ARROW) : ItemStack.EMPTY;
    }

    // A spear's minimum reach is for a player's jab; a mob walks right up and could never strike
    // The main hand's, not the item in use: a raised shield in the off hand does not shorten it
    @Override
    public boolean isInAttackRange(LivingEntity entity) {
        AttackRangeComponent range = getMainHandStack().get(DataComponentTypes.ATTACK_RANGE);
        return range == null ? super.isInAttackRange(entity) : getAttackBox(range.getEffectiveMaxRange(this)).intersects(entity.getBoundingBox());
    }

    @Override
    protected boolean isInSameTeam(Entity other) {
        return NpcRelations.regards(this, other).isFriendly();
    }

    // Vanilla forgets the attacker after 5 seconds, a grudge lasts longer. Friends are forgiven
    @Override
    public void setAttacker(@Nullable LivingEntity attacker) {
        super.setAttacker(attacker);
        if(attacker != null && getEntityWorld() instanceof ServerWorld world && !NpcRelations.regards(this, attacker).isFriendly())
            alarm.bearGrudge(attacker, world.getTime());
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
            player.sendMessage(Text.translatable("chat.type.text", getDisplayName(), NpcSpeech.line(this, player)), true);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public ItemStack getPickBlockStack() {
        return getIdentity().map(identity -> NpcItems.npcEgg(identity.npcClass())).orElse(ItemStack.EMPTY);
    }

    @Override
    protected int getExperienceToDrop(ServerWorld world) {
        return getIdentity().map(identity -> identity.npcClass().value().experience().get(random)).orElse(0);
    }

    // Only a player who is an enemy or has no faction is paid for the kill
    @Override
    protected void drop(ServerWorld world, DamageSource source) {
        if(source.getAttacker() instanceof PlayerEntity player && NpcRelations.rewards(this, player))
            super.drop(world, source);
    }

    // An axe's blow knocks a blocking shield down for its seconds, as vanilla does for a player alone
    @Override
    protected void takeShieldHit(ServerWorld world, LivingEntity attacker) {
        super.takeShieldHit(world, attacker);
        ItemStack shield = getBlockingItem();
        float seconds = attacker.getWeaponDisableBlockingForSeconds();
        if(shield != null && seconds > 0)
            shield.get(DataComponentTypes.BLOCKS_ATTACKS).applyShieldCooldown(world, this, seconds, shield);
    }

    // The class's id names its table: middle-earth:dale.peasant rolls middle-earth:entities/dale.peasant
    @Override
    protected void dropLoot(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        getIdentity().ifPresent(identity -> dropLoot(world, source, causedByPlayer,
                RegistryKey.of(RegistryKeys.LOOT_TABLE, identity.npcClass().getKey().orElseThrow().getValue().withPrefixedPath("entities/"))));
    }

    // Worn gear never drops
    @Override
    protected void dropEquipment(ServerWorld world, DamageSource source, boolean causedByPlayer) {
    }

    @Override
    public void onDeath(DamageSource source) {
        if(getVehicle() instanceof LivingEntity mount && mount.getControllingPassenger() == this)
            Mount.release(mount);
        super.onDeath(source);
    }

    // Killed or discarded
    @Override
    protected void onRemoval(ServerWorld world, RemovalReason reason) {
        super.onRemoval(world, reason);
        // A discard does not wake a sleeper, and the bed would stay taken
        if(isSleeping())
            wakeUp();
        // Only the rider takes its mount, which is tame and would otherwise stay for good. A passenger on its back leaves it
        if(reason == RemovalReason.DISCARDED && isWild() && getVehicle() instanceof MobEntity mount && mount.getControllingPassenger() == this)
            mount.discard();
    }

    // Beside the bed where there is room now, not vanilla's pick of a crate top
    @Override
    public void wakeUp() {
        BlockPos bed = getSleepingPosition().orElse(null);
        Direction facing = getSleepingDirection();
        super.wakeUp();
        if(bed != null && facing != null)
            Residents.standBeside(getEntityWorld(), bed, facing).ifPresent(stand -> setPosition(Vec3d.ofCenter(stand, getEntityWorld().getDismountHeight(stand))));
    }

    // The bed's next resident is due after the delay when this one dies, is discarded or leaves the world; unloading changes nothing
    // A dimension change reaches neither onRemoval nor death, so it is caught here
    @Override
    public void onRemove(RemovalReason reason) {
        super.onRemove(reason);
        if((reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION) && getEntityWorld() instanceof ServerWorld world)
            Residents.vacate(world, this, world.getTime() + Residents.RESPAWN_TICKS);
    }

    @Override
    public void tickRiding() {
        super.tickRiding();
        if(getControllingVehicle() instanceof PathAwareEntity mount)
            bodyYaw = mount.bodyYaw;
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

    // Two npcs that meet on a stair or ladder push each other to a stop, so walking npcs don't collide
    private boolean isPassing() {
        return getTarget() == null && !getNavigation().isIdle();
    }

    @Override
    public void pushAwayFrom(Entity entity) {
        if(!isPassing() || !(entity instanceof NpcEntity other) || !other.isPassing())
            super.pushAwayFrom(entity);
    }

    // Boats and minecarts pick up passengers with the plain call. A forced call, as Mount makes, skips this
    @Override
    protected boolean canStartRiding(Entity entity) {
        return false;
    }
}
