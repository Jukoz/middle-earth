package net.sevenstars.middleearth.features.smithing.metal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * A smithing metal from data ({@code data/<namespace>/middle-earth/smithing_metal/}): its ingot, nugget and raw
 * items, the trim material its stock and parts carry, and whether it can be worked cold on the anvil. Synced, so tooltips and the anvil agree on both sides.
 */
public record SmithingMetal(Identifier trimMaterial, Item ingot, Optional<Item> nugget, Optional<Item> raw,
                            boolean soft) {
    public static final Codec<SmithingMetal> CODEC = RecordCodecBuilder.create(i -> i.group(
        Identifier.CODEC.fieldOf("trim_material").forGetter(SmithingMetal::trimMaterial),
        Registries.ITEM.getCodec().fieldOf("ingot").forGetter(SmithingMetal::ingot),
        Registries.ITEM.getCodec().optionalFieldOf("nugget").forGetter(SmithingMetal::nugget),
        Registries.ITEM.getCodec().optionalFieldOf("raw").forGetter(SmithingMetal::raw),
        Codec.BOOL.optionalFieldOf("soft", false).forGetter(SmithingMetal::soft)
    ).apply(i, SmithingMetal::new));

    /** The metal a piece is made of: its own ingot, nugget or raw item, else the trim on stock and parts. */
    public static @Nullable SmithingMetal of(RegistryWrapper.WrapperLookup lookup, ItemStack stack) {
        if (stack.isEmpty()) return null;
        var metals = lookup.getOrThrow(DynamicRegistriesME.SMITHING_METAL);
        Item item = stack.getItem();
        for (SmithingMetal metal : metals.streamEntries().map(e -> e.value()).toList()) {
            if (metal.isMetalItem(item)) return metal;
        }
        ArmorTrim trim = stack.get(DataComponentTypes.TRIM);
        if (trim == null) return null;
        Optional<Identifier> material = trim.material().getKey().map(key -> key.getValue());
        if (material.isEmpty()) return null;
        for (SmithingMetal metal : metals.streamEntries().map(e -> e.value()).toList()) {
            if (metal.trimMaterial.equals(material.get())) return metal;
        }
        return null;
    }

    public boolean isMetalItem(Item item) {
        return item == ingot || nugget.map(n -> n == item).orElse(false) || raw.map(r -> r == item).orElse(false);
    }

    public boolean isRaw(Item item) {
        return raw.map(r -> r == item).orElse(false);
    }

    /** Cold metal can be stacked on the anvil: soft ingots and raw pieces only. */
    public boolean stacksCold(Item item) {
        return soft && (item == ingot || isRaw(item));
    }
}
