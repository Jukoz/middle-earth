package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/**
 * Who is really there and working: jobs left empty by a death until a new NPC takes the bed, the workplaces the survey
 * found (station and marker kinds), and jobs the first survey gave to beds the builder left without one.
 */
public class SettlementStaff {
    private record BedJob(BlockPos pos, String job) {
        static final Codec<BedJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(BedJob::pos),
                Codec.STRING.fieldOf("job").forGetter(BedJob::job)
        ).apply(instance, BedJob::new));
    }

    public static final Codec<SettlementStaff> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("vacant", Map.of()).forGetter(s -> s.vacant),
            Codec.STRING.listOf().optionalFieldOf("workplaces", List.of()).forGetter(s -> List.copyOf(s.workplaces)),
            BedJob.CODEC.listOf().optionalFieldOf("bed_jobs", List.of()).forGetter(s -> s.bedJobs.entrySet().stream()
                    .map(e -> new BedJob(BlockPos.fromLong(e.getKey()), e.getValue())).toList())
    ).apply(instance, SettlementStaff::new));

    private final Map<String, Integer> vacant;
    private final Set<String> workplaces;
    private final Map<Long, String> bedJobs = new HashMap<>();

    public SettlementStaff() {
        this(Map.of(), List.of(), List.of());
    }

    private SettlementStaff(Map<String, Integer> vacant, List<String> workplaces, List<BedJob> bedJobs) {
        this.vacant = new HashMap<>(vacant);
        this.workplaces = new TreeSet<>(workplaces);
        bedJobs.forEach(b -> this.bedJobs.put(b.pos().asLong(), b.job()));
    }

    public Map<String, Integer> vacant() { return Map.copyOf(vacant); }
    public Set<String> workplaces() { return Collections.unmodifiableSet(workplaces); }

    public Optional<String> bedJob(BlockPos bed) {
        return Optional.ofNullable(bedJobs.get(bed.asLong()));
    }

    public Map<BlockPos, String> bedJobs() {
        Map<BlockPos, String> out = new HashMap<>();
        bedJobs.forEach((pos, job) -> out.put(BlockPos.fromLong(pos), job));
        return out;
    }

    void setBedJobs(Map<BlockPos, String> jobs) {
        bedJobs.clear();
        jobs.forEach((pos, job) -> bedJobs.put(pos.asLong(), job));
    }

    /** True if anything changed. */
    boolean setWorkplaces(Collection<String> found) {
        if (workplaces.equals(new TreeSet<>(found)))
            return false;
        workplaces.clear();
        workplaces.addAll(found);
        return true;
    }

    void vacate(String job) {
        vacant.merge(job, 1, Integer::sum);
    }

    /** True if the job had an empty place to fill. */
    public boolean fill(String job) {
        Integer open = vacant.get(job);
        if (open == null)
            return false;
        if (open <= 1)
            vacant.remove(job);
        else
            vacant.put(job, open - 1);
        return true;
    }

    // A desertion takes the place itself, so its vacancy goes with it
    void dropVacancy(String job, int keep) {
        Integer open = vacant.get(job);
        if (open != null && open > keep) {
            if (keep <= 0)
                vacant.remove(job);
            else
                vacant.put(job, keep);
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SettlementStaff s && vacant.equals(s.vacant) && workplaces.equals(s.workplaces) && bedJobs.equals(s.bedJobs);
    }

    @Override
    public int hashCode() {
        return Objects.hash(vacant, workplaces, bedJobs);
    }
}
