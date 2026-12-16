package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcHousehold;
import net.sevenstars.middleearth.features.npcs.Refuge;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.features.npcs.NpcEntityTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

// Who lives in each tagged bed: the resident's id, or the game time the next one is due
public class Residents {
    private static final Logger LOG = LoggerFactory.getLogger("Residents");
    // Blocks from where it belongs, its home point or else its bed, past which a resident is lost
    private static final int LOST_RADIUS = 96;
    private static final double CARPET = 1 / 16.0;

    // On the bed's head half, vanilla and mod beds alike. Here so that register() creates it before any chunk or template is read:
    // an attachment of an unknown type is dropped from the block entity for good
    public static final AttachmentType<BedTag> BED_TAG = AttachmentRegistry.createPersistent(MiddleEarth.id("bed_tag"), BedTag.CODEC);

    private record Row(BlockPos bed, Either<UUID, Long> entry) {
        static final Codec<Row> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("bed").forGetter(Row::bed),
                Codec.either(Uuids.INT_STREAM_CODEC, Codec.LONG).fieldOf("entry").forGetter(Row::entry)
        ).apply(instance, Row::new));
    }

    public static final Codec<Map<BlockPos, Either<UUID, Long>>> CODEC = Row.CODEC.listOf().xmap(
            rows -> rows.stream().collect(Collectors.toUnmodifiableMap(Row::bed, Row::entry)),
            map -> map.entrySet().stream().map(row -> new Row(row.getKey(), row.getValue())).toList());
    // Replaced when written, in-place edits are not saved
    private static final AttachmentType<Map<BlockPos, Either<UUID, Long>>> RECORD = AttachmentRegistry.createPersistent(MiddleEarth.id("residents"), CODEC);

    // Not saved. A zero makes the first tick after a world load find the real earliest
    private static class Pending {
        final Set<BlockPos> queued = new LinkedHashSet<>();
        long earliest;
        // The record as this tick's writes have left it, set as the saved one once at the tick's end. Null when nothing was written
        Map<BlockPos, Either<UUID, Long>> writes;
    }

    private static final AttachmentType<Pending> PENDING = AttachmentRegistry.create(MiddleEarth.id("residents_pending"), builder -> builder.initializer(Pending::new));

    public static void register() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(Residents::load);
        ServerTickEvents.END_WORLD_TICK.register(Residents::tick);
    }

    public static Map<BlockPos, Either<UUID, Long>> record(ServerWorld world) {
        Map<BlockPos, Either<UUID, Long>> writes = world.getAttachedOrCreate(PENDING).writes;
        return writes == null ? world.getAttachedOrElse(RECORD, Map.of()) : writes;
    }

    // The first write of a tick copies the saved record; the rest of the tick's writes change that copy
    private static Map<BlockPos, Either<UUID, Long>> writes(ServerWorld world) {
        Pending pending = world.getAttachedOrCreate(PENDING);
        if(pending.writes == null)
            pending.writes = new HashMap<>(world.getAttachedOrElse(RECORD, Map.of()));
        return pending.writes;
    }

    // The chunk is still being set up and a placed template has not given the bed its tag yet, so a bed is only queued
    public static void load(BlockEntity blockEntity, ServerWorld world) {
        if(blockEntity.getCachedState().getBlock() instanceof BedBlock)
            world.getAttachedOrCreate(PENDING).queued.add(blockEntity.getPos());
    }

    // Read by the test that an overdue bed in an unloaded chunk does not keep the tick walking
    public static long earliest(ServerWorld world) {
        return world.getAttachedOrCreate(PENDING).earliest;
    }

    public static void set(ServerWorld world, BlockPos bed, Either<UUID, Long> entry) {
        writes(world).put(bed, entry);
        Pending pending = world.getAttachedOrCreate(PENDING);
        entry.ifRight(due -> pending.earliest = Math.min(pending.earliest, due));
    }

    // The slot is free for the next one at that game time, if this resident holds it: it died, left the world or gave the slot up
    public static void vacate(ServerWorld world, NpcEntity npc, long due) {
        npc.household().bed().filter(bed -> holds(world, bed, npc)).ifPresent(bed -> set(world, bed, Either.right(due)));
    }

    private static boolean holds(ServerWorld world, BlockPos bed, NpcEntity npc) {
        Either<UUID, Long> entry = record(world).get(bed);
        return entry != null && entry.left().filter(npc.getUuid()::equals).isPresent();
    }

    // Once a second while it ticks. A resident leaves when its slot is another's or it is carried past the lost radius from where it belongs
    // and outside its site's ring. A bed that is broken or replaced is not a way of leaving
    public static void check(ServerWorld world, NpcEntity npc) {
        if(!npc.isResident())
            return;
        BlockPos bed = npc.household().bed().get();
        if(!holds(world, bed, npc)) {
            npc.leave();
            return;
        }
        BlockPos anchor = npc.hasPositionTarget() ? npc.getPositionTarget() : bed;
        if(!npc.getBlockPos().isWithinDistance(anchor, LOST_RADIUS) && npc.household().refuge().filter(refuge -> refuge.within(npc)).isEmpty()) {
            vacate(world, npc, world.getTime() + npc.household().respawnDelay());
            npc.leave();
        }
    }

    // Still a tagged bed. One in a chunk that is not loaded cannot be asked, and counts as one
    public static boolean tagged(World world, BlockPos bed) {
        if(!world.isPosLoaded(bed))
            return true;
        BlockEntity blockEntity = world.getBlockEntity(bed);
        return blockEntity != null && blockEntity.hasAttached(BED_TAG);
    }

    private static void tick(ServerWorld world) {
        Pending pending = world.getAttachedOrCreate(PENDING);
        long now = world.getTime();
        if(now >= pending.earliest) {
            pending.earliest = Long.MAX_VALUE;
            // A due bed that is not loaded waits for its load event
            record(world).forEach((bed, entry) -> entry.ifRight(due -> {
                if(due > now)
                    pending.earliest = Math.min(pending.earliest, due);
                else if(world.isPosLoaded(bed))
                    pending.queued.add(bed);
            }));
        }
        for(BlockPos bed : List.copyOf(pending.queued)) {
            if(!world.isPosLoaded(bed))
                continue;
            pending.queued.remove(bed);
            Either<UUID, Long> entry = record(world).get(bed);
            BlockEntity blockEntity = world.getBlockEntity(bed);
            BedTag tag = blockEntity == null ? null : blockEntity.getAttached(BED_TAG);
            if(tag != null && (entry == null || entry.right().filter(due -> due <= now).isPresent()))
                settle(world, bed, tag);
            // A resident outlives its bed, and its death makes the entry due
            else if(tag == null && entry != null && entry.right().isPresent())
                forget(world, bed);
        }
        if(pending.writes != null) {
            world.setAttached(RECORD, pending.writes);
            pending.writes = null;
        }
    }

    // Nobody is due for a bed that is gone or no longer tagged
    // The bed lost its tag, so its resident goes: at once when it is loaded, otherwise it no longer holds the bed and leaves at its next check
    public static void release(ServerWorld world, BlockPos bed) {
        Either<UUID, Long> entry = record(world).get(bed);
        forget(world, bed);
        if(entry != null)
            entry.ifLeft(resident -> {
                if(world.getEntity(resident) instanceof NpcEntity npc)
                    npc.discard();
            });
    }

    private static void forget(ServerWorld world, BlockPos bed) {
        writes(world).remove(bed);
    }

    private static void settle(ServerWorld world, BlockPos bed, BedTag tag) {
        DynamicRegistryManager registries = world.getRegistryManager();
        Place place = registries.getOrThrow(DynamicRegistriesME.PLACE).get(tag.place());
        Nest nest = place == null ? null : place.nests().get(tag.word());
        Optional<RegistryEntry.Reference<NpcClass>> npcClass = nest == null ? Optional.empty()
                : registries.getOrThrow(DynamicRegistriesME.NPC_CLASS).getOptional(tag.npcClass().orElseGet(() -> nest.entries().get(world.random)));
        Optional<RegistryEntry<NpcJob>> job = tag.job().flatMap(registries.getOrThrow(DynamicRegistriesME.NPC_JOB)::getOptional);
        if(npcClass.isEmpty() || job.isEmpty() && tag.job().isPresent()) {
            LOG.warn("Bed {} names something the data does not have: {}", bed.toShortString(), tag);
            return;
        }
        // Beside the bed, as a waking sleeper: half the shipped beds have no headroom above them
        Direction facing = world.getBlockState(bed).get(BedBlock.FACING);
        BlockPos stand = standBeside(world, bed, facing).orElseGet(() -> BedBlock.findWakeUpPosition(NpcEntityTypes.NPC, world, bed, facing, 0).map(BlockPos::ofFloored).orElse(bed.up()));
        // Asked of vanilla once, never per tick
        StructureStart start = world.getStructureAccessor().getStructureContaining(bed, entry -> true);
        Optional<Refuge> refuge = start.hasChildren() ? Optional.of(Refuge.of(start, registries.getOrThrow(RegistryKeys.STRUCTURE))) : Optional.empty();
        NpcHousehold household = new NpcHousehold(Optional.of(bed), tag.links(bed, facing), refuge, nest.respawnDelay(), tag.watch());
        NpcEntity npc = NpcEntity.spawn(world, npcClass.get(), job, household, stand);
        if(npc == null)
            return;
        LOG.debug("Resident {} at bed {}, refuge {}", npcClass.get().registryKey().getValue(), bed.toShortString(), refuge);
        set(world, bed, Either.left(npc.getUuid()));
    }

    // Vanilla wakes sleepers on top of crates. Take the first free floor beside the bed, and a closed-in one only if there is nothing else
    public static Optional<BlockPos> standBeside(World world, BlockPos bed, Direction facing) {
        BlockPos nook = null;
        for(BlockPos half : new BlockPos[]{bed, bed.offset(facing.getOpposite())}) {
            for(Direction side : Direction.Type.HORIZONTAL) {
                BlockPos pos = half.offset(side);
                if(!isFreeFloor(world, pos))
                    continue;
                if(Direction.Type.HORIZONTAL.stream().anyMatch(next -> isFreeFloor(world, pos.offset(next))))
                    return Optional.of(pos);
                if(nook == null)
                    nook = pos;
            }
        }
        return Optional.ofNullable(nook);
    }

    private static boolean isFreeFloor(World world, BlockPos pos) {
        VoxelShape own = world.getBlockState(pos).getCollisionShape(world, pos);
        return (own.isEmpty() || own.getMax(Direction.Axis.Y) <= CARPET) && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }
}
