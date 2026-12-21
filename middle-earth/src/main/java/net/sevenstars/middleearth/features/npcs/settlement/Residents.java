package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.SharedConstants;
import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Uuids;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcHousehold;
import net.sevenstars.middleearth.features.npcs.Refuge;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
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
    // Every npc type's width
    private static final double BODY = 0.6;
    // Three days
    public static final int RESPAWN_TICKS = SharedConstants.TICKS_PER_IN_GAME_DAY * 3;

    // On the bed's head half. Made here, before any chunk or template is read: an attachment of an unknown type is dropped for good
    public static final AttachmentType<BedTag> BED_TAG = AttachmentRegistry.createPersistent(MiddleEarth.id("bed_tag"), BedTag.CODEC);

    private record Row(BlockPos bed, Either<UUID, Long> entry) {
        static final Codec<Row> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("bed").forGetter(Row::bed),
                Codec.either(Uuids.INT_STREAM_CODEC, Codec.LONG).fieldOf("entry").forGetter(Row::entry)
        ).apply(instance, Row::new));
    }

    public static final Codec<Map<BlockPos, Either<UUID, Long>>> CODEC = Row.CODEC.listOf().xmap(
            rows -> rows.stream().collect(Collectors.toMap(Row::bed, Row::entry, (first, second) -> second, HashMap::new)),
            map -> map.entrySet().stream().map(row -> new Row(row.getKey(), row.getValue())).toList());
    private static final AttachmentType<Map<BlockPos, Either<UUID, Long>>> RECORD = AttachmentRegistry.create(MiddleEarth.id("residents"), builder -> builder.persistent(CODEC).initializer(HashMap::new));

    // Beds to look at, not saved
    private static final AttachmentType<Set<BlockPos>> PENDING = AttachmentRegistry.create(MiddleEarth.id("residents_pending"), builder -> builder.initializer(LinkedHashSet::new));

    public static void register() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(Residents::load);
        ServerTickEvents.END_WORLD_TICK.register(Residents::tick);
    }

    public static Map<BlockPos, Either<UUID, Long>> record(ServerWorld world) {
        return world.getAttachedOrCreate(RECORD);
    }

    // The chunk is still being set up and a placed template has not given the bed its tag yet, so a bed is only queued
    public static void load(BlockEntity blockEntity, ServerWorld world) {
        if(blockEntity.getCachedState().getBlock() instanceof BedBlock)
            world.getAttachedOrCreate(PENDING).add(blockEntity.getPos());
    }

    public static void set(ServerWorld world, BlockPos bed, Either<UUID, Long> entry) {
        record(world).put(bed, entry);
    }

    // The slot is free for the next one at that game time, if this resident holds it: it died, left the world or gave the slot up
    public static void vacate(ServerWorld world, NpcEntity npc, long due) {
        npc.household().bed().filter(bed -> holds(world, bed, npc)).ifPresent(bed -> set(world, bed, Either.right(due)));
    }

    private static boolean holds(ServerWorld world, BlockPos bed, NpcEntity npc) {
        Either<UUID, Long> entry = record(world).get(bed);
        return entry != null && entry.left().filter(npc.getUuid()::equals).isPresent();
    }

    // Once a second while it ticks. A resident leaves when its slot is another's, or when carried past the lost radius from where
    // it belongs and outside its site's ring. A broken or replaced bed is not a way of leaving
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
            vacate(world, npc, world.getTime() + RESPAWN_TICKS);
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
        Set<BlockPos> queued = world.getAttachedOrCreate(PENDING);
        long now = world.getTime();
        // A due bed that is not loaded waits for its load event
        if(now % 20 == 0)
            record(world).forEach((bed, entry) -> entry.ifRight(due -> {
                if(due <= now && world.isPosLoaded(bed))
                    queued.add(bed);
            }));
        for(BlockPos bed : List.copyOf(queued)) {
            if(!world.isPosLoaded(bed))
                continue;
            queued.remove(bed);
            Either<UUID, Long> entry = record(world).get(bed);
            BlockEntity blockEntity = world.getBlockEntity(bed);
            BedTag tag = blockEntity == null ? null : blockEntity.getAttached(BED_TAG);
            if(tag != null && (entry == null || entry.right().filter(due -> due <= now).isPresent()))
                settle(world, bed, tag);
            // A resident outlives its bed, and its death makes the entry due
            else if(tag == null && entry != null && entry.right().isPresent())
                forget(world, bed);
        }
    }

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

    // Nobody is due for a bed that is gone or no longer tagged
    private static void forget(ServerWorld world, BlockPos bed) {
        record(world).remove(bed);
    }

    private static void settle(ServerWorld world, BlockPos bed, BedTag tag) {
        DynamicRegistryManager registries = world.getRegistryManager();
        Optional<String> unusable = BedTags.unusable(registries, tag);
        if(unusable.isPresent()) {
            LOG.warn("Bed {} names something the data does not have: {}", bed.toShortString(), unusable.get());
            forget(world, bed);
            return;
        }
        WeightedPool<RegistryKey<NpcClass>> nest = BedTags.nest(registries, tag).orElseThrow();
        RegistryEntry.Reference<NpcClass> npcClass = registries.getOrThrow(DynamicRegistriesME.NPC_CLASS).getOrThrow(tag.npcClass().orElseGet(() -> nest.get(world.random)));
        Optional<RegistryEntry<NpcJob>> job = BedTags.job(registries, tag);
        // Beside the bed, as a waking sleeper: half the shipped beds have no headroom above them
        Direction facing = world.getBlockState(bed).get(BedBlock.FACING);
        BlockPos stand = standBeside(world, bed, facing).orElseGet(() -> BedBlock.findWakeUpPosition(npcClass.value().entityType(), world, bed, facing, 0).map(BlockPos::ofFloored).orElse(bed.up()));
        // Asked of vanilla once, never per tick
        StructureStart start = world.getStructureAccessor().getStructureContaining(bed, entry -> true);
        Optional<Refuge> refuge = start.hasChildren() ? Optional.of(Refuge.of(start, registries.getOrThrow(RegistryKeys.STRUCTURE))) : Optional.empty();
        NpcHousehold household = new NpcHousehold(Optional.of(bed), tag.links(bed, facing), refuge, tag.watch());
        NpcEntity npc = NpcEntity.spawn(world, npcClass, job, household, stand);
        if(npc == null) {
            set(world, bed, Either.right(world.getTime()));
            return;
        }
        LOG.debug("Resident {} at bed {}, refuge {}", npcClass.registryKey().getValue(), bed.toShortString(), refuge);
        set(world, bed, Either.left(npc.getUuid()));
    }

    // Vanilla wakes sleepers on top of crates or behind a wall. Take the first free floor beside the bed, or below it for an upper bunk, and a closed-in one only if there is nothing else
    // Past the foot too when the bed is walled in: an upright trapdoor is a footboard, with room in its cell to stand
    public static Optional<BlockPos> standBeside(World world, BlockPos bed, Direction facing) {
        BlockPos nook = null;
        BlockPos foot = bed.offset(facing.getOpposite());
        for(BlockPos half : new BlockPos[]{bed, foot, bed.down(), foot.down()}) {
            for(Direction side : Direction.Type.HORIZONTAL) {
                BlockPos pos = half.offset(side);
                if(!isFreeFloor(world, pos, false))
                    continue;
                if(Direction.Type.HORIZONTAL.stream().anyMatch(next -> isFreeFloor(world, pos.offset(next), false)))
                    return Optional.of(pos);
                if(nook == null)
                    nook = pos;
            }
        }
        BlockPos pastFoot = foot.offset(facing.getOpposite());
        if(nook != null || isFreeFloor(world, pastFoot, true))
            return Optional.of(nook != null ? nook : pastFoot);
        // A bed sunk in the floor has that floor a cell up, round the open space over it or over the step down to its foot. On the bed the tallest orc has its head in a lean-to's thatch and cannot walk off
        for(BlockPos over : new BlockPos[]{bed.up(), foot.up(), pastFoot.up()}) {
            if(!world.getBlockState(over).getCollisionShape(world, over).isEmpty())
                continue;
            for(Direction side : Direction.Type.HORIZONTAL)
                if(isFreeFloor(world, over.offset(side), false))
                    return Optional.of(over.offset(side));
        }
        return Optional.empty();
    }

    // Feet on the floor or a carpet: a footboard's cell has a full-height shape vanilla would stand on top of
    public static Vec3d standAt(World world, BlockPos stand) {
        double top = world.getBlockState(stand).getCollisionShape(world, stand).getMax(Direction.Axis.Y);
        return Vec3d.ofCenter(stand, top <= CARPET ? Math.max(top, 0) : 0);
    }

    // Edged: a leaf at the side of the cell leaves the body's column free
    private static boolean isFreeFloor(World world, BlockPos pos, boolean edged) {
        VoxelShape own = world.getBlockState(pos).getCollisionShape(world, pos);
        boolean free = own.isEmpty() || own.getMax(Direction.Axis.Y) <= CARPET
                || edged && !VoxelShapes.matchesAnywhere(own, VoxelShapes.cuboid(0.5 - BODY / 2, 0, 0.5 - BODY / 2, 0.5 + BODY / 2, 1, 0.5 + BODY / 2), BooleanBiFunction.AND);
        return free && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }
}
