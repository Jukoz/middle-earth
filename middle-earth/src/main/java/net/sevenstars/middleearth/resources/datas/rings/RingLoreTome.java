package net.sevenstars.middleearth.resources.datas.rings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.List;

/**
 * A Ring Lore Tome in the {@code middle-earth:ring_lore_tome} registry: the title and author shown on the tome, and
 * the texture its item uses ({@code item/ring_lore/tome/<texture>_<wear>}, wear being ruined, mending or restored).
 * Lost pages name the tome they belong in. Its themes are the languages whose scripts its scroll pages show.
 */
public record RingLoreTome(Text title, Text author, String texture, List<RegistryKey<RingTheme>> themes) {
    public static final Codec<RingLoreTome> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TextCodecs.CODEC.fieldOf("title").forGetter(RingLoreTome::title),
            TextCodecs.CODEC.fieldOf("author").forGetter(RingLoreTome::author),
            Codec.STRING.fieldOf("texture").forGetter(RingLoreTome::texture),
            RegistryKey.createCodec(DynamicRegistriesME.RING_THEME).listOf().optionalFieldOf("themes", List.of())
                    .forGetter(RingLoreTome::themes)
    ).apply(instance, RingLoreTome::new));
}
