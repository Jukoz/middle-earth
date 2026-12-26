package net.sevenstars.middleearth.item.dataComponents;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.ComponentChanges;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipAppender;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.utils.armor.DyeablePiecesME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsStatesME;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.ColorHelper;

import java.util.function.Consumer;

// changes is what the hood itself had, like enchantments, a name and wear. It has no effect while attached
public record HelmetAttachmentDataComponent(boolean down, HelmetAttachmentsME helmetAttachment, int helmetAttachmentColor, ComponentChanges changes) implements TooltipAppender {

    private static final Codec<HelmetAttachmentDataComponent> BASE_CODEC = RecordCodecBuilder.create((instance) -> {
        return instance.group(Codec.BOOL.fieldOf("down").forGetter(HelmetAttachmentDataComponent::down),
                HelmetAttachmentsME.CODEC.fieldOf("helmet_attachment").forGetter(HelmetAttachmentDataComponent::getHelmetAttachment),
                Codec.INT.optionalFieldOf("helmet_attachment_color", DyedColorComponent.DEFAULT_COLOR).forGetter(HelmetAttachmentDataComponent::helmetAttachmentColor),
                ComponentChanges.CODEC.optionalFieldOf("helmet_attachment_changes", ComponentChanges.EMPTY).forGetter(HelmetAttachmentDataComponent::changes))
                .apply(instance, HelmetAttachmentDataComponent::new);
    });
    public static final Codec<HelmetAttachmentDataComponent> CODEC = Codec.withAlternative(BASE_CODEC, Codec.BOOL, (enabled) -> {
        return new HelmetAttachmentDataComponent(false, HelmetAttachmentsME.HOOD, DyedColorComponent.DEFAULT_COLOR);
    });
    public static final PacketCodec<RegistryByteBuf, HelmetAttachmentDataComponent> PACKET_CODEC  = PacketCodec.tuple(PacketCodecs.BOOLEAN, HelmetAttachmentDataComponent::down, HelmetAttachmentsME.PACKET_CODEC, HelmetAttachmentDataComponent::getHelmetAttachment, PacketCodecs.INTEGER, HelmetAttachmentDataComponent::helmetAttachmentColor,
            ComponentChanges.PACKET_CODEC, HelmetAttachmentDataComponent::changes, HelmetAttachmentDataComponent::new);
    ;

    public HelmetAttachmentDataComponent(boolean down, HelmetAttachmentsME helmetAttachment, int helmetAttachmentColor) {
        this(down, helmetAttachment, helmetAttachmentColor, ComponentChanges.EMPTY);
    }

    public static int getColor(ItemStack stack, int defaultColor) {
        HelmetAttachmentDataComponent helmetAttachmentDataComponent = stack.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);
        return helmetAttachmentDataComponent != null ? ColorHelper.fullAlpha(helmetAttachmentDataComponent.helmetAttachmentColor) : defaultColor;
    }

    public static HelmetAttachmentDataComponent newHelmetAttachment(HelmetAttachmentsME helmetAttachment) {
        return new HelmetAttachmentDataComponent(false, helmetAttachment, DyedColorComponent.DEFAULT_COLOR);
    }

    public static HelmetAttachmentDataComponent newHelmetAttachmentwithState(boolean state, HelmetAttachmentsME helmetAttachment) {
        return new HelmetAttachmentDataComponent(state, helmetAttachment, DyedColorComponent.DEFAULT_COLOR);
    }

    public static HelmetAttachmentDataComponent of(ItemStack loose) {
        HelmetAttachmentsME helmetAttachment = loose.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA).helmetAttachment();
        return new HelmetAttachmentDataComponent(helmetAttachment.getConstantState() == HelmetAttachmentsStatesME.DOWN, helmetAttachment, BackAttachmentDataComponent.getDye(loose),
                // Type and colour have their own fields
                loose.getComponentChanges().withRemovedIf(type -> type == DataComponentTypesME.HELMET_ATTACHMENT_DATA || type == DataComponentTypes.DYED_COLOR));
    }

    public ItemStack toStack() {
        ItemStack stack = new ItemStack(helmetAttachment.getItem().orElse(Items.AIR));
        stack.applyChanges(changes);
        stack.set(DataComponentTypesME.HELMET_ATTACHMENT_DATA, new HelmetAttachmentDataComponent(down, helmetAttachment, helmetAttachmentColor));
        BackAttachmentDataComponent.applyDye(stack, helmetAttachmentColor);
        return stack;
    }

    public HelmetAttachmentDataComponent withDown(boolean down) {
        return new HelmetAttachmentDataComponent(down, helmetAttachment, helmetAttachmentColor, changes);
    }

    @Override
    public boolean down() {
        return down;
    }

    public HelmetAttachmentsME getHelmetAttachment() {
        return helmetAttachment;
    }

    public int helmetAttachmentColor() {
        return helmetAttachmentColor;
    }

    @Override
    public void appendTooltip(Item.TooltipContext context, Consumer<Text> textConsumer, TooltipType type, ComponentsAccess components) {
        textConsumer.accept(Text.translatable("tooltip.%s.%s".formatted(MiddleEarth.MOD_ID, this.helmetAttachment().getName())).formatted(Formatting.GRAY));
    }
}