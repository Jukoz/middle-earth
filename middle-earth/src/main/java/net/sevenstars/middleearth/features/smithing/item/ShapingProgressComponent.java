package net.sevenstars.middleearth.features.smithing.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipAppender;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.function.Consumer;

/**
 * An unfinished piece's shaping: what it will become ({@code target}, counted, like 9 nuggets) and the hammering
 * {@code done} of {@code needed}. Kept on the piece so it can be taken off, reheated and finished later.
 */
public record ShapingProgressComponent(ItemStack target, int done, int needed) implements TooltipAppender {
    public static final Codec<ShapingProgressComponent> CODEC = RecordCodecBuilder.create(i -> i.group(
        ItemStack.CODEC.fieldOf("target").forGetter(ShapingProgressComponent::target),
        Codec.INT.fieldOf("done").forGetter(ShapingProgressComponent::done),
        Codec.INT.fieldOf("needed").forGetter(ShapingProgressComponent::needed)
    ).apply(i, ShapingProgressComponent::new));
    public static final PacketCodec<RegistryByteBuf, ShapingProgressComponent> PACKET_CODEC = PacketCodec.tuple(
        ItemStack.PACKET_CODEC, ShapingProgressComponent::target,
        PacketCodecs.VAR_INT, ShapingProgressComponent::done,
        PacketCodecs.VAR_INT, ShapingProgressComponent::needed,
        ShapingProgressComponent::new);

    public float fraction() {
        return needed <= 0 ? 0F : Math.min(1F, (float) done / needed);
    }

    public ShapingProgressComponent struck(int amount) {
        return new ShapingProgressComponent(target, done + amount, needed);
    }

    // records compare stacks by identity; compare their contents instead
    @Override
    public boolean equals(Object o) {
        return o instanceof ShapingProgressComponent other && done == other.done && needed == other.needed
            && ItemStack.areEqual(target, other.target);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * ItemStack.hashCode(target) + done) + needed;
    }

    @Override
    public void appendTooltip(Item.TooltipContext context, Consumer<Text> textConsumer, TooltipType type, ComponentsAccess components) {
        textConsumer.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".shaping_progress", Math.round(fraction() * 100))
            .formatted(Formatting.GRAY));
        if (needed > 0 && done >= needed) {
            textConsumer.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".quench_to_finish").formatted(Formatting.GOLD));
        }
    }
}
