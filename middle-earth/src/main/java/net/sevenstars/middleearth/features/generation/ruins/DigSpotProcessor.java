package net.sevenstars.middleearth.features.generation.ruins;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate.StructureBlockInfo;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.EmptyBlockView;
import net.minecraft.world.ServerWorldAccess;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Strews a template with the leavings of the people who lived there. Some open floors of gravel, sand, dirt, mud or
// silt become dig spots that roll the site's finds table, and some floors with headroom get a heap (rubble, bones and
// armour, a rotted crate, a broken urn) of the kinds the site has. Each spot is picked and seeded from the world seed and
// its position, so every copy of a template is strewn differently. Nothing is put on or over a trap, or within a block
// of a jigsaw doorway, where a heap would block a narrow way through
public final class DigSpotProcessor extends StructureProcessor {
    public static final MapCodec<DigSpotProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("site").forGetter(p -> p.site),
            Codec.floatRange(0, 1).optionalFieldOf("dig_chance", 0.04f).forGetter(p -> p.digChance),
            Codec.floatRange(0, 1).optionalFieldOf("heap_chance", 0.015f).forGetter(p -> p.heapChance)
    ).apply(i, DigSpotProcessor::new));
    public static final StructureProcessorType<DigSpotProcessor> TYPE = () -> CODEC;

    private final String site;
    private final float digChance;
    private final float heapChance;

    public DigSpotProcessor(String site, float digChance, float heapChance) {
        this.site = site;
        this.digChance = digChance;
        this.heapChance = heapChance;
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PROCESSOR, MiddleEarth.id("dig_spots"), TYPE);
    }

    @Override
    public List<StructureBlockInfo> reprocess(ServerWorldAccess world, BlockPos pos, BlockPos pivot, List<StructureBlockInfo> originals,
                                              List<StructureBlockInfo> currents, StructurePlacementData data) {
        Map<BlockPos, StructureBlockInfo> at = new HashMap<>(currents.size() * 2);
        java.util.Set<BlockPos> kept = new java.util.HashSet<>();
        for (StructureBlockInfo info : currents) {
            at.put(info.pos(), info);
            if (info.state().isOf(net.minecraft.block.Blocks.JIGSAW)) {
                for (BlockPos near : BlockPos.iterate(info.pos().add(-1, -1, -1), info.pos().add(1, 1, 1))) kept.add(near.toImmutable());
            }
        }
        long worldSeed = world.toServerWorld().getSeed();
        List<StructureBlockInfo> out = new ArrayList<>(currents.size());
        for (StructureBlockInfo info : currents) {
            out.add(kept.contains(info.pos()) || trap(info) ? info : strew(info, at, worldSeed));
        }
        return out;
    }

    private StructureBlockInfo strew(StructureBlockInfo info, Map<BlockPos, StructureBlockInfo> at, long worldSeed) {
        BlockPos p = info.pos();
        Random random = Random.create(worldSeed ^ p.asLong() * 0x9E3779B97F4A7C15L ^ 0x5DEECE66DL);
        if (!info.state().isAir() && open(at.get(p.up()))) {
            Block buried = RuinRemnants.buried(info.state());
            StructureBlockInfo under = at.get(p.down());
            if (buried != null && (under == null || !trap(under)) && random.nextFloat() < digChance)
                return withTable(p, buried.getDefaultState(), RuinRemnants.groundTable(site).getValue().toString(), random.nextLong());
            return info;
        }
        if (!info.state().isAir() || !RuinRemnants.hasHeaps(site)) return info;
        StructureBlockInfo below = at.get(p.down());
        if (below == null || trap(below) || !below.state().isFullCube(EmptyBlockView.INSTANCE, BlockPos.ORIGIN) || !open(at.get(p.up()))) return info;
        if (random.nextFloat() >= heapChance) return info;
        RuinRemnants.Kind kind = RuinRemnants.heap(site, random.nextDouble());
        if (kind == null) return info;
        return withTable(p, kind.block().getDefaultState(), RuinRemnants.heapTable(site, kind).getValue().toString(), random.nextLong());
    }

    private static boolean trap(StructureBlockInfo info) {
        BlockState state = info.state();
        return state.isOf(RuinTrapBlocks.LOOSE_FLAGSTONE) || state.isOf(RuinTrapBlocks.ROTTEN_FLOOR) || state.isOf(RuinTrapBlocks.CRACKED_CEILING)
                || state.isOf(RuinTrapBlocks.WATER_CURRENT) || state.isOf(RuinTrapBlocks.DART_SLIT) || state.isOf(RuinTrapBlocks.SLUICE_GRATE);
    }

    private static boolean open(StructureBlockInfo info) {
        return info != null && info.state().isAir();
    }

    private static StructureBlockInfo withTable(BlockPos pos, BlockState state, String table, long seed) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("LootTable", table);
        nbt.putLong("LootTableSeed", seed);
        return new StructureBlockInfo(pos, state, nbt);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
