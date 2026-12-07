package net.sevenstars.middleearth.item.items.rings;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.features.smithing.heat.HeatSource;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;

/**
 * A piece set down from the tongs: it lies flat where it lands and is never picked up by walking over it. Tongs lift
 * it again; a bare hand on hot metal gets burnt, and a cooled piece comes up by hand. It despawns like a dropped item.
 */
public class SetDownPieceEntity extends Entity {
    private static final TrackedData<ItemStack> PIECE = DataTracker.registerData(SetDownPieceEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);
    /** A dropped item's lifetime, 5 minutes. */
    private static final int DESPAWN_AGE = 6000;
    private int age;
    // unrounded heat and time on the current heat source; server only, a reload just starts the count again
    private float heat;
    private int heatTicks;

    public SetDownPieceEntity(EntityType<?> type, World world) {
        super(type, world);
    }

    public static void setDown(World world, Vec3d at, Vec3d velocity, ItemStack piece, float yaw) {
        SetDownPieceEntity entity = new SetDownPieceEntity(EntitiesME.SET_DOWN_PIECE, world);
        entity.setPiece(piece);
        entity.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
        entity.setVelocity(velocity);
        world.spawnEntity(entity);
    }

    public ItemStack getPiece() {
        return dataTracker.get(PIECE);
    }

    private void setPiece(ItemStack piece) {
        dataTracker.set(PIECE, piece.copy());
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(PIECE, ItemStack.EMPTY);
    }

    @Override
    protected double getGravity() {
        return 0.04;
    }

    @Override
    public void tick() {
        super.tick();
        applyGravity();
        move(MovementType.SELF, getVelocity());
        double friction = isOnGround() ? 0.5 : 0.98;
        setVelocity(getVelocity().multiply(friction, isOnGround() ? 0 : 0.98, friction));
        World world = getEntityWorld();
        // heat rising off it is HeatParticles' job, client side
        if (!world.isClient() && (!heat((ServerWorld) world) || getPiece().isEmpty() || ++age >= DESPAWN_AGE)) {
            discard();
        }
    }

    /** A piece lying in or on a heat source heats slowly; false when the source burnt it away. */
    private boolean heat(ServerWorld world) {
        ItemStack piece = getPiece();
        HeatSource source = HeatSource.at(world, getBlockPos());
        if (source == null) {
            source = HeatSource.at(world, getBlockPos().down());
        }
        if (source == null || !RefineryTongsItem.heatable(piece)) {
            heatTicks = 0;
            heat = 0; // off the fire the piece's own temperature is the truth (it cools)
            if (age % 20 == 0 && RefineryTongsItem.isHot(piece)) {
                ItemStack cooler = piece.copy();
                if (net.sevenstars.middleearth.features.smithing.heat.Cooling.cool(world, cooler)) setPiece(cooler);
            }
            return true;
        }
        heatTicks++;
        heat = source.heated(Math.max(heat, RefineryTongsItem.temperature(piece)), true);
        if (HeatSource.burnsAway(heat)) {
            RefineryTongsItem.burnAway(world, getEntityPos());
            return false;
        }
        if (HeatSource.kept(heat) > RefineryTongsItem.temperature(piece)) {
            ItemStack hotter = piece.copy();
            hotter.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(HeatSource.kept(heat)));
            setPiece(hotter);
        }
        source.effects(world, getEntityPos(), heatTicks);
        return true;
    }

    @Override
    public boolean canHit() {
        return !isRemoved();
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        World world = getEntityWorld();
        ItemStack piece = getPiece();
        ItemStack inHand = player.getStackInHand(hand);
        ItemStack tongs = RefineryTongsItem.isTongs(inHand) ? inHand
            : hand == Hand.MAIN_HAND && RefineryTongsItem.isTongs(player.getOffHandStack()) ? player.getOffHandStack() : null;
        if (tongs != null) {
            if (!RefineryTongsItem.held(tongs).isEmpty()) {
                return ActionResult.PASS;
            }
            if (!RefineryTongsItem.canGrip(tongs, piece)) {
                if (!world.isClient()) {
                    RefineryTongsItem.tooWeak(player);
                }
                return ActionResult.FAIL;
            }
            if (!world.isClient()) {
                RefineryTongsItem.hold(tongs, piece.copy());
                RefineryTongsItem.wear(player, tongs);
                world.playSound(null, getBlockPos(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.PLAYERS, 0.6F, 1.3F);
                discard();
            }
            return tongs == inHand ? ActionResult.SUCCESS : RefineryTongsItem.swingOffHand(world, player);
        }
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        if (world instanceof ServerWorld server) {
            if (RefineryTongsItem.isHot(piece)) {
                RefineryTongsItem.burn(server, player);
            } else {
                player.getInventory().offerOrDrop(piece.copy());
                discard();
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected void readCustomData(ReadView view) {
        setPiece(view.read("piece", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        age = view.getInt("age", 0);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        if (!getPiece().isEmpty()) {
            view.put("piece", ItemStack.CODEC, getPiece());
        }
        view.putInt("age", age);
    }
}
