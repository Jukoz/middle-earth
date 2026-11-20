package net.sevenstars.middleearth.item.items.rings;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.InscriptionScrollDataComponent;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;
import net.sevenstars.middleearth.resources.datas.rings.RingScrollTier;
import net.sevenstars.middleearth.resources.datas.rings.RingWord;
import net.sevenstars.middleearth.resources.datas.rings.RingWordSources;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Shared ring-lore rules: picking an inscription scroll's word, and how far a Ring Lore Tome has been restored.
 * Tomes wear in three stages by thirds of their pages: ruined, mending, restored.
 */
public final class RingLore {
    public static final int RUINED = 0;
    public static final int MENDING = 1;
    public static final int RESTORED = 2;

    private RingLore() {
    }

    /**
     * Picks a scroll's word from the shared pool: each word weighs its rarity's scroll weight, times
     * {@link RingWordSources#BOOST} when the chest sits in one of its biomes or structures. Exclusive words are left out.
     * With a tier, only words of that tier's rarity count (a blank scroll being unrolled).
     */
    public static Optional<InscriptionScrollDataComponent> pickWord(Random random, RegistryWrapper.WrapperLookup lookup,
                                                                    @Nullable ServerWorld world, @Nullable BlockPos pos,
                                                                    @Nullable RingScrollTier tier) {
        List<RegistryEntry.Reference<RingWord>> words = lookup.getOptional(DynamicRegistriesME.RING_WORD)
                .map(registry -> registry.streamEntries().toList()).orElse(List.of());
        RegistryEntry<Biome> biome = world != null && pos != null ? world.getBiome(pos) : null;
        List<RegistryEntry.Reference<RingWord>> pool = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int total = 0;
        for (RegistryEntry.Reference<RingWord> entry : words) {
            RingWord word = entry.value();
            if (word.sources().exclusive() || (tier != null && word.rarity() != tier.rarity())) {
                continue;
            }
            int weight = word.rarity().scrollWeight();
            if (biome != null && boosted(world, pos, biome, word.sources())) {
                weight *= RingWordSources.BOOST;
            }
            pool.add(entry);
            weights.add(weight);
            total += weight;
        }
        if (total <= 0) {
            return Optional.empty();
        }
        int pick = random.nextInt(total);
        for (int i = 0; i < pool.size(); i++) {
            pick -= weights.get(i);
            if (pick < 0) {
                return Optional.of(InscriptionScrollDataComponent.of(pool.get(i).registryKey(), pool.get(i).value().rarity()));
            }
        }
        return Optional.empty();
    }

    private static boolean boosted(ServerWorld world, BlockPos pos, RegistryEntry<Biome> biome, RingWordSources sources) {
        for (RegistryKey<Biome> key : sources.biomes()) {
            if (biome.matchesKey(key)) {
                return true;
            }
        }
        if (sources.structures().isEmpty()) {
            return false;
        }
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        for (RegistryKey<Structure> key : sources.structures()) {
            Structure structure = structures.get(key);
            if (structure != null && world.getStructureAccessor().getStructureContaining(pos, structure).hasChildren()) {
                return true;
            }
        }
        return false;
    }

    public static List<RegistryKey<RingLorePage>> pages(ItemStack stack) {
        return stack.getOrDefault(DataComponentTypesME.LORE_PAGES, List.of());
    }

    public static int pageCount(RegistryWrapper.WrapperLookup lookup, RegistryKey<RingLoreTome> tome) {
        return RingLorePageRegistry.pagesOf(lookup, tome).size();
    }

    /** Pages of this tome bound into the stack (other tomes' pages are ignored). */
    public static int restored(ItemStack stack, RegistryWrapper.WrapperLookup lookup, RegistryKey<RingLoreTome> tome) {
        List<RegistryKey<RingLorePage>> bound = pages(stack);
        return (int) RingLorePageRegistry.pagesOf(lookup, tome).stream()
                .filter(entry -> bound.contains(entry.registryKey())).count();
    }

    public static int wear(int restored, int total) {
        if (total <= 0 || restored <= 0) {
            return RUINED;
        }
        if (restored >= total) {
            return RESTORED;
        }
        return restored * 3 >= total ? MENDING : RUINED;
    }

    public static boolean isRestored(ItemStack stack, RegistryWrapper.WrapperLookup lookup, RegistryKey<RingLoreTome> tome) {
        int total = pageCount(lookup, tome);
        return total > 0 && restored(stack, lookup, tome) >= total;
    }

    public static final java.util.List<String> WEAR_NAMES = java.util.List.of("ruined", "mending", "restored");

    /** Which tome a stack is, or null for a bare tome. */
    public static RegistryKey<RingLoreTome> tome(ItemStack stack) {
        return stack.get(DataComponentTypesME.RING_LORE_TOME);
    }

    public static int wear(ItemStack stack, RegistryWrapper.WrapperLookup lookup) {
        RegistryKey<RingLoreTome> tome = tome(stack);
        return tome == null ? RUINED : wear(restored(stack, lookup, tome), pageCount(lookup, tome));
    }

    public static boolean isRestored(ItemStack stack, RegistryWrapper.WrapperLookup lookup) {
        RegistryKey<RingLoreTome> tome = tome(stack);
        return tome != null && isRestored(stack, lookup, tome);
    }

    /** The lost page a stack holds, or null if it is not one. */
    public static RegistryKey<RingLorePage> page(ItemStack stack) {
        return stack.getItem() instanceof LorePageItem ? stack.get(DataComponentTypesME.LORE_PAGE) : null;
    }

    /** Whether a lost page belongs to this tome and is not bound into it yet. */
    public static boolean canBind(ItemStack tomeStack, RegistryKey<RingLorePage> page, RegistryWrapper.WrapperLookup lookup) {
        RegistryKey<RingLoreTome> tome = tome(tomeStack);
        return tome != null && page != null && !pages(tomeStack).contains(page)
                && RingLorePageRegistry.get(lookup, page).map(entry -> entry.tome().equals(tome)).orElse(false);
    }

    /** Adds pages to a tome's bound pages, in the order given. */
    public static void bind(ItemStack tomeStack, List<RegistryKey<RingLorePage>> added) {
        List<RegistryKey<RingLorePage>> bound = new ArrayList<>(pages(tomeStack));
        bound.addAll(added);
        tomeStack.set(DataComponentTypesME.LORE_PAGES, List.copyOf(bound));
    }
}
