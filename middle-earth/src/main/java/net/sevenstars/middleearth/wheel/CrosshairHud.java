package net.sevenstars.middleearth.wheel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;

import java.util.List;
import java.util.Map;

/**
 * A crosshair hud from data ({@code data/<namespace>/middle-earth/crosshair_hud/}): the small panel shown beside the
 * crosshair while a player looks at a fitting block or entity, and holds one of {@code held_items} in either hand when
 * any are listed (the smith reading the pot with tongs in hand). It targets the way an action wheel does, and its
 * {@code source} (registered in {@link CrosshairHuds}) builds what it shows on the server, so it can use what only the
 * server knows, like recipes.
 */
public record CrosshairHud(List<Block> blocks, List<TagKey<Block>> blockTags, Map<String, String> properties,
                           List<EntityType<?>> entities, List<Item> heldItems, int priority, WheelCall source) {
    public static final Codec<CrosshairHud> CODEC = RecordCodecBuilder.create(i -> i.group(
        Registries.BLOCK.getCodec().listOf().optionalFieldOf("blocks", List.of()).forGetter(CrosshairHud::blocks),
        TagKey.unprefixedCodec(RegistryKeys.BLOCK).listOf().optionalFieldOf("block_tags", List.of()).forGetter(CrosshairHud::blockTags),
        Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("properties", Map.of()).forGetter(CrosshairHud::properties),
        Registries.ENTITY_TYPE.getCodec().listOf().optionalFieldOf("entities", List.of()).forGetter(CrosshairHud::entities),
        Registries.ITEM.getCodec().listOf().optionalFieldOf("held_items", List.of()).forGetter(CrosshairHud::heldItems),
        Codec.INT.optionalFieldOf("priority", 0).forGetter(CrosshairHud::priority),
        WheelCall.CODEC.fieldOf("source").forGetter(CrosshairHud::source)
    ).apply(i, CrosshairHud::new));

    public boolean fits(WheelContext context) {
        if (!heldItems.isEmpty() && !heldItems.contains(context.player().getMainHandStack().getItem())
            && !heldItems.contains(context.player().getOffHandStack().getItem())) {
            return false;
        }
        if (context.target().isBlock()) {
            return ActionWheel.blockFits(blocks, blockTags, properties, context.state());
        }
        return context.target().isEntity() && context.entity() != null && entities.contains(context.entity().getType());
    }
}
