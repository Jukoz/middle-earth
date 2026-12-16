package net.sevenstars.middleearth.features.npcs;

import net.minecraft.block.BlockState;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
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
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.ai.OpenGoal;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.Mount;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.features.npcs.pathing.NpcMoveControl;
import net.sevenstars.middleearth.features.npcs.pathing.NpcNavigation;
import net.sevenstars.middleearth.features.npcs.pathing.Openable;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NpcEntity extends PathAwareEntity {
    private static final TrackedData<Optional<NpcIdentity>> IDENTITY = DataTracker.registerData(NpcEntity.class, NpcTrackedData.NPC_IDENTITY);
    private static final TrackedData<Optional<NpcTextureData>> TEXTURES = DataTracker.registerData(NpcEntity.class, NpcTrackedData.NPC_TEXTURE_DATA);
    private static final String IDENTITY_KEY = "Identity";
    private static final String TEXTURES_KEY = "Textures";
    private static final String WILD_HOME_KEY = "WildHome";

    // Tall races stay narrow enough for ladders and doors
    private static final float MAXIMUM_WIDTH = 0.6f;
    // Blocks a stroll's search may cover: half the navigation's, since a way longer than this is a detour to another floor
    private static final int STROLL_LENGTH = 32;

    private final NpcParty party = new NpcParty();
    // Where it was born wild, null for an NPC from an egg, a summon or a household
    private @Nullable BlockPos wildHome;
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
        // Out of fire and the like. Nobody runs from a blow by this goal
        goalSelector.add(1, new EscapeDangerGoal(this, 1.25, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
        goalSelector.add(4, new OpenGoal(this));
        goalSelector.add(7, new WanderAroundFarGoal(this, 0.6) {
            // Vanilla checks the range and then lifts a spot inside a wall to the top of it, onto the floor above
            @Override
            protected Vec3d getWanderTarget() {
                Vec3d target = super.getWanderTarget();
                return target == null || isInPositionTargetRange(BlockPos.ofFloored(target)) ? target : null;
            }

            // Vanilla walks a path that stops short as far as it goes, which climbs a ladder toward a cell it cannot reach and slides back
            @Override
            public void start() {
                Path path = getNavigation().findPathTo(BlockPos.ofFloored(targetX, targetY, targetZ), 1, STROLL_LENGTH);
                if(path != null && path.reachesTarget())
                    getNavigation().startMovingAlong(path, speed);
            }
        });
        goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        goalSelector.add(8, new LookAroundGoal(this));
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.FOLLOW_RANGE, 32.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 1.0)
                // Lifts the swim push over vanilla's 0.003 velocity floor, to a villager's swim speed
                .add(EntityAttributes.WATER_MOVEMENT_EFFICIENCY, 0.25);
    }

    public static @Nullable NpcEntity spawn(ServerWorld world, RegistryEntry<NpcClass> npcClass, BlockPos pos) {
        return npcClass.value().entityType().spawn(world, npc -> npc.setUp(npcClass, Optional.empty(), true), pos, SpawnReason.EVENT, true, false);
    }

    // Anchored where it was born, or at the anchor of the leader it comes with, whose party it joins. Both are set before setUp, which spawns the mount and its passengers
    public static @Nullable NpcEntity spawnWild(ServerWorld world, RegistryEntry<NpcClass> npcClass, BlockPos pos, @Nullable NpcEntity leader) {
        return npcClass.value().entityType().spawn(world, npc -> {
            npc.wildHome = leader == null ? pos : leader.wildHome;
            if(leader != null)
                npc.party.follow(leader);
            npc.setUp(npcClass, Optional.empty(), true);
        }, pos, SpawnReason.EVENT, true, false);
    }

    public NpcParty party() {
        return party;
    }

    public boolean isWild() {
        return wildHome != null;
    }

    public @Nullable BlockPos wildHome() {
        return wildHome;
    }

    public Optional<NpcIdentity> getIdentity() {
        return dataTracker.get(IDENTITY);
    }

    public Optional<NpcTextureData> getTextures() {
        return dataTracker.get(TEXTURES);
    }

    public void setUp(RegistryEntry<NpcClass> entry, Optional<RegistryEntry<NpcJob>> job, boolean mounted) {
        ServerWorld world = (ServerWorld) getEntityWorld();
        DynamicRegistryManager registries = world.getRegistryManager();
        NpcClass npcClass = entry.value();
        TexturePresetDataPool textures = registries.getOrThrow(DynamicRegistriesME.TEXTURE_PRESETS).getOrThrow(npcClass.texture()).value();
        EntityCategories category = textures.randomCategory(random);
        dataTracker.set(IDENTITY, Optional.of(new NpcIdentity(entry, category, job)));
        dataTracker.set(TEXTURES, Optional.of(NpcTextureData.roll(textures.roll(category, random), random)));

        List<AttributeRoll> rolls = new ArrayList<>(getRace().npcAttributes(category));
        rolls.addAll(npcClass.attributes());
        AttributeRoll.apply(rolls, this);

        Gear gear = npcClass.gear().get(random);
        if(job.isPresent())
            gear = gear.replacedBy(job.get().value().gear());
        gear.equip(this);
        setHealth(getMaxHealth());
        if(mounted)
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
        if(wildHome != null)
            view.put(WILD_HOME_KEY, BlockPos.CODEC, wildHome);
        party.write(view);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        // One of another race, from a summon or an edit, is dropped and rolled again
        view.read(IDENTITY_KEY, NpcIdentity.CODEC).filter(identity -> isOfRace(identity.npcClass())).ifPresent(identity -> dataTracker.set(IDENTITY, Optional.of(identity)));
        view.read(TEXTURES_KEY, NpcTextureData.CODEC).ifPresent(textures -> dataTracker.set(TEXTURES, Optional.of(textures)));
        wildHome = view.read(WILD_HOME_KEY, BlockPos.CODEC).orElse(null);
        party.read(view);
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

    // Vanilla lets an open trapdoor over a vanilla ladder be climbed; this also takes the mod's ladders
    @Override
    public boolean isClimbing() {
        BlockState state = getBlockStateAtPos();
        return super.isClimbing() || Openable.of(state, getEntityWorld().getBlockState(getBlockPos().down())) == Openable.HATCH && state.get(Properties.OPEN);
    }

    // A bare summon has no class yet
    @Override
    public void tick() {
        super.tick();
        if(getIdentity().isEmpty() && getEntityWorld() instanceof ServerWorld)
            setUp(randomClass(), Optional.empty(), true);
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

    @Override
    public ItemStack getPickBlockStack() {
        return getIdentity().map(identity -> NpcItems.npcEgg(identity.npcClass())).orElse(ItemStack.EMPTY);
    }

    @Override
    protected int getExperienceToDrop(ServerWorld world) {
        return getIdentity().map(identity -> identity.npcClass().value().experience().get(random)).orElse(0);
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
        // Only the rider takes its mount, which is tame and would otherwise stay for good. A passenger on its back leaves it
        if(reason == RemovalReason.DISCARDED && isWild() && getVehicle() instanceof MobEntity mount && mount.getControllingPassenger() == this)
            mount.discard();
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

    // The one despawn rule: only a wild NPC goes, as a wild mob does. Vanilla's, which keeps anything riding, would keep a wild rider for good and let an egg NPC walk off the world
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

    // Boats and minecarts pick up passengers with the plain call. A forced call, as Mount makes, skips this
    @Override
    protected boolean canStartRiding(Entity entity) {
        return false;
    }
}
