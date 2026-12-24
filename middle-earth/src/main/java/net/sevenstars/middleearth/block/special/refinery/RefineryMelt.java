package net.sevenstars.middleearth.block.special.refinery;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.registries.content.rings.RingMetalRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingMetal;
import org.jetbrains.annotations.Nullable;
import java.util.Comparator;
import java.util.Objects;

/**
 * One running melt. Rolled on Begin from the pot's load: the main metal's share, then the impurities rarest first within
 * their chart ranges (the most common takes the rest), each a band held at its hidden melting point in rising order.
 * Heat has momentum: bellows puffs add draft, draft fades, and the heat falls towards the fire's base heat (or the air's,
 * with no fuel) faster the hotter it is. Server and client step it with the same numbers; the server's copy wins on sync.
 */
public final class RefineryMelt {
    /** One impurity to drive off: its metal's name (empty for stone dross), hidden target in C and share of the melt in %. */
    public record Band(String impurity, int target, double share) {
        static final Codec<Band> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("impurity", "").forGetter(Band::impurity),
            Codec.INT.fieldOf("target").forGetter(Band::target),
            Codec.DOUBLE.fieldOf("share").forGetter(Band::share)).apply(i, Band::new));

        public @Nullable MetalTypes metal() {
            return impurity.isEmpty() ? null : RefineryCrucible.metal(impurity);
        }
    }

    public static final double AMBIENT = 20, HOT_LOSS = 0.5;
    private static final double FLOOR_GAP = 30, CLIMB = 25;
    private static final double STOKE = 0.25, START = 0.6;
    public static final double MOLTEN = 900;

    /** How hard a mode is. */
    public record Tier(double width, double rise, double fade, double drop, double burn, double clear) {
        public static Tier of(RefineryCrucible.Mode mode) {
            return switch (mode) {
                case ORE -> new Tier(30, 60, 0.25, 15, 4, 8);
                case ALLOY -> new Tier(20, 85, 0.2, 20, 3, 10);
                case RING -> new Tier(12, 120, 0.15, 25, 2, 12);
            };
        }
    }
    private static final double BURN_BASE = 0.3, BURN_FLAME = 0.3;
    public static final double FULL_BURN = BURN_BASE + BURN_FLAME;
    private static final int STONE = 1250;
    private static final Map<MetalTypes, Integer> TARGET = new EnumMap<>(Map.of(MetalTypes.TIN, 232, MetalTypes.LEAD, 327,
        MetalTypes.SILVER, 962, MetalTypes.GOLD, 1064, MetalTypes.COPPER, 1085, MetalTypes.IRON, 1538));

    private record Impurity(MetalTypes metal, int min, int max) {
    }

    private static final Map<MetalTypes, List<Impurity>> CHART = new EnumMap<>(Map.of(
        MetalTypes.COPPER, List.of(new Impurity(MetalTypes.GOLD, 1, 3), new Impurity(MetalTypes.SILVER, 2, 6), rest(MetalTypes.IRON)),
        MetalTypes.IRON, List.of(new Impurity(MetalTypes.GOLD, 1, 2), new Impurity(MetalTypes.LEAD, 2, 5), rest(MetalTypes.COPPER)),
        MetalTypes.SILVER, List.of(new Impurity(MetalTypes.GOLD, 1, 3), new Impurity(MetalTypes.TIN, 2, 5), rest(MetalTypes.LEAD)),
        MetalTypes.GOLD, List.of(new Impurity(MetalTypes.IRON, 1, 3), new Impurity(MetalTypes.COPPER, 2, 6), rest(MetalTypes.SILVER)),
        MetalTypes.MITHRIL, List.of(new Impurity(MetalTypes.IRON, 1, 3), new Impurity(MetalTypes.TIN, 2, 5), rest(MetalTypes.SILVER)),
        MetalTypes.TIN, List.of(new Impurity(MetalTypes.SILVER, 1, 3), new Impurity(MetalTypes.LEAD, 2, 5), rest(MetalTypes.COPPER)),
        MetalTypes.LEAD, List.of(new Impurity(MetalTypes.SILVER, 1, 3), new Impurity(MetalTypes.COPPER, 2, 5), rest(MetalTypes.IRON))));

    private static Impurity rest(MetalTypes metal) {
        return new Impurity(metal, 0, 0);
    }

    private static final Map<MetalTypes, String[][]> PAIRS = new EnumMap<>(Map.of(
        MetalTypes.COPPER, pairs("middle-earth:citrine_shard", "middle-earth:swan_feather", "middle-earth:red_agate_shard", "middle-earth:tough_berries", "middle-earth:quartz_shard", "minecraft:charcoal"),
        MetalTypes.IRON, pairs("middle-earth:citrine_shard", "middle-earth:calcite_rocks", "middle-earth:red_agate_shard", "minecraft:fermented_spider_eye", "middle-earth:quartz_shard", "middle-earth:limestone_rocks"),
        MetalTypes.SILVER, pairs("middle-earth:calcite_rocks", "middle-earth:swan_feather", "middle-earth:dirty_bone", "middle-earth:tough_berries", "minecraft:bone_meal", "minecraft:charcoal"),
        MetalTypes.GOLD, pairs("middle-earth:citrine_shard", "middle-earth:starlight_phial", "middle-earth:red_agate_shard", "middle-earth:ash", "middle-earth:quartz_shard", "middle-earth:birch_water"),
        MetalTypes.MITHRIL, pairs("middle-earth:calcite_rocks", "middle-earth:starlight_phial", "middle-earth:ash", "middle-earth:tough_berries", "middle-earth:limestone_rocks", "middle-earth:birch_water"),
        MetalTypes.TIN, pairs("middle-earth:swan_feather", "middle-earth:starlight_phial", "middle-earth:dirty_bone", "middle-earth:ash", "minecraft:bone_meal", "middle-earth:birch_water"),
        MetalTypes.LEAD, pairs("middle-earth:citrine_shard", "middle-earth:calcite_rocks", "minecraft:fermented_spider_eye", "middle-earth:ash", "middle-earth:limestone_rocks", "minecraft:charcoal")));

    /** The base metal's catalyst pairs, hallowed, twisted then neutral; a pair naming an unknown item is left out. */
    public static List<Item[]> catalystPairs(MetalTypes base) {
        List<Item[]> found = new ArrayList<>();
        for (String[] pair : PAIRS.getOrDefault(base, new String[0][])) {
            Item a = Registries.ITEM.get(net.minecraft.util.Identifier.of(pair[0]));
            Item b = Registries.ITEM.get(net.minecraft.util.Identifier.of(pair[1]));
            if (a != Items.AIR && b != Items.AIR) {
                found.add(new Item[]{a, b});
            }
        }
        return found;
    }

    private static String[][] pairs(String... ids) {
        return new String[][]{{ids[0], ids[1]}, {ids[2], ids[3]}, {ids[4], ids[5]}};
    }

    public final RefineryCrucible.Mode mode;
    public final MetalTypes metal;
    public final List<Band> bands;
    private final double[] progress;
    private int index;
    public final double width, coolScale;
    public final int polarity, fea;
    private final int baseCount;
    public double heat, draft;
    public double flame;
    private double loss, fuel;
    public final Tier tier;
    private boolean ruined;
    private double floor;
    private int left;
    private int nuggets;
    private boolean setIn;
    private int purity;
    private long bandAt;

    private RefineryMelt(String mode, String metal, List<Band> bands, List<Double> progress, int index, double width, double cool,
                         int polarity, int fea, int baseCount, double heat, double draft, double flame, double loss, double fuel, int left,
                         int purity, long bandAt) {
        this.mode = RefineryCrucible.Mode.valueOf(mode);
        this.tier = Tier.of(this.mode);
        this.metal = Objects.requireNonNullElse(RefineryCrucible.metal(metal), MetalTypes.IRON);
        this.bands = List.copyOf(bands);
        this.progress = new double[bands.size()];
        for (int k = 0; k < Math.min(progress.size(), this.progress.length); k++) {
            this.progress[k] = progress.get(k);
        }
        this.index = index;
        this.width = width;
        this.coolScale = cool;
        this.polarity = polarity;
        this.fea = fea;
        this.baseCount = baseCount;
        this.heat = heat;
        this.draft = draft;
        this.flame = flame;
        this.loss = loss;
        this.fuel = fuel;
        this.left = left;
        this.purity = purity;
        this.bandAt = bandAt;
        this.floor = AMBIENT;
        for (int k = 0; k <= Math.min(index, this.bands.size() - 1); k++) {
            this.floor = floorOf(this.bands.get(k));
        }
        if (this.bands.isEmpty()) {
            this.floor = MOLTEN;
        }
    }

    public boolean pourable() {
        return !bands.isEmpty() || heat >= MOLTEN * 0.95;
    }

    private double floorOf(Band band) {
        return band.target - width - FLOOR_GAP;
    }

    public double burnLine() {
        Band band = band();
        return band == null ? Double.MAX_VALUE : band.target + width * (1 + tier.burn);
    }

    /** Where the heat sits for the lid-on cues, on one scale. */
    public double heatStage() {
        Band current = band();
        Band b = current != null ? current : bands.isEmpty() ? null : bands.getLast();
        if (b == null) {
            return Math.max(0, Math.min(1.5, 1.5 * (heat - AMBIENT) / (MOLTEN - AMBIENT)));
        }
        double low = b.target - width, high = b.target + width, burn = b.target + width * (1 + tier.burn);
        double s;
        if (heat < low) {
            s = Math.max(0, (heat - AMBIENT) / (low - AMBIENT));
        } else if (heat < high) {
            s = 1 + (heat - low) / (high - low);
        } else if (heat < burn) {
            s = 2 + (heat - high) / (burn - high);
        } else {
            s = 3 + Math.min(1, (heat - burn) / width);
        }
        return current == null ? Math.min(s, 2.99) : s;
    }

    public double floor() {
        return floor;
    }

    private static List<Double> toList(double[] values) {
        List<Double> list = new ArrayList<>();
        for (double v : values) {
            list.add(v);
        }
        return list;
    }

    /** Rolls a melt from a full load; {@code ingredients} are the metals of the four pieces (alloys only). */
    public static RefineryMelt begin(RefineryCrucible.Melt load, List<MetalTypes> ingredients, int alloyCount, boolean ore,
                                     ItemStack catalystA, ItemStack catalystB, int fea, long now, Random random) {
        MetalTypes base = load.mode() == RefineryCrucible.Mode.ALLOY ? mostCommon(ingredients) : load.metal();
        List<Band> bands = new ArrayList<>();
        double scale = 1;
        if (load.mode() == RefineryCrucible.Mode.ORE || ore) {
            double stone = 18 + random.nextDouble() * 4;
            bands.add(new Band("", STONE, stone));
            scale = (100 - stone) / 100;
        }
        double total = (100 - (80 + random.nextDouble() * 4)) * scale;
        List<Impurity> chart = load.mode() == RefineryCrucible.Mode.ALLOY ? alloyChart(base, ingredients) : CHART.getOrDefault(base, List.of());
        double used = 0;
        for (int k = 0; k < chart.size(); k++) {
            Impurity impurity = chart.get(k);
            double share = k == chart.size() - 1 ? Math.max(1, total - used)
                : (impurity.min + random.nextDouble() * (impurity.max - impurity.min)) * scale;
            used += share;
            bands.add(new Band(impurity.metal.getName(), TARGET.get(impurity.metal), share));
        }
        bands.sort(Comparator.comparingInt(Band::target));

        double width = Tier.of(load.mode()).width, cool = 1;
        int polarity = 0;
        int kind = catalysts(base, catalystA, catalystB);
        switch (kind) {
            case 0 -> { width *= 0.7; cool = 1.25; polarity = 15; }
            case 1 -> { width *= 0.7; cool = 1.25; polarity = -15; }
            case 2 -> { width *= 1.6; cool = 0.75; }
            case 3 -> { width *= 0.55; cool = 1.25; }
            default -> { }
        }
        if (load.mode() != RefineryCrucible.Mode.RING) {
            polarity = 0;
        }
        int baseCount = switch (load.mode()) {
            case RING -> 1;
            case ORE -> 4;
            case ALLOY -> Math.max(1, alloyCount);
        };
        RefineryMelt melt = new RefineryMelt(load.mode().name(), load.metal().getName(), bands, List.of(), 0, width, cool, polarity, fea,
            baseCount, AMBIENT, 0, 0, 0, 0, -1, 0, now);
        melt.heat = Math.max(AMBIENT, melt.floor * START);
        return melt;
    }

    /** Metal set in with Locking Crucible Tongs. */
    public static RefineryMelt molten(MetalTypes metal, int ingots, int nuggets, float heat, long now) {
        int pieces = ingots + (nuggets > 0 ? 1 : 0);
        RefineryMelt melt = new RefineryMelt(RefineryCrucible.Mode.ALLOY.name(), metal.getName(), List.of(), List.of(), 0,
            Tier.of(RefineryCrucible.Mode.ALLOY).width, 1, 0, 0, pieces, AMBIENT + (MOLTEN - AMBIENT) * heat, 0, 0, 0, 0, pieces, 100, now);
        melt.nuggets = nuggets;
        melt.setIn = true;
        return melt;
    }

    public boolean setIn() {
        return setIn;
    }

    public int nuggetsOnly() {
        return left == 1 && nuggets > 0 ? nuggets : 0;
    }

    public int storage() {
        int pieces = Math.max(0, left);
        return nuggets > 0 && pieces > 0 ? (pieces - 1) * 144 + nuggets * 16 : pieces * 144;
    }

    public static MetalTypes mostCommon(List<MetalTypes> metals) {
        Map<MetalTypes, Integer> counts = new EnumMap<>(MetalTypes.class);
        MetalTypes best = MetalTypes.IRON;
        int most = 0;
        for (MetalTypes metal : metals) {
            int n = counts.merge(metal, 1, Integer::sum);
            // a tie goes to the finer metal (later in MetalTypes), so loading order never changes the base
            if (n > most || n == most && metal.ordinal() > best.ordinal()) {
                most = n;
                best = metal;
            }
        }
        return best;
    }

    /** An alloy's bands: the main metal's impurities first, then the other ingredient metals'. */
    private static List<Impurity> alloyChart(MetalTypes base, List<MetalTypes> ingredients) {
        Set<MetalTypes> in = new LinkedHashSet<>(ingredients);
        List<Impurity> own = new ArrayList<>();
        Impurity rest = null;
        for (Impurity impurity : CHART.getOrDefault(base, List.of())) {
            if (allowed(impurity.metal, in)) {
                if (impurity.max == 0) {
                    rest = impurity;
                } else {
                    own.add(impurity);
                }
            }
        }
        Set<MetalTypes> seen = new LinkedHashSet<>();
        own.forEach(i -> seen.add(i.metal));
        if (rest != null) {
            seen.add(rest.metal);
        }
        for (MetalTypes other : in) {
            if (other == base) {
                continue;
            }
            for (Impurity impurity : CHART.getOrDefault(other, List.of())) {
                if (allowed(impurity.metal, in) && seen.add(impurity.metal)) {
                    own.add(new Impurity(impurity.metal, 1, 3));
                }
            }
        }
        if (rest == null && !own.isEmpty()) {
            rest = rest(own.removeLast().metal);
        }
        List<Impurity> chart = new ArrayList<>(own.subList(0, Math.min(own.size(), rest == null ? 4 : 3)));
        if (rest != null) {
            chart.add(rest);
        }
        return chart;
    }

    private static boolean allowed(MetalTypes impurity, Set<MetalTypes> ingredients) {
        return !ingredients.contains(impurity) && !(impurity == MetalTypes.IRON && ingredients.contains(MetalTypes.TIN));
    }

    /** 0 hallowed, 1 twisted, 2 neutral, 3 incorrect, 4 none. */
    private static int catalysts(MetalTypes base, ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) {
            return 4;
        }
        String idA = a.isEmpty() ? "" : Registries.ITEM.getId(a.getItem()).toString();
        String idB = b.isEmpty() ? "" : Registries.ITEM.getId(b.getItem()).toString();
        String[][] pairs = PAIRS.get(base);
        if (pairs != null) {
            for (int k = 0; k < pairs.length; k++) {
                if (idA.equals(pairs[k][0]) && idB.equals(pairs[k][1]) || idA.equals(pairs[k][1]) && idB.equals(pairs[k][0])) {
                    return k;
                }
            }
        }
        return 3;
    }

    public int index() {
        return index;
    }

    public long bandAt() {
        return bandAt;
    }

    public @Nullable Band band() {
        return index < bands.size() ? bands.get(index) : null;
    }

    public double progress() {
        return index < progress.length ? progress[index] : 1;
    }

    public double progress(int k) {
        return k >= 0 && k < progress.length ? progress[k] : 0;
    }

    public boolean clean() {
        return index >= bands.size();
    }

    public boolean poured() {
        return left >= 0;
    }

    public int left() {
        return left;
    }

    public int purity() {
        return purity;
    }

    public void puff(boolean fire) {
        if (fire) {
            flame = Math.min(1, flame + STOKE);
        }
    }

    /** Moves the heat on by {@code dt} seconds; {@code fire} while the fuelbox burns. */
    public void stepHeat(double dt, boolean fire) {
        if (!fire) {
            flame = 0;
            heat = Math.max(AMBIENT, heat - tier.drop * coolScale * 1.5 * dt);
            return;
        }
        if (heat < floor) {
            heat = Math.min(floor, heat + CLIMB * dt);
        }
        if (flame > 0) {
            heat += tier.rise * flame * dt;
        } else if (heat > floor) {
            heat = Math.max(floor, heat - tier.drop * coolScale * dt);
        }
        flame = Math.max(0, flame - tier.fade * dt);
    }

    public double burn(double dt) {
        return (BURN_BASE + BURN_FLAME * flame) * dt;
    }

    public double fuel() {
        return fuel;
    }

    public void fuel(double value) {
        fuel = value;
    }

    /** Works the current band for {@code dt} seconds; returns the band that just cleared, if one did. */
    public @Nullable Band work(double dt, long now) {
        Band band = band();
        if (band == null || poured()) {
            return null;
        }
        double off = heat - band.target;
        if (heat >= burnLine()) {
            progress[index] = 0;
            ruined = true;
            index++;
            bandAt = now;
            if (index < bands.size()) {
                floor = floorOf(bands.get(index));
            }
            return null;
        }
        if (Math.abs(off) <= width) {
            progress[index] = Math.min(1, progress[index] + dt / tier.clear);
        } else if (off > width) {
            loss += HOT_LOSS * dt;
        }
        if (progress[index] >= 1) {
            index++;
            bandAt = now;
            if (index < bands.size()) {
                floor = floorOf(bands.get(index));
            }
            return band;
        }
        return null;
    }

    public boolean takeRuined() {
        boolean was = ruined;
        ruined = false;
        return was;
    }

    /** Fixes purity and the number of pieces at the first pour; the share of impurity driven off sets the yield. */
    public void startPouring() {
        if (poured()) {
            return;
        }
        double all = 0, cleared = 0, remaining = 0;
        for (int k = 0; k < bands.size(); k++) {
            all += bands.get(k).share;
            cleared += bands.get(k).share * progress[k];
            remaining += bands.get(k).share * (1 - progress[k]);
        }
        purity = (int) Math.max(0, Math.min(100, Math.round(100 - remaining - loss)));
        double fraction = all <= 0 ? 1 : cleared / all;
        // ithildin dust takes no clearing bonus: one pour is always 9 dust
        left = mode == RefineryCrucible.Mode.RING ? 1 : metal.isPowder() ? baseCount : (int) Math.floor(baseCount + baseCount * fraction);
    }

    public @Nullable ItemStack pour() {
        if (left <= 0) {
            return null;
        }
        left--;
        if (mode == RefineryCrucible.Mode.RING) {
            return null;
        }
        if (left == 0 && nuggets > 0) {
            int count = nuggets;
            nuggets = 0;
            return new ItemStack(metal.getNugget(), count);
        }
        // a powder has no ingot: each piece is a nugget mould's 9
        return metal.isPowder() ? new ItemStack(metal.getNugget(), 9) : new ItemStack(metal.getIngot());
    }

    public @Nullable RegistryKey<RingMetal> ringMetal() {
        return ringMetal(metal);
    }

    public static @Nullable RegistryKey<RingMetal> ringMetal(MetalTypes metal) {
        return switch (metal) {
            case COPPER -> RingMetalRegistry.COPPER;
            case IRON -> RingMetalRegistry.IRON;
            case SILVER -> RingMetalRegistry.SILVER;
            case GOLD -> RingMetalRegistry.GOLD;
            case MITHRIL -> RingMetalRegistry.MITHRIL;
            default -> null;
        };
    }

    /** Slag nuggets for a cleared band: one per 2.5% of the melt it made up, 1 to 4; stone gives none. */
    public static ItemStack slag(Band band) {
        MetalTypes metal = band.metal();
        if (metal == null) {
            return ItemStack.EMPTY;
        }
        Item nugget = metal == MetalTypes.COPPER ? Items.COPPER_NUGGET : metal.getNugget();
        if (nugget == null) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(nugget, Math.max(1, Math.min(4, (int) (band.share / 2.5))));
    }

    /** The XP levels a ring melt of this metal costs; ore and alloy melts cost none. */
    public static int fea(RefineryCrucible.Melt load) {
        if (load.mode() != RefineryCrucible.Mode.RING) {
            return 0;
        }
        return switch (load.metal()) {
            case COPPER -> 4;
            case IRON -> 6;
            case SILVER -> 8;
            case GOLD -> 10;
            case MITHRIL -> 12;
            default -> 0;
        };
    }

    public void write(WriteView parent) {
        WriteView view = parent.get("melt");
        view.putString("mode", mode.name());
        view.putString("metal", metal.getName());
        view.put("bands", Band.CODEC.listOf(), bands);
        view.put("progress", Codec.DOUBLE.listOf(), toList(progress));
        view.putInt("index", index);
        view.put("width", Codec.DOUBLE, width);
        view.put("cool", Codec.DOUBLE, coolScale);
        view.putInt("polarity", polarity);
        view.putInt("fea", fea);
        view.putInt("base_count", baseCount);
        view.put("heat", Codec.DOUBLE, heat);
        view.put("draft", Codec.DOUBLE, draft);
        view.put("flame", Codec.DOUBLE, flame);
        view.put("loss", Codec.DOUBLE, loss);
        view.put("fuel", Codec.DOUBLE, fuel);
        view.putInt("left", left);
        view.putInt("purity", purity);
        view.putLong("band_at", bandAt);
        view.putInt("nuggets", nuggets);
        view.putBoolean("set_in", setIn);
    }

    public static @Nullable RefineryMelt read(ReadView parent) {
        ReadView view = parent.getReadView("melt");
        String mode = view.getString("mode", "");
        if (mode.isEmpty()) {
            return null;
        }
        try {
            RefineryMelt melt = new RefineryMelt(mode, view.getString("metal", "iron"),
                view.read("bands", Band.CODEC.listOf()).orElse(List.of()), view.read("progress", Codec.DOUBLE.listOf()).orElse(List.of()),
                view.getInt("index", 0), d(view, "width", 15), d(view, "cool", 1), view.getInt("polarity", 0), view.getInt("fea", 0),
                view.getInt("base_count", 1), d(view, "heat", AMBIENT), d(view, "draft", 0), d(view, "flame", 0), d(view, "loss", 0), d(view, "fuel", 0),
                view.getInt("left", -1), view.getInt("purity", 0), view.getLong("band_at", 0));
            melt.nuggets = view.getInt("nuggets", 0);
            melt.setIn = view.getBoolean("set_in", false);
            return melt;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static double d(ReadView view, String key, double fallback) {
        return view.read(key, Codec.DOUBLE).orElse(fallback);
    }
}
