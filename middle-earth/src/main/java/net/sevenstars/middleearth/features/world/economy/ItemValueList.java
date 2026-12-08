package net.sevenstars.middleearth.features.world.economy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Map;

/**
 * One item_value data file: base values in copper keyed by item id or #tag, items nobody may trade, and whether the
 * file was written by the recipe roll-up (computed values always give way to hand-set ones).
 */
public record ItemValueList(Map<String, Double> values, List<String> unsellable, boolean computed) {
    public static final Codec<ItemValueList> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("values", Map.of()).forGetter(ItemValueList::values),
            Codec.STRING.listOf().optionalFieldOf("unsellable", List.of()).forGetter(ItemValueList::unsellable),
            Codec.BOOL.optionalFieldOf("computed", false).forGetter(ItemValueList::computed)
    ).apply(i, ItemValueList::new));
}
