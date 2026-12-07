package net.sevenstars.middleearth.features.smithing.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.entity.player.PlayerEntity;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleVesselBlockEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;

/**
 * Locking Crucible Tongs: they lift a crucible out of a Foundry with all it holds and set one in (CrucibleClicks), pick
 * up a Crucible standing on the ground with what it holds, and set one down. Held on a Casting Bench or a standing
 * Crucible (PourTarget) with molten metal,
 * a click starts a {@link CruciblePour} from the nearest free side (PourStance), which runs on by itself while the smith
 * is held still. What they carry is their CrucibleLoad component.
 */
public class CrucibleTongsItem extends Item {
    // the load changing mid-carry (the pour landing, heat) must not replay the equip dip
    @Override
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, net.minecraft.util.Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".crucible.";
    private static final double SLOW = 0.3;
    private static final Identifier POUR_LOCK = MiddleEarth.id("pour_lock");

    public CrucibleTongsItem(Settings settings) {
        super(settings);
    }

    public static boolean isCrucibleTongs(ItemStack stack) {
        return stack.getItem() instanceof CrucibleTongsItem;
    }

    public static @Nullable CrucibleLoad load(ItemStack tongs) {
        return tongs.get(DataComponentTypesME.CRUCIBLE_LOAD);
    }

    public static void hold(ItemStack tongs, @Nullable CrucibleLoad load) {
        tongs.remove(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (load == null) {
            tongs.remove(DataComponentTypesME.CRUCIBLE_LOAD);
            return;
        }
        tongs.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, carrySlow(load));
        tongs.set(DataComponentTypesME.CRUCIBLE_LOAD, load);
    }

    /** Main-hand slowness by fill, 30 % at a full pot; null when empty. */
    public static @Nullable AttributeModifiersComponent carrySlow(CrucibleLoad load) {
        if (load.fill() <= 0) return null;
        return AttributeModifiersComponent.builder().add(EntityAttributes.MOVEMENT_SPEED,
            new EntityAttributeModifier(MiddleEarth.id("crucible_carry"), -SLOW * load.fill(), EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            AttributeModifierSlot.MAINHAND).build();
    }

    /** Tongs holding a crucible, or a Crucible item with contents. */
    public static boolean carryingLoad(ItemStack stack) {
        CrucibleLoad load = stack.get(DataComponentTypesME.CRUCIBLE_LOAD);
        return load != null && (isCrucibleTongs(stack) || !load.isEmpty());
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        ItemStack tongs = context.getStack();
        PlayerEntity player = context.getPlayer();
        CrucibleLoad held = load(tongs);
        if (held != null && held.storage() > 0 && PourTarget.accepts(world, pos) && player != null) {
            Text refused = PourTarget.refusal(world, pos, held);
            if (refused != null) {
                if (!world.isClient()) player.sendMessage(refused, true);
                return ActionResult.FAIL;
            }
            if (tongs.contains(DataComponentTypesME.CRUCIBLE_POUR)) return ActionResult.CONSUME;
            if (!world.isClient()) {
                Direction side = PourStance.side(world, player, pos, PourTarget.land(world, pos));
                if (side == null) {
                    player.sendMessage(Text.translatable(LANG + "no_room"), true);
                    return ActionResult.FAIL;
                }
                tongs.set(DataComponentTypesME.CRUCIBLE_POUR, new CruciblePour(pos.toImmutable(), world.getTime(), side));
                lock(player, true);
            }
            return ActionResult.CONSUME;
        }
        if (held == null) {
            if (!world.getBlockState(pos).isOf(SmithingBlocks.CRUCIBLE)) return ActionResult.PASS;
            if (!world.isClient()) {
                CrucibleLoad got = world.getBlockEntity(pos) instanceof CrucibleVesselBlockEntity vessel ? vessel.load() : CrucibleLoad.EMPTY;
                world.removeBlock(pos, false);
                hold(tongs, got);
                world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.8F, 1.1F);
            }
            return ActionResult.SUCCESS;
        }
        ItemStack crucible = new ItemStack(SmithingItems.CRUCIBLE);
        if (!held.isEmpty()) crucible.set(DataComponentTypesME.CRUCIBLE_LOAD, held);
        BlockHitResult hit = new BlockHitResult(context.getHitPos(), context.getSide(), pos, context.hitsInsideBlock());
        ItemPlacementContext place = new ItemPlacementContext(world, player, context.getHand(), crucible, hit);
        ActionResult result = ((BlockItem) SmithingItems.CRUCIBLE).place(place);
        if (result.isAccepted()) hold(tongs, null);
        return result;
    }

