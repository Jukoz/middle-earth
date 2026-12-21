package net.sevenstars.middleearth.features.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.state.property.Property;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Builds in the local stone: a structure placed in a listed region has its stone swapped by name, e.g. dolomite -> ironstone,
 * so "chiseled_dolomite_tiles" becomes "chiseled_ironstone_tiles". Swaps without a matching block leave the block as built.
 * The region is decided once per structure, from the biome where it starts, so one hall never mixes two stones.
 */
public final class RegionalStone extends StructureProcessor {
    public record Swap(String from, String to) {
        static final Codec<Swap> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("from").forGetter(Swap::from), Codec.STRING.fieldOf("to").forGetter(Swap::to)).apply(i, Swap::new));
    }

    public record Region(TagKey<Biome> biomes, List<Swap> swaps) {
        static final Codec<Region> CODEC = RecordCodecBuilder.create(i -> i.group(
                TagKey.codec(RegistryKeys.BIOME).fieldOf("biomes").forGetter(Region::biomes),
                Swap.CODEC.listOf().fieldOf("swaps").forGetter(Region::swaps)).apply(i, Region::new));

        private Map<Block, Block> cache() {
            return CACHES.computeIfAbsent(this, r -> new ConcurrentHashMap<>());
        }

        // the first swap whose name part is in the block's id and whose result exists; the block itself otherwise
        public Block swap(Block block) {
            return cache().computeIfAbsent(block, b -> {
                Identifier id = Registries.BLOCK.getId(b);
                for (Swap swap : swaps) {
                    if (!id.getPath().contains(swap.from()))
                        continue;
                    String path = id.getPath().replace(swap.from(), swap.to());
                    for (String namespace : List.of(id.getNamespace(), MiddleEarth.MOD_ID)) {
                        Optional<Block> found = Registries.BLOCK.getOptionalValue(Identifier.of(namespace, path));
                        if (found.isPresent())
                            return found.get();
                    }
                }
                return b;
            });
        }
    }

    public static final MapCodec<RegionalStone> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Region.CODEC.listOf().fieldOf("regions").forGetter(p -> p.regions)).apply(i, RegionalStone::new));
    public static final StructureProcessorType<RegionalStone> TYPE = () -> CODEC;

    private static final Map<Region, Map<Block, Block>> CACHES = new ConcurrentHashMap<>();
    // biome where the structure being placed on this thread starts
    private static final ThreadLocal<RegistryEntry<Biome>> PLACING = new ThreadLocal<>();

    private final List<Region> regions;

    public RegionalStone(List<Region> regions) {
        this.regions = regions;
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PROCESSOR, MiddleEarth.id("regional_stone"), TYPE);
    }

    public static void beginPlacing(StructureWorldAccess world, ChunkGenerator generator, StructureStart start) {
        BlockPos at = start.getChildren().getFirst().getBoundingBox().getCenter();
        var sampler = world.toServerWorld().getChunkManager().getNoiseConfig().getMultiNoiseSampler();
        PLACING.set(generator.getBiomeSource().getBiome(at.getX() >> 2, at.getY() >> 2, at.getZ() >> 2, sampler));
    }

    public static void endPlacing() {
        PLACING.remove();
    }

    // the biome the structure being placed on this thread starts in, or null outside structure placement
    public static @Nullable RegistryEntry<Biome> placingBiome() {
        return PLACING.get();
    }

    @Override
    public StructureTemplate.StructureBlockInfo process(WorldView world, BlockPos pos, BlockPos pivot, StructureTemplate.StructureBlockInfo original,
                                                        StructureTemplate.StructureBlockInfo current, StructurePlacementData data) {
        if (current == null)
            return null;
        RegistryEntry<Biome> biome = PLACING.get();
        if (biome == null) {
            // placed outside a structure start (a single template): go by the biome where the block lands
            if (!world.isChunkLoaded(current.pos().getX() >> 4, current.pos().getZ() >> 4))
                return current;
            biome = world.getBiome(current.pos());
        }
        for (Region region : regions) {
            if (!biome.isIn(region.biomes()))
                continue;
            Block swapped = region.swap(current.state().getBlock());
            if (swapped == current.state().getBlock())
                return current;
            return new StructureTemplate.StructureBlockInfo(current.pos(), copy(current.state(), swapped.getDefaultState()), current.nbt());
        }
        return current;
    }

    private static BlockState copy(BlockState from, BlockState to) {
        for (Property<?> property : from.getProperties())
            if (to.contains(property))
                to = with(to, property, from);
        return to;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState to, Property<T> property, BlockState from) {
        return to.with(property, from.get(property));
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
