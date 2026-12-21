package net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * Settings every procedural tree family shares: the age range a tree is drawn from (0 young, 1 ancient),
 * wood thickness, and the small extras added to every skeleton (dead stubs on the bare trunk, bare twigs
 * under the crown). A snag grows the same skeleton but gets no leaves.
 */
public record Growth(float ageMin, float ageMax, float twigRadius, float maxRadius, float stubChance, float twigChance, boolean snag, float slenderness,
                     float heightYoung, float heightOld, int roots, float rootArch, Optional<TreeAltitude> altitude) {
    // one block is 0.9 m: a 1.8 m person is two blocks tall
    public static final float METRES_PER_BLOCK = 0.9f;

    public static final Codec<Growth> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.floatRange(0f, 1f).fieldOf("age_min").forGetter(Growth::ageMin),
            Codec.floatRange(0f, 1f).fieldOf("age_max").forGetter(Growth::ageMax),
            Codec.floatRange(0.05f, 1f).fieldOf("twig_radius").forGetter(Growth::twigRadius),
            Codec.floatRange(0.3f, 4f).fieldOf("max_radius").forGetter(Growth::maxRadius),
            Codec.floatRange(0f, 1f).optionalFieldOf("stub_chance", 0.15f).forGetter(Growth::stubChance),
            Codec.floatRange(0f, 1f).optionalFieldOf("twig_chance", 0.2f).forGetter(Growth::twigChance),
            Codec.BOOL.optionalFieldOf("snag", false).forGetter(Growth::snag),
            // caps the radius at this much per block of height, so short trees stay thin; 0 = no cap
            Codec.floatRange(0f, 0.3f).optionalFieldOf("slenderness", 0f).forGetter(Growth::slenderness),
            // grown height in blocks at age 0 and age 1; 0 keeps the trunk placer's own height
            Codec.floatRange(0f, 120f).optionalFieldOf("height_young", 0f).forGetter(Growth::heightYoung),
            Codec.floatRange(0f, 120f).optionalFieldOf("height_old", 0f).forGetter(Growth::heightOld),
            // roots a full-grown tree spreads at its foot (fewer when young), and how high they leave the trunk: 0 a low
            // flare running into the ground, 1 tall arches with room under them
            Codec.intRange(0, 8).optionalFieldOf("roots", 0).forGetter(Growth::roots),
            Codec.floatRange(0f, 1f).optionalFieldOf("root_arch", 0f).forGetter(Growth::rootArch),
            // this species' own altitude curve, in place of TreeAltitude.DEFAULT
            TreeAltitude.CODEC.optionalFieldOf("altitude").forGetter(Growth::altitude)
    ).apply(instance, Growth::new));

    // set while a sapling grows, so it leans young
    private static final ThreadLocal<Boolean> SAPLING = ThreadLocal.withInitial(() -> false);
    // set while a stored tree is replanned at a known age (bonemeal ageing)
    private static final ThreadLocal<Float> FORCED_AGE = new ThreadLocal<>();
    private static final ThreadLocal<Float> LAST_AGE = ThreadLocal.withInitial(() -> 0f);
    // set while worldgen places a tree: how mature the forest around it is (see ForestAge)
    private static final ThreadLocal<Float> MATURITY = new ThreadLocal<>();
    // set while the forest understory plants a pole or whip: its height in blocks, under the species' wild youngest
    private static final ThreadLocal<Integer> JUVENILE_HEIGHT = new ThreadLocal<>();

    public static void setGrowingSapling(boolean sapling) {
        SAPLING.set(sapling);
    }

    public static void setForestMaturity(@Nullable Float maturity) {
        MATURITY.set(maturity);
    }

    public static void forceAge(@Nullable Float age) {
        FORCED_AGE.set(age);
    }

    public static void forceJuvenileHeight(@Nullable Integer height) {
        JUVENILE_HEIGHT.set(height);
    }

    @Nullable
    public static Integer juvenileHeight() {
        return JUVENILE_HEIGHT.get();
    }

    // The age the last tree on this thread was grown at
    public static float lastAge() {
        return LAST_AGE.get();
    }

    public Growth withSnag() {
        return new Growth(ageMin, ageMax, twigRadius, maxRadius, stubChance, twigChance, true, slenderness, heightYoung, heightOld, roots, rootArch, altitude);
    }

    public Growth withAltitude(TreeAltitude curve) {
        return new Growth(ageMin, ageMax, twigRadius, maxRadius, stubChance, twigChance, snag, slenderness, heightYoung, heightOld, roots, rootArch, Optional.of(curve));
    }

    public Growth withRoots(int roots, float rootArch) {
        return new Growth(ageMin, ageMax, twigRadius, maxRadius, stubChance, twigChance, snag, slenderness, heightYoung, heightOld, roots, rootArch, altitude);
    }

    public Growth withoutStubs() {
        return new Growth(ageMin, ageMax, twigRadius, maxRadius, 0f, twigChance, snag, slenderness, heightYoung, heightOld, roots, rootArch, altitude);
    }

    // Wild trees: mean of two draws, so mid-range ages are commonest. Saplings: the lower of two draws,
    // so any age can come up but young trees are commonest. Both draws are always taken, so a forced age
    // leaves the rest of the random sequence (and so the tree's layout) as it was
    public float pickAge(Random random) {
        float a = random.nextFloat(), b = random.nextFloat();
        Float forced = FORCED_AGE.get();
        Float maturity = MATURITY.get();
        float pick;
        if (SAPLING.get()) pick = Math.min(a, b);
        // in worldgen the forest sets the centre and the two draws spread it about a third either way
        else if (maturity != null && maturity < 0) pick = Math.min(a, b) * 0.12f; // beside a structure: sapling-sized
        else if (maturity != null) pick = MathHelper.clamp(maturity + ((a + b) * 0.5f - 0.5f) * 0.7f, 0f, 1f);
        else pick = (a + b) * 0.5f;
        float age = forced != null ? MathHelper.clamp(forced, ageMin, ageMax) : MathHelper.lerp(pick, ageMin, ageMax);
        LAST_AGE.set(age);
        return age;
    }

    // Trees shoot up while young and level off: three quarters of the way to full height by age 0.5
    public float heightAt(float age) {
        return MathHelper.lerp(1 - (1 - age) * (1 - age), heightYoung, heightOld);
    }

    public static float scale(float age, float young, float old) {
        return MathHelper.lerp(age, young, old);
    }
}
