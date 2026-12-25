package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.SeatBlock;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.utils.BlockTagsME;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

// Where a guard or one with no station goes in its work hours, and anybody in its free time, one place after another. It moves on when it has been there a while, not by the clock
// A guard shares its site's markers with the others there: it stands at a post nobody has, goes by the patrol spots and takes another post. With no markers it walks the grounds and the walls and looks in on somebody's work or cell. Anybody else goes on errands: a chore about the house, or out to gather, chop, fish or hunt, and brings home what it found. Free time is spent on seats and in the square. All of them first go to where one of their own fell
public class Duties {
    // With the seconds it stays there, and the blocks and the tool of one done to a block. A post and a patrol spot are markers, the others it finds
    public enum Kind {
        POST(50), PATROL(4), ROUND(8), CHORE(25, BlockTagsME.NPC_CHORES, Items.AIR), GATHER(25, BlockTagsME.NPC_FORAGE, Items.AIR), CHOP(40, BlockTags.LOGS, Items.IRON_AXE),
        FISH(60), HUNT(40), HAUL(3), SIT(90), MEET(40), MOURN(20);

        private final int stay;
        private final @Nullable TagKey<Block> blocks;
        private final Item tool;

        Kind(int stay) {
            this(stay, null, Items.AIR);
        }

        Kind(int stay, @Nullable TagKey<Block> blocks, Item tool) {
            this.stay = stay;
            this.blocks = blocks;
            this.tool = tool;
        }

        boolean isDoneTo(BlockState state) {
            return blocks != null && state.isIn(blocks);
        }
    }

    // With what it was given to hold: a meal, or what it brings home
    record Stop(BlockPos pos, Kind kind, Optional<Item> load) {
        Stop(BlockPos pos, Kind kind) {
            this(pos, kind, Optional.empty());
        }
    }

    // Seconds at most on the way to a place, and before it looks again when it found none or chose to stroll
    private static final int WALK = 150, RETRY = 8;
    // Blocks from one who fell at which the others stand, and from each other
    private static final int RING = 3, APART = 3;

    // On guard it sees as far as it may take an enemy on
    private static final EntityAttributeModifier WATCHFUL = new EntityAttributeModifier(MiddleEarth.id("watchful"), NpcSchedule.GUARD_SIGHT_RADIUS - NpcEntity.BASE_SIGHT, EntityAttributeModifier.Operation.ADD_VALUE);

    private Optional<Stop> stop = Optional.empty();
    private final Rounds rounds = new Rounds();
    // Where one of its own fell, until it sets out for there
    private Optional<BlockPos> fallen = Optional.empty();
    // Whom its mourning stop is for, of no meaning at any other stop
    private Optional<BlockPos> grave = Optional.empty();
    private boolean arrived;
    private int left;
    private @Nullable Activity during;

    // The place for now. Empty off duty and when it finds none
    public Optional<BlockPos> place() {
        return stop.map(Stop::pos);
    }

    public boolean doing(Kind... kinds) {
        return stop.filter(found -> List.of(kinds).contains(found.kind)).isPresent();
    }

    // Before all else but a fight and shelter
    // Of several who fell it goes to the one nearest its bed. Once it has set out it keeps to that one
    public void mourn(BlockPos bed, BlockPos where) {
        if(!doing(Kind.MOURN) && fallen.filter(other -> other.getSquaredDistance(bed) <= where.getSquaredDistance(bed)).isEmpty())
            fallen = Optional.of(where);
    }

    // Whom it mourns lies there
    public Optional<BlockPos> grave() {
        return grave;
    }

    public boolean mourns() {
        return fallen.isPresent() || doing(Kind.MOURN);
    }

    public boolean atLeisure() {
        return doing(Kind.SIT, Kind.MEET);
    }

    // What its errand does to the block there, which can be gone or another since it was chosen
    public Optional<NpcJob.Work> work(BlockState state) {
        return stop.filter(found -> found.kind.isDoneTo(state)).map(found -> new NpcJob.Work(found.kind.tool, false));
    }

