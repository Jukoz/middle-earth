package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.AbstractDonkeyEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.utils.PlayerUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// Shire pony: a horse in every way but size. Takes a saddle and a donkey's chest, never armour, and breeds only
// with other ponies. Only Hobbits and Dwarves fit in the saddle; anyone may lead, feed, load or breed one, and
// enough feeding tames it, so those too big to ride can still keep one.
public class ShirePonyEntity extends AbstractDonkeyEntity {
    public static final int BAY = 0, CHESTNUT = 1, GREY = 2, BLACK = 3, DUN = 4, BAY_BLAZE = 5, COATS = 6;
    private static final int[] COAT_WEIGHTS = {30, 25, 15, 10, 12, 8};
    private static final TrackedData<Integer> COAT = DataTracker.registerData(ShirePonyEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final List<RaceType> RIDERS = List.of(RaceType.HOBBIT, RaceType.DWARF);
    public static final String TOO_BIG ="message." + MiddleEarth.MOD_ID + ".shire_pony.too_big";

    // pony ranges: [min, max] of health, movement speed and jump strength (1.2 to 1.6 blocks)
    private static final double MIN_HEALTH = 22, MAX_HEALTH = 30, MIN_SPEED = 0.15, MAX_SPEED = 0.24, MIN_JUMP = 0.42, MAX_JUMP = 0.5;

    public ShirePonyEntity(EntityType<? extends AbstractDonkeyEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createPonyAttributes() {
        return createAbstractDonkeyAttributes()
            .add(EntityAttributes.MAX_HEALTH, 26.0)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.2)
            .add(EntityAttributes.JUMP_STRENGTH, 0.46);
    }

    /** Hobbits and Dwarves fit; creative players pass, as on the other race-bound mounts. */
    public static boolean fitsRider(PlayerEntity player) {
        return PlayerUtil.isOfRace(player, RIDERS) || player.isCreative();
    }

    @Override
    protected void initAttributes(Random random) {
        getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(MathHelper.nextBetween(random, (float) MIN_HEALTH, (float) MAX_HEALTH));
        getAttributeInstance(EntityAttributes.MOVEMENT_SPEED).setBaseValue(MathHelper.nextBetween(random, (float) MIN_SPEED, (float) MAX_SPEED));
        getAttributeInstance(EntityAttributes.JUMP_STRENGTH).setBaseValue(MathHelper.nextBetween(random, (float) MIN_JUMP, (float) MAX_JUMP));
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        setCoat(randomCoat(getRandom()));
        EntityData result = super.initialize(world, difficulty, reason, data);
        setHealth(getMaxHealth());
        return result;
    }

    private static int randomCoat(Random random) {
        int roll = random.nextInt(100);
        for (int coat = 0; coat < COATS; coat++)
            if ((roll -= COAT_WEIGHTS[coat]) < 0) return coat;
        return BAY;
    }

    /** Hobbit and Dwarf characters ride too; every other people is too big, whatever its class. */
    public static boolean fitsRider(NpcEntity npc) {
        NpcClass npcClass = npc.getNpcClass();
        if (npcClass == null) return false;
        Identifier race = npcClass.getRace();
        return RaceRegistry.HOBBIT.getValue().equals(race) || RaceRegistry.DWARF.getValue().equals(race);
    }

    // the server alone decides who fits, so a refused rider never mounts on any client either.
    // Only fitting players and characters ever ride; no other creature is carried.
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (!getEntityWorld().isClient()) {
            boolean fits = passenger instanceof PlayerEntity player ? fitsRider(player)
                : passenger instanceof NpcEntity npc && fitsRider(npc);
            if (!fits) return false;
        }
        return super.canAddPassenger(passenger);
    }

    @Override
    protected void putPlayerOnBack(PlayerEntity player) {
        if (!getEntityWorld().isClient() && !fitsRider(player)) {
            player.sendMessage(Text.translatable(TOO_BIG), true);
            return;
        }
        super.putPlayerOnBack(player);
    }

    // feeding builds trust as it does in a horse; once it is full the pony takes the feeder as its owner
    @Override
    protected boolean receiveFood(PlayerEntity player, ItemStack item) {
        boolean ate = super.receiveFood(player, item);
        if (ate && !getEntityWorld().isClient() && !isTame() && getTemper() >= getMaxTemper()) bondWithPlayer(player);
        return ate;
    }

    // sure-footed: soul sand, honey and the like slow it far less than other mounts
    @Override
    protected float getVelocityMultiplier() {
        return Math.max(super.getVelocityMultiplier(), 0.8F);
    }

    @Override
    public boolean canBreedWith(AnimalEntity other) {
        return other != this && other instanceof ShirePonyEntity pony && canBreed() && pony.canBreed();
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity mate) {
        ShirePonyEntity foal = ShirePonies.SHIRE_PONY.create(world, SpawnReason.BREEDING);
        if (foal == null || !(mate instanceof ShirePonyEntity other)) return foal;
        int roll = random.nextInt(10);
        foal.setCoat(roll < 9 ? (roll % 2 == 0 ? getCoat() : other.getCoat()) : randomCoat(random));
        setChildAttributes(mate, foal);
        return foal;
    }

    @Override
    protected void setChildAttributes(PassiveEntity other, AbstractHorseEntity child) {
        inherit(other, child, EntityAttributes.MAX_HEALTH, MIN_HEALTH, MAX_HEALTH);
        inherit(other, child, EntityAttributes.MOVEMENT_SPEED, MIN_SPEED, MAX_SPEED);
        inherit(other, child, EntityAttributes.JUMP_STRENGTH, MIN_JUMP, MAX_JUMP);
    }

    // the vanilla horse rule on the pony's own ranges: the parents' mean, spread by their difference, folded back inside
    private void inherit(PassiveEntity other, AbstractHorseEntity child, RegistryEntry<EntityAttribute> attribute, double min, double max) {
        double a = MathHelper.clamp(getAttributeBaseValue(attribute), min, max);
        double b = MathHelper.clamp(other.getAttributeBaseValue(attribute), min, max);
        double spread = Math.abs(a - b) + 0.3 * (max - min);
        double value = (a + b) / 2 + spread * ((random.nextDouble() + random.nextDouble() + random.nextDouble()) / 3 - 0.5);
        if (value > max) value = 2 * max - value;
        else if (value < min) value = 2 * min - value;
        child.getAttributeInstance(attribute).setBaseValue(value);
    }

    public int getCoat() {
        return Math.floorMod(dataTracker.get(COAT), COATS);
    }

    public void setCoat(int coat) {
        dataTracker.set(COAT, Math.floorMod(coat, COATS));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(COAT, BAY);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("Coat", getCoat());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        setCoat(view.getInt("Coat", BAY));
    }

    // horse voices a little higher
    @Override
    public float getSoundPitch() {
        return super.getSoundPitch() * 1.15F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_HORSE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_HORSE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_HORSE_DEATH;
    }

    @Override
    protected SoundEvent getEatSound() {
        return SoundEvents.ENTITY_HORSE_EAT;
    }

    @Nullable
    @Override
    protected SoundEvent getAngrySound() {
        return SoundEvents.ENTITY_HORSE_ANGRY;
    }
}
