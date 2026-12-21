package net.sevenstars.middleearth.features.deepcreatures;

import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

/**
 * The fungus-stricken dead: dwarves, orcs, goblins and trolls the deep fungus took. Slow, they never flee nor open
 * doors, wear what they died in, and burst into a spore cloud (nausea, weakness) when they fall.
 */
public class FungusDeadEntity extends HostileEntity {
    private static final float GEAR_DROP = 0.04F;
    // head, chest, main hand, off hand: each picked from its list, or left bare at the empty entries
    private static final String[][] DWARF = {
        {"moria_ruined_dwarven_helmet", "dwarven_mail_coif", ""},
        {"moria_ruined_dwarven_hauberk", "moria_ruined_dwarven_hauberk", ""},
        {"khazad_steel_axe", "khazad_steel_pickaxe", "khazad_steel_pickaxe", ""},
        {"ruined_dwarven_shield", "ruined_dwarven_cross_shield", "", "", ""}};
    private static final String[][] ORC = {
        {"rusted_orcish_mail_coif", "orcish_helmet", ""},
        {"rusted_orcish_mail_coat", "rusted_orcish_mail_hauberk", "orcish_leather_chestplate"},
        {"orc_sword", "orc_axe", "crude_falchion", ""},
        {"gundabad_wooden_shield", "", "", ""}};
    private static final String[][] GOBLIN = {
        {"moria_goblin_snaga_helmet", "moria_goblin_snaga_nasal_helmet", "goblin_town_cap", ""},
        {"moria_goblin_cloth_coat", "moria_goblin_hauberk", "moria_goblin_snaga_cuirass"},
        {"moria_goblin_falchion", "moria_goblin_spear", ""},
        {"moria_goblins_buckler_shield", "", "", ""}};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    public FungusDeadEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = type == DeepCreatures.FUNGUS_TROLL ? 15 : 5;
        for (EquipmentSlot slot : SLOTS) setEquipmentDropChance(slot, GEAR_DROP);
    }

    public static DefaultAttributeContainer.Builder createAttributes(double health, double damage, double speed) {
        return HostileEntity.createHostileAttributes()
            .add(EntityAttributes.MAX_HEALTH, health)
            .add(EntityAttributes.ATTACK_DAMAGE, damage)
            .add(EntityAttributes.MOVEMENT_SPEED, speed)
            .add(EntityAttributes.FOLLOW_RANGE, 24.0)
            .add(EntityAttributes.KNOCKBACK_RESISTANCE, health > 50 ? 0.6 : 0.1);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.add(5, new WanderAroundGoal(this, 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        goalSelector.add(7, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    // the uneven pace: a brief halt, a lurch forward, then a plain stretch, on a cycle of its own per mob
    @Override
    public void setMovementSpeed(float speed) {
        int seed = getUuid().hashCode();
        int cycle = 60 + Math.floorMod(seed, 30);
        int t = Math.floorMod(age + (seed >>> 8), cycle);
        float pace = t < 10 ? 0.1F : t < 18 ? 1.35F : 1.0F;
        super.setMovementSpeed(speed * pace);
    }

    public boolean troll() {
        return getType() == DeepCreatures.FUNGUS_TROLL;
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        EntityData result = super.initialize(world, difficulty, reason, data);
        initEquipment(random, difficulty);
        return result;
    }

    @Override
    protected void initEquipment(Random random, LocalDifficulty difficulty) {
        String[][] gear = getType() == DeepCreatures.FUNGUS_DWARF ? DWARF : getType() == DeepCreatures.FUNGUS_ORC ? ORC
            : getType() == DeepCreatures.FUNGUS_GOBLIN ? GOBLIN : null;
        if (gear == null) return;
        for (int i = 0; i < SLOTS.length; i++) {
            String id = gear[i][random.nextInt(gear[i].length)];
            if (id.isEmpty()) continue;
            Item item = Registries.ITEM.get(MiddleEarth.id(id));
            if (item == Items.AIR) continue;
            ItemStack stack = new ItemStack(item);
            if (stack.isDamageable()) stack.setDamage(stack.getMaxDamage() * (5 + random.nextInt(4)) / 10);
            equipStack(SLOTS[i], stack);
        }
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (getEntityWorld() instanceof ServerWorld world) {
            AreaEffectCloudEntity cloud = new AreaEffectCloudEntity(world, getX(), getY() + 0.2, getZ());
            cloud.setRadius(troll() ? 2.5F : 1.5F);
            cloud.setRadiusGrowth(0);
            cloud.setDuration(120);
            cloud.setWaitTime(0);
            cloud.setParticleType(ParticleTypes.WARPED_SPORE);
            cloud.addEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 120));
            cloud.addEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 160));
            world.spawnEntity(cloud);
            world.playSound(null, getBlockPos(), SoundEvents.ENTITY_PUFFER_FISH_BLOW_OUT, getSoundCategory(), 1.0F, 0.5F);
        }
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        int count = random.nextInt(troll() ? 4 : 3);
        for (int i = 0; i < count; i++) {
            Item mushroom = switch (random.nextInt(4)) {
                case 0 -> Items.BROWN_MUSHROOM;
                case 1 -> Items.RED_MUSHROOM;
                case 2 -> Registries.ITEM.get(MiddleEarth.id("ghostshroom"));
                default -> Registries.ITEM.get(MiddleEarth.id("deep_firecap"));
            };
            if (mushroom != Items.AIR) dropStack(world, new ItemStack(mushroom));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_ZOMBIE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_ZOMBIE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ZOMBIE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.block.BlockState state) {
        playSound(SoundEvents.ENTITY_ZOMBIE_STEP, 0.15F, getSoundPitch());
    }

    @Override
    public float getSoundPitch() {
        return troll() ? 0.45F : 0.7F + random.nextFloat() * 0.1F;
    }
}
