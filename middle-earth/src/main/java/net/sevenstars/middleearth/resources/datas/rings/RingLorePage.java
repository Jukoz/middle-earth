package net.sevenstars.middleearth.resources.datas.rings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.List;
import java.util.Optional;

/**
 * A lost page in the {@code middle-earth:ring_lore_page} registry: which Ring Lore Tome it belongs in, its place in
 * that tome, the ring-forging step it unlocks (none for pages of pure lore), and its look as an item: a page sheet
 * from {@link #SHEETS} written in an ink from {@link #INKS} (the atlas palette-swaps the sheet's grey script).
 */
public record RingLorePage(RegistryKey<RingLoreTome> tome, int order, Optional<String> unlocks, String sheet, String ink) {
    public static final List<String> SHEETS = List.of("normal", "tattered", "burnt");
    public static final List<String> INKS = List.of("iron_gall", "oak_gall", "blood", "tyrian", "ultramarine", "teal", "silver");

    public static final Codec<RingLorePage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(DynamicRegistriesME.RING_LORE_TOME).fieldOf("tome").forGetter(RingLorePage::tome),
            Codec.INT.fieldOf("order").forGetter(RingLorePage::order),
            Codec.STRING.optionalFieldOf("unlocks").forGetter(RingLorePage::unlocks),
            Codec.STRING.optionalFieldOf("sheet", "normal").forGetter(RingLorePage::sheet),
            Codec.STRING.optionalFieldOf("ink", "iron_gall").forGetter(RingLorePage::ink)
    ).apply(instance, RingLorePage::new));

    /** The item sprite suffix, e.g. {@code normal_silver}. */
    public String look() {
        return sheet + "_" + ink;
    }
}
