package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.SharedConstants;
import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcHousehold;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.Refuge;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.pathing.WakeSpot;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// Who lives in each tagged bed: the resident's id, or the game time the next one is due
public class Residents {
    // Blocks from where it belongs, its home point or else its bed, past which a resident is lost
    // One that leaves a seat can be the longest way from its bed, so that length comes on top
    private static final int LOST_RADIUS = Spots.LONGEST + NpcSchedule.CHASE_RADIUS + 32;
    // Blocks between two beds whose residents take turns, if both keep shifts
    private static final int RELIEF_RADIUS = 32;
    // Three days
    public static final int RESPAWN_TICKS = SharedConstants.TICKS_PER_IN_GAME_DAY * 3;
    // Five minutes
    private static final int UNSEEN_TICKS = 5 * SharedConstants.TICKS_PER_MINUTE;

    // On the bed's head half. Made here, before any chunk or template is read: an attachment of an unknown type is dropped for good
    public static final AttachmentType<BedTag> BED_TAG = AttachmentRegistry.createPersistent(MiddleEarth.id("bed_tag"), BedTag.CODEC);

    public static final Codec<Map<BlockPos, Either<UUID, Long>>> CODEC = PosMapCodec.of("bed", "entry", Codec.either(Uuids.INT_STREAM_CODEC, Codec.LONG));
    private static final AttachmentType<Map<BlockPos, Either<UUID, Long>>> RECORD = AttachmentRegistry.create(MiddleEarth.id("residents"), builder -> builder.persistent(CODEC).initializer(HashMap::new));

    // The watch of each bed whose resident keeps shifts
    private static final AttachmentType<Map<BlockPos, Watch>> WATCHES = AttachmentRegistry.create(MiddleEarth.id("watches"), builder -> builder.persistent(PosMapCodec.of("bed", "watch", Watch.CODEC)).initializer(HashMap::new));

    // Beds to look at, not saved
    private static final AttachmentType<Set<BlockPos>> PENDING = AttachmentRegistry.create(MiddleEarth.id("residents_pending"), builder -> builder.initializer(LinkedHashSet::new));

    // Since when the resident of a loaded bed has not been in the world, not saved
    private static final AttachmentType<Map<BlockPos, Long>> UNSEEN = AttachmentRegistry.create(MiddleEarth.id("residents_unseen"), builder -> builder.initializer(HashMap::new));

