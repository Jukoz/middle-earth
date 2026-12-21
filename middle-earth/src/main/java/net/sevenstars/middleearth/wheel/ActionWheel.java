package net.sevenstars.middleearth.wheel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.state.property.Property;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An action wheel from data ({@code data/<namespace>/middle-earth/action_wheel/}): what it is for (blocks, block tags and
 * block state properties, entity types, or the item in the main hand), its title and its options, plus any made by a
 * {@code source} from the world (like the shapes the pieces on an anvil can take). When several
 * wheels fit a target the highest {@code priority} wins; an optional {@code condition} must also hold. Wheels live on the server only; players get the resolved
 * options in a packet.
 */
public record ActionWheel(List<Block> blocks, List<TagKey<Block>> blockTags, Map<String, String> properties,
                          List<EntityType<?>> entities, List<Item> heldItems, int priority, String title,
                          List<WheelOption> options, Optional<WheelCall> source, Optional<WheelCall> condition) {
    public static final Codec<ActionWheel> CODEC = RecordCodecBuilder.create(i -> i.group(
        Registries.BLOCK.getCodec().listOf().optionalFieldOf("blocks", List.of()).forGetter(ActionWheel::blocks),
        TagKey.unprefixedCodec(RegistryKeys.BLOCK).listOf().optionalFieldOf("block_tags", List.of()).forGetter(ActionWheel::blockTags),
        Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("properties", Map.of()).forGetter(ActionWheel::properties),
        Registries.ENTITY_TYPE.getCodec().listOf().optionalFieldOf("entities", List.of()).forGetter(ActionWheel::entities),
        Registries.ITEM.getCodec().listOf().optionalFieldOf("held_items", List.of()).forGetter(ActionWheel::heldItems),
        Codec.INT.optionalFieldOf("priority", 0).forGetter(ActionWheel::priority),
        Codec.STRING.optionalFieldOf("title", "wheel.middle-earth.select_option").forGetter(ActionWheel::title),
        WheelOption.CODEC.listOf().optionalFieldOf("options", List.of()).forGetter(ActionWheel::options),
        WheelCall.CODEC.optionalFieldOf("source").forGetter(ActionWheel::source),
        WheelCall.CODEC.optionalFieldOf("condition").forGetter(ActionWheel::condition)
    ).apply(i, ActionWheel::new));

    public boolean fits(WheelContext context) {
        if (context.target().isBlock()) {
            return blockFits(blocks, blockTags, properties, context.state());
        }
        if (context.target().isEntity()) {
            return context.entity() != null && entities.contains(context.entity().getType());
        }
        return heldItems.contains(context.player().getMainHandStack().getItem());
    }

    /** Shared with crosshair huds: the block is listed or tagged, and has every wanted property value. */
    public static boolean blockFits(List<Block> blocks, List<TagKey<Block>> blockTags, Map<String, String> properties, BlockState state) {
        if (!blocks.contains(state.getBlock())) {
            boolean tagged = false;
            for (TagKey<Block> tag : blockTags) {
                if (state.isIn(tag)) {
                    tagged = true;
                    break;
                }
            }
            if (!tagged) return false;
        }
        for (Map.Entry<String, String> wanted : properties.entrySet()) {
            Property<?> property = state.getBlock().getStateManager().getProperty(wanted.getKey());
            if (property == null || !valueName(state, property).equals(wanted.getValue())) {
                return false;
            }
        }
        return true;
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.name(state.get(property));
    }
}
