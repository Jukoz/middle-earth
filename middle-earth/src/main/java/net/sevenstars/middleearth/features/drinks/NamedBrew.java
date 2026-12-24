package net.sevenstars.middleearth.features.drinks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * A house brew: an ordinary brew that a brewer or innkeeper of some people or place pours under its own name, already
 * aged a grade or two; {@code made_by} says who for REI. {@code factions} match any part of the maker's faction id; {@code biomes} the biome it works
 * in. An empty list matches anything, and both must match.
 */
public record NamedBrew(Identifier brew, String name, String madeBy, Identifier job, List<String> factions, List<Identifier> biomes, int grades) {
    public static final Codec<NamedBrew> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Identifier.CODEC.fieldOf("brew").forGetter(NamedBrew::brew),
        Codec.STRING.fieldOf("name").forGetter(NamedBrew::name),
        Codec.STRING.optionalFieldOf("made_by", "").forGetter(NamedBrew::madeBy),
        Identifier.CODEC.fieldOf("job").forGetter(NamedBrew::job),
        Codec.STRING.listOf().optionalFieldOf("factions", List.of()).forGetter(NamedBrew::factions),
        Identifier.CODEC.listOf().optionalFieldOf("biomes", List.of()).forGetter(NamedBrew::biomes),
        Codec.intRange(0, 2).optionalFieldOf("grades", 1).forGetter(NamedBrew::grades)
    ).apply(instance, NamedBrew::new));

    boolean matches(Identifier brew, Identifier job, String faction, Identifier biome) {
        return this.brew.equals(brew) && this.job.equals(job)
            && (factions.isEmpty() || factions.stream().anyMatch(faction::contains))
            && (biomes.isEmpty() || biomes.contains(biome));
    }
}
