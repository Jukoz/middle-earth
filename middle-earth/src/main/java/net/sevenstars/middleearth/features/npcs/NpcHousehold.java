package net.sevenstars.middleearth.features.npcs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.npcs.settlement.BedTag.Watch;

import java.util.List;
import java.util.Optional;

public record NpcHousehold(Optional<BlockPos> bed, List<BlockPos> links,
                           Optional<Refuge> refuge, Optional<Watch> watch) {
    public static final NpcHousehold EMPTY = new NpcHousehold(Optional.empty(), List.of(), Optional.empty(), Optional.empty());

    public static final Codec<NpcHousehold> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.optionalFieldOf("bed").forGetter(NpcHousehold::bed),
            BlockPos.CODEC.listOf().optionalFieldOf("links", List.of()).forGetter(NpcHousehold::links),
            Refuge.CODEC.optionalFieldOf("refuge").forGetter(NpcHousehold::refuge),
            Watch.CODEC.optionalFieldOf("watch").forGetter(NpcHousehold::watch)
    ).apply(instance, NpcHousehold::new));

    public boolean underground() {
        return refuge.filter(Refuge::underground).isPresent();
    }
}
