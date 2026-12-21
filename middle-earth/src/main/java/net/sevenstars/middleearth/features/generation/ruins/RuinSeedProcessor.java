package net.sevenstars.middleearth.features.generation.ruins;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldView;
import net.sevenstars.middleearth.MiddleEarth;

// Templates are written once, so every copy of a dig spot or armed remains would roll the same find. This gives each
// placed one its own seed, from the world seed and its position
public final class RuinSeedProcessor extends StructureProcessor {
    public static final MapCodec<RuinSeedProcessor> CODEC = MapCodec.unit(new RuinSeedProcessor());
    public static final StructureProcessorType<RuinSeedProcessor> TYPE = () -> CODEC;

    public static void register() {
        Registry.register(Registries.STRUCTURE_PROCESSOR, MiddleEarth.id("ruin_seeds"), TYPE);
    }

    @Override
    public StructureTemplate.StructureBlockInfo process(WorldView world, BlockPos pos, BlockPos pivot, StructureTemplate.StructureBlockInfo original,
                                                        StructureTemplate.StructureBlockInfo current, StructurePlacementData data) {
        NbtCompound nbt = current.nbt();
        if (nbt == null) return current;
        String key = nbt.contains("RemainsSite") ? "RemainsSeed" : nbt.contains("LootTable") && !nbt.contains("Items") ? "LootTableSeed" : null;
        if (key == null) return current;
        long worldSeed = world instanceof StructureWorldAccess access ? access.getSeed() : 0L;
        NbtCompound seeded = nbt.copy();
        seeded.putLong(key, Random.create(worldSeed ^ current.pos().asLong() * 0x9E3779B97F4A7C15L).nextLong());
        return new StructureTemplate.StructureBlockInfo(current.pos(), current.state(), seeded);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