    /** Clears a pour lock left on a player whose main hand no longer runs a pour (tongs dropped, swapped or stored). */
    public static void registerLock() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (PlayerEntity player : world.getPlayers()) {
                EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
                if (speed != null && speed.hasModifier(POUR_LOCK) && !player.getMainHandStack().contains(DataComponentTypesME.CRUCIBLE_POUR)) {
                    lock(player, false);
                }
            }
        });
    }

    // the smith stands still through a pour, as in an anvil grip
    private static void lock(PlayerEntity player, boolean on) {
        for (var attribute : java.util.List.of(EntityAttributes.MOVEMENT_SPEED, EntityAttributes.JUMP_STRENGTH)) {
            EntityAttributeInstance instance = player.getAttributeInstance(attribute);
            if (instance == null) continue;
            instance.removeModifier(POUR_LOCK);
            if (on) instance.addTemporaryModifier(new EntityAttributeModifier(POUR_LOCK, -1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    // runs a pour begun by a click: the metal lands as the stream starts, sparks and smoke while it runs; a pour whose
    // tongs leave the main hand, or whose bench refuses it, stops
    @Override
    public void inventoryTick(ItemStack stack, ServerWorld world, Entity entity, @Nullable EquipmentSlot slot) {
        CruciblePour pour = stack.get(DataComponentTypesME.CRUCIBLE_POUR);
        if (pour == null) return;
        long age = world.getTime() - pour.start();
        if (!(entity instanceof PlayerEntity player) || player.getMainHandStack() != stack || age < 0 || age >= CruciblePour.TICKS) {
            stack.remove(DataComponentTypesME.CRUCIBLE_POUR);
            return;
        }
        BlockPos bench = pour.bench();
        if (age == CruciblePour.POUR_AT) {
            CrucibleLoad held = load(stack);
            CrucibleLoad after = held == null || !PourTarget.accepts(world, bench) ? held : PourTarget.pour(world, player, bench, held);
            if (after == held) {
                stack.remove(DataComponentTypesME.CRUCIBLE_POUR);
                return;
            }
            hold(stack, after);
        }
        if (!CruciblePour.streaming(age)) return;
        var at = PourTarget.land(world, bench);
        if (age % 2 == 0) {
            for (int i = 0; i < 2; i++) {
                double a = world.random.nextDouble() * Math.PI * 2, out = 0.03 + world.random.nextDouble() * 0.04;
                world.spawnParticles(spark(), at.x, at.y + 0.02, at.z, 0, Math.cos(a) * out, 0.06 + world.random.nextDouble() * 0.05, Math.sin(a) * out, 1);
            }
        }
        if (age % 8 != 0) return;
        world.spawnParticles(ParticleTypes.SMOKE, at.x, at.y + 0.3, at.z, 2, 0.1, 0.05, 0.1, 0.01);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_LAVA_POP, SoundCategory.BLOCKS, 0.4F, 1.1F);
    }

    // the refinery's molten spark where the mod has it, else vanilla lava
    private static ParticleEffect spark() {
        return Registries.PARTICLE_TYPE.get(MiddleEarth.id("molten_spark")) instanceof SimpleParticleType spark ? spark : ParticleTypes.LAVA;
    }
}
