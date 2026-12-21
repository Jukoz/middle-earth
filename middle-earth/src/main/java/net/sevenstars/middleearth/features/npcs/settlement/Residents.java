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
import net.minecraft.entity.EntityPose;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Uuids;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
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
    // Off the middle of a cell, where the floor is looked for
    private static final double MIDDLE = 0.1;
    // How far under the feet counts as standing on it
    private static final double FLOOR = 0.05;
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
        Direction facing = world.getBlockState(bed).get(BedBlock.FACING);
        // Asked of vanilla once, never per tick
        StructureStart start = world.getStructureAccessor().getStructureContaining(bed, entry -> true);
        Optional<Refuge> refuge = start.hasChildren() ? Optional.of(Refuge.of(start, registries.getOrThrow(RegistryKeys.STRUCTURE))) : Optional.empty();
        NpcHousehold household = new NpcHousehold(Optional.of(bed), tag.links(bed, facing), refuge, tag.watch());
        NpcEntity npc = NpcEntity.spawn(world, npcClass, job, household, bed.up());
        if(npc == null) {
            set(world, bed, Either.right(world.getTime()));
            return;
        }
        // Beside the bed, as a waking sleeper: half the shipped beds have no headroom above them. Its size is rolled as it spawns
        standBeside(npc, bed, facing).ifPresent(spot -> npc.refreshPositionAndAngles(spot.x, spot.y, spot.z, npc.getYaw(), npc.getPitch()));
        LOG.debug("Resident {} at bed {}, refuge {}", npcClass.registryKey().getValue(), bed.toShortString(), refuge);
        set(world, bed, Either.left(npc.getUuid()));
    }

    // A spot right beside the bed where the body, at its own size, touches no block and has a floor under it; one with somewhere to step on to before a closed-in one
    // Vanilla wakes sleepers by the size of their type, on top of crates or behind a wall. A cell down is the floor under a bunk, a cell up the floor round a sunken bed, no higher than a step up from the mattress
    public static Optional<Vec3d> standBeside(NpcEntity npc, BlockPos bed, Direction facing) {
        World world = npc.getEntityWorld();
        BlockPos foot = bed.offset(facing.getOpposite());
        double reach = bed.getY() + world.getBlockState(bed).getCollisionShape(world, bed).getMax(Direction.Axis.Y) + npc.getStepHeight();
        // The bed's own floor or the one below first, even closed in: a cell up is the top of a crate where the bed is not sunk
        for(int[] levels : new int[][]{{0, -1}, {1}}) {
            Optional<Vec3d> closedIn = Optional.empty();
            for(int level : levels)
                for(BlockPos half : new BlockPos[]{bed, foot})
                    for(Direction side : Direction.Type.HORIZONTAL) {
                        BlockPos cell = half.offset(side).up(level);
                        Optional<Vec3d> spot = onBed(cell, bed, foot) ? Optional.empty() : standIn(npc, cell).filter(stand -> stand.y <= reach);
                        if(spot.isEmpty())
                            continue;
                        if(hasWayOn(npc, cell, spot.get(), bed, foot))
                            return spot;
                        if(closedIn.isEmpty())
                            closedIn = spot;
                    }
            if(closedIn.isPresent())
                return closedIn;
        }
        return Optional.empty();
    }

    // A floor beside it, off the bed, within a step of its own
    private static boolean hasWayOn(NpcEntity npc, BlockPos cell, Vec3d spot, BlockPos bed, BlockPos foot) {
        for(Direction side : Direction.Type.HORIZONTAL)
            for(int up = -1; up <= 1; up++)
                if(!onBed(cell.offset(side), bed, foot) && standIn(npc, cell.offset(side).up(up)).filter(next -> Math.abs(next.y - spot.y) <= npc.getStepHeight()).isPresent())
                    return true;
        return false;
    }

    private static boolean onBed(BlockPos cell, BlockPos bed, BlockPos foot) {
        return cell.getX() == bed.getX() && cell.getZ() == bed.getZ() || cell.getX() == foot.getX() && cell.getZ() == foot.getZ();
    }

    // Feet on the cell's floor or a carpet, never on a jar, a bench or the next bed: those are in the way, and the body fits beside one only where it stands at the cell's edge
    private static Optional<Vec3d> standIn(NpcEntity npc, BlockPos cell) {
        World world = npc.getEntityWorld();
        double own = world.getBlockState(cell).getCollisionShape(world, cell).getMax(Direction.Axis.Y);
        double under = world.getBlockState(cell.down()).getCollisionShape(world, cell.down()).getMax(Direction.Axis.Y);
        Vec3d spot = new Vec3d(cell.getX() + 0.5, own > 0 && own <= CARPET ? cell.getY() + own : cell.getY() - 1 + Math.max(under, 0), cell.getZ() + 0.5);
        Box body = npc.getDimensions(EntityPose.STANDING).getBoxAt(spot);
        return world.isSpaceEmpty(npc, body) && !world.isSpaceEmpty(npc, body.offset(0, -FLOOR, 0)) && isHeldUp(npc, spot) ? Optional.of(spot) : Optional.empty();
    }

    // Floor on every side of its middle, within a step down: the top of a stair counts and the edge of a vertical slab over a drop does not, as for the path maker
    private static boolean isHeldUp(NpcEntity npc, Vec3d spot) {
        for(double x = -MIDDLE; x <= MIDDLE; x += 2 * MIDDLE)
            for(double z = -MIDDLE; z <= MIDDLE; z += 2 * MIDDLE)
                if(npc.getEntityWorld().isSpaceEmpty(npc, new Box(spot.x + x, spot.y - npc.getStepHeight(), spot.z + z, spot.x + x, spot.y, spot.z + z).expand(FLOOR / 2, 0, FLOOR / 2)))
                    return false;
        return true;
    }
}