    // What it holds from the way there on: air for empty hands, as at leisure, and nothing for what it has in hand anyway
    public Optional<Item> load() {
        return stop.flatMap(Stop::load).or(() -> atLeisure() ? Optional.of(Items.AIR) : Optional.empty());
    }

    // On its shift, a fight in it included
    public static boolean guarding(NpcEntity npc) {
        return npc.getAttributeInstance(EntityAttributes.FOLLOW_RANGE).hasModifier(WATCHFUL.id());
    }

    // Once a second. A fight stops the count, so it goes back to where it was
    public void update(ServerWorld world, NpcEntity npc) {
        if(npc.getTarget() != null)
            return;
        Activity activity = NpcSchedule.activity(npc);
        setGuarding(npc, NpcSchedule.onShift(npc));
        // Its trade's stations go by the clock, and a prisoner has nowhere to be
        boolean chooses = npc.isResident() && !NpcSchedule.staysIn(npc) && !NpcSchedule.atTrade(npc) && !npc.isPrisoner();
        if(!chooses || activity != during)
            reset();
        during = activity;
        if(!chooses)
            return;
        if(!arrived && NpcSchedule.atPlace(npc)) {
            arrived = true;
            left = stop.orElseThrow().kind.stay;
        }
        // Its seat has gone to somebody else
        boolean lost = !npc.hasVehicle() && stop.filter(seat -> seat.kind == Kind.SIT && !SeatBlock.isFree(world, seat.pos)).isPresent();
        if(fallen.isEmpty() && !lost && left-- > 0 || npc.isSleeping())
            return;
        // It gets up first, as no way is found from a seat
        if(npc.hasVehicle()) {
            reset();
            return;
        }
        // Nor in the air
        if(!npc.footed())
            return;
        // First to the one who fell. Once it has been there its day says again where it belongs
        if(mourns()) {
            grave = fallen;
            setOff(fallen.flatMap(spot -> Spots.reachable(npc, ring(world, npc, spot), Kind.MOURN)), 0);
            fallen = Optional.empty();
            return;
        }
        // With nowhere to go it soon looks again
        setOff(choose(world, npc, activity, arrived ? stop : Optional.empty()), RETRY);
    }

    private void setOff(Optional<Stop> next, int otherwise) {
        stop = next;
        arrived = false;
        left = next.isPresent() ? WALK : otherwise;
    }

    // Not the last post, which it leaves to others after its next shift too
    private void reset() {
        rounds.endLap();
        setOff(Optional.empty(), 0);
    }

    private Optional<Stop> choose(ServerWorld world, NpcEntity npc, Activity activity, Optional<Stop> done) {
        // A duty, as a lord's, has no work of its own
        if(activity != Activity.WORK || npc.identity().job().filter(job -> !job.value().isTrade()).isPresent())
            return Pastimes.pastime(world, npc);
        if(npc.isGuard())
            return rounds.next(world, npc, place());
        return done.flatMap(errand -> Errands.haul(world, npc, errand)).or(() -> Errands.errand(world, npc));
    }

    private static void setGuarding(NpcEntity npc, boolean on) {
        if(guarding(npc) == on)
            return;
        EntityAttributeInstance range = npc.getAttributeInstance(EntityAttributes.FOLLOW_RANGE);
        if(on)
            range.updateModifier(WATCHFUL);
        else
            range.removeModifier(WATCHFUL);
    }

    // Floors in a loose ring round the one who fell that nobody else is bound for, those clear of the others first
    private static List<BlockPos> ring(ServerWorld world, NpcEntity npc, BlockPos centre) {
        Set<BlockPos> taken = Spots.taken(Spots.others(world, npc, Spots.BOUND));
        List<BlockPos> floors = Util.copyShuffled(BlockPos.stream(centre.add(-RING, -1, -RING), centre.add(RING, 1, RING)).map(BlockPos::toImmutable)
                .filter(spot -> !spot.isWithinDistance(centre, RING - 1) && !taken.contains(spot) && Spots.onWholeFloor(world, spot)
                        && world.getBlockState(spot).getCollisionShape(world, spot).isEmpty()), npc.getRandom());
        floors.sort(Comparator.comparing(spot -> taken.stream().anyMatch(other -> other.isWithinDistance(spot, APART))));
        return floors;
    }
}
