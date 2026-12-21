package net.sevenstars.middleearth.resources.datas.rings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.dynamic.Codecs;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.gems.GemAspect;

import java.util.List;
import java.util.Map;

/**
 * An inscription word in the {@code middle-earth:ring_word} registry: its type and race tags, the fewest slots it can be
 * inscribed with, how rare it is on found scrolls, its romanised form in each theme's language (written out in
 * the theme's script), the colour of its scroll's tie and where its scrolls are found.
 */
public record RingWord(GemAspect aspect, List<GemAspect> races, int minSlots, RingWordRarity rarity,
                       Map<RegistryKey<RingTheme>, String> forms, int color, RingWordSources sources) {
    public static final Codec<RingWord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GemAspect.CODEC.fieldOf("aspect").forGetter(RingWord::aspect),
            GemAspect.CODEC.listOf().optionalFieldOf("races", List.of()).forGetter(RingWord::races),
            Codec.intRange(1, RingMetal.MAX_SLOTS).optionalFieldOf("min_slots", 1).forGetter(RingWord::minSlots),
            RingWordRarity.CODEC.optionalFieldOf("rarity", RingWordRarity.COMMON).forGetter(RingWord::rarity),
            Codec.unboundedMap(RegistryKey.createCodec(DynamicRegistriesME.RING_THEME), Codec.STRING)
                    .optionalFieldOf("forms", Map.of()).forGetter(RingWord::forms),
            Codecs.RGB.optionalFieldOf("color", 0xFFFFFF).forGetter(RingWord::color),
            RingWordSources.CODEC.optionalFieldOf("sources", RingWordSources.COMMON_POOL).forGetter(RingWord::sources)
    ).apply(instance, RingWord::new));
}
