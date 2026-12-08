package net.sevenstars.middleearth.features.world.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

import java.util.List;

/** One entry per region, named after it, listing the regions it borders. */
public record RegionNeighbours(List<Identifier> borders) {
    public static final Codec<RegionNeighbours> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.listOf().fieldOf("borders").forGetter(RegionNeighbours::borders)
    ).apply(instance, RegionNeighbours::new));
}
