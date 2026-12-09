package net.sevenstars.middleearth.features.generation.gen.structure;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.pool.SinglePoolElement;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElementType;
import net.minecraft.structure.processor.StructureProcessorList;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;
import java.util.Optional;

public class RulePoolElement extends SinglePoolElement {
    public static final MapCodec<RulePoolElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            locationGetter(), processorsGetter(), projectionGetter(), overrideLiquidSettingsGetter(),
            Codec.STRING.fieldOf("name").forGetter(element -> element.name),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("max_count", Integer.MAX_VALUE).forGetter(element -> element.maxCount),
            Codec.BOOL.optionalFieldOf("priority", false).forGetter(element -> element.priority)
    ).apply(instance, RulePoolElement::new));

    public static final StructurePoolElementType<RulePoolElement> TYPE = () -> CODEC;

    private final String name;
    private final int maxCount;
    private final boolean priority;

    protected RulePoolElement(Either<Identifier, StructureTemplate> location, RegistryEntry<StructureProcessorList> processors, StructurePool.Projection projection,
                              Optional<StructureLiquidSettings> overrideLiquidSettings, String name, int maxCount, boolean priority) {
        super(location, processors, projection, overrideLiquidSettings);
        this.name = name;
        this.maxCount = maxCount;
        this.priority = priority;
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_POOL_ELEMENT, Identifier.of(MiddleEarth.MOD_ID, "rule_pool_element"), TYPE);
    }

    public boolean isPriority() {
        return priority;
    }

    // Counted by name, so variants of one building share the cap
    public boolean isUsedUp(List<?> placed) {
        int count = 0;
        for(Object piece : placed) {
            if(piece instanceof PoolStructurePiece poolPiece && poolPiece.getPoolElement() instanceof RulePoolElement rule && rule.name.equals(name))
                count++;
        }
        return count >= maxCount;
    }

    @Override
    public StructurePoolElementType<?> getType() {
        return TYPE;
    }

    @Override
    public String toString() {
        return "Rule[" + name + " " + location + "]";
    }
}