    public static void register() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(Residents::load);
        ServerTickEvents.END_WORLD_TICK.register(Residents::tick);
    }

    public static Map<BlockPos, Either<UUID, Long>> record(ServerWorld world) {
        return world.getAttachedOrCreate(RECORD);
    }

    private static Map<BlockPos, Watch> watches(ServerWorld world) {
        return world.getAttachedOrCreate(WATCHES);
    }

    public static Watch watch(World world, BlockPos bed) {
        return world.getAttachedOrElse(WATCHES, Map.of()).getOrDefault(bed, Watch.FIRST);
    }

    public static void setWatch(ServerWorld world, BlockPos bed, Watch watch) {
        watches(world).put(bed, watch);
    }

    // The other watch than the nearest bed's that has one, so a pair of guards keeps both even while one is away or not loaded
    private static void assignWatch(ServerWorld world, BlockPos bed, NpcEntity npc) {
        Map<BlockPos, Watch> watches = watches(world);
        // Not the last resident's
        watches.remove(bed);
        if(npc.identity().routine() == Routine.SHIFTS)
            setWatch(world, bed, watches.entrySet().stream().filter(other -> other.getKey().isWithinDistance(bed, RELIEF_RADIUS))
                    .min(Comparator.comparingDouble(other -> other.getKey().getSquaredDistance(bed))).map(nearest -> nearest.getValue().other()).orElse(Watch.FIRST));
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
        BlockPos bed = npc.bed();
        // Given up as lost, and nobody else has moved in yet
        Either<UUID, Long> entry = record(world).get(bed);
        if(entry != null && entry.right().isPresent())
            set(world, bed, Either.left(npc.getUuid()));
        else if(!holds(world, bed, npc)) {
            npc.leave();
            return;
        }
        BlockPos anchor = npc.hasPositionTarget() ? npc.getPositionTarget() : bed;
        if(!npc.getBlockPos().isWithinDistance(anchor, LOST_RADIUS) && npc.household().refuge().filter(refuge -> refuge.within(npc.getBlockPos())).isEmpty()) {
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
        // Nobody moves in while the world is frozen
        if(!world.getTickManager().shouldTick())
            return;
        Set<BlockPos> queued = world.getAttachedOrCreate(PENDING);
        long now = world.getTime();
        if(now % 20 == 0)
            record(world).forEach((bed, entry) -> entry.ifLeft(resident -> seek(world, bed, resident, now)).ifRight(due -> {
                if(due <= now && canSettle(world, bed))
                    queued.add(bed);
            }));
        for(BlockPos bed : List.copyOf(queued)) {
            if(!canSettle(world, bed))
                continue;
            queued.remove(bed);
            Either<UUID, Long> entry = record(world).get(bed);
            // A resident outlives its bed, and its death makes the entry due
            if(entry != null && entry.left().isPresent())
                continue;
            BlockEntity blockEntity = world.getBlockEntity(bed);
            BedTag tag = blockEntity == null ? null : blockEntity.getAttached(BED_TAG);
            if(tag == null)
                forget(world, bed);
            else if(entry == null || entry.right().get() <= now)
                settle(world, bed, tag);
        }
    }

    // A resident can be gone with nobody told: killed just before a crash that kept its death but not this record, or trimmed with its chunk
    // Its bed falls due once it has been unseen for long. One that was only in a chunk not loaded takes the bed back when it returns
    private static void seek(ServerWorld world, BlockPos bed, UUID resident, long now) {
        Map<BlockPos, Long> unseen = world.getAttachedOrCreate(UNSEEN);
        if(world.getEntity(resident) != null || !canSettle(world, bed))
            unseen.remove(bed);
        else if(now - unseen.computeIfAbsent(bed, key -> now) >= UNSEEN_TICKS) {
            unseen.remove(bed);
            set(world, bed, Either.right(now + RESPAWN_TICKS));
        }
    }

    // Looking for a spot beside it would load the chunk next to its own
    private static boolean canSettle(ServerWorld world, BlockPos bed) {
        return world.isRegionLoaded(bed.getX() - WakeSpot.REACH, bed.getZ() - WakeSpot.REACH, bed.getX() + WakeSpot.REACH, bed.getZ() + WakeSpot.REACH);
    }

    // Nobody is due for a bed that is gone or no longer tagged
    private static void forget(ServerWorld world, BlockPos bed) {
        record(world).remove(bed);
        watches(world).remove(bed);
    }

    private static void settle(ServerWorld world, BlockPos bed, BedTag tag) {
        DynamicRegistryManager registries = world.getRegistryManager();
        DataResult<BedTags.Lodging> lodging = BedTags.resolve(registries, tag);
        if(lodging.isError()) {
            MiddleEarth.LOGGER.logWarn("Bed " + bed.toShortString() + " names something the data does not have: " + lodging.error().get().message());
            forget(world, bed);
            return;
        }
        RegistryEntry.Reference<NpcClass> npcClass = lodging.getOrThrow().classes().get(world.random);
        Optional<RegistryEntry<NpcJob>> job = lodging.getOrThrow().job();
        // Asked of vanilla once, never per tick
        Optional<Refuge> refuge = Spots.site(world, bed).map(start -> Refuge.of(start, registries.getOrThrow(RegistryKeys.STRUCTURE)));
        NpcHousehold household = new NpcHousehold(Optional.of(bed), refuge);
        NpcEntity npc = NpcEntity.spawn(world, npcClass, job, household, bed.up());
        // Moved beside the bed once its size is rolled: half the shipped beds have no headroom above them
        Optional<Vec3d> spot = WakeSpot.beside(npc, bed);
        if(spot.isEmpty()) {
            MiddleEarth.LOGGER.logWarn("No room beside bed " + bed.toShortString());
            npc.discard();
            set(world, bed, Either.right(world.getTime() + RESPAWN_TICKS));
            return;
        }
        npc.refreshPositionAndAngles(spot.get(), npc.getYaw(), npc.getPitch());
        assignWatch(world, bed, npc);
        MiddleEarth.LOGGER.logDebugMsg("Resident " + npcClass.registryKey().getValue() + " at bed " + bed.toShortString() + ", refuge " + refuge);
        set(world, bed, Either.left(npc.getUuid()));
    }
}
