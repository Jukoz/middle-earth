package net.sevenstars.middleearth.resources.datas.rings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.Structure;

import java.util.List;

/**
 * Where a word turns up on found scrolls. A chest inside one of the {@code structures} or {@code biomes} weighs the word
 * {@link #BOOST} times higher. An {@code exclusive} word never comes from the shared pool, only from loot that names it.
 */
public record RingWordSources(List<RegistryKey<Biome>> biomes, List<RegistryKey<Structure>> structures, boolean exclusive) {
    public static final int BOOST = 5;
    public static final RingWordSources COMMON_POOL = new RingWordSources(List.of(), List.of(), false);
    public static final RingWordSources EXCLUSIVE = new RingWordSources(List.of(), List.of(), true);

    public static final Codec<RingWordSources> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(RegistryKeys.BIOME).listOf().optionalFieldOf("biomes", List.of()).forGetter(RingWordSources::biomes),
            RegistryKey.createCodec(RegistryKeys.STRUCTURE).listOf().optionalFieldOf("structures", List.of()).forGetter(RingWordSources::structures),
            Codec.BOOL.optionalFieldOf("exclusive", false).forGetter(RingWordSources::exclusive)
    ).apply(instance, RingWordSources::new));
}
