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
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.ColorHelper;

import java.util.function.Consumer;

// changes is what the cape itself had, like enchantments, a name and wear. It has no effect while attached
public record BackAttachmentDataComponent(BackAttachmentsME backAttachment, int backAttachmentColor, ComponentChanges changes) implements TooltipAppender {

    private static final Codec<BackAttachmentDataComponent> BASE_CODEC = RecordCodecBuilder.create((instance) -> {
        return instance.group(BackAttachmentsME.CODEC.fieldOf("back_attachment").forGetter(BackAttachmentDataComponent::getBackAttachment),
                Codec.INT.optionalFieldOf("back_attachment_color", DyedColorComponent.DEFAULT_COLOR).forGetter(BackAttachmentDataComponent::backAttachmentColor),
                ComponentChanges.CODEC.optionalFieldOf("back_attachment_changes", ComponentChanges.EMPTY).forGetter(BackAttachmentDataComponent::changes))
                .apply(instance, BackAttachmentDataComponent::new);
    });
    public static final Codec<BackAttachmentDataComponent> CODEC  = Codec.withAlternative(BASE_CODEC, Codec.BOOL, (enabled) -> {
        return new BackAttachmentDataComponent(BackAttachmentsME.CAPE, DyedColorComponent.DEFAULT_COLOR);
    });
    public static final PacketCodec<RegistryByteBuf, BackAttachmentDataComponent> PACKET_CODEC  = PacketCodec.tuple(BackAttachmentsME.PACKET_CODEC, BackAttachmentDataComponent::getBackAttachment, PacketCodecs.INTEGER, BackAttachmentDataComponent::backAttachmentColor,
            ComponentChanges.PACKET_CODEC, BackAttachmentDataComponent::changes, BackAttachmentDataComponent::new);
    ;

    public BackAttachmentDataComponent(BackAttachmentsME backAttachment, int backAttachmentColor){
        this(backAttachment, backAttachmentColor, ComponentChanges.EMPTY);
    }

    public static int getColor(ItemStack stack, int defaultColor) {
        BackAttachmentDataComponent backAttachmentDataComponent = stack.get(DataComponentTypesME.BACK_ATTACHMENT_DATA);
        return backAttachmentDataComponent != null ? ColorHelper.fullAlpha(backAttachmentDataComponent.backAttachmentColor) : defaultColor;
    }

    public static BackAttachmentDataComponent newBackAttachment(BackAttachmentsME backAttachment) {
        return new BackAttachmentDataComponent(backAttachment, DyedColorComponent.DEFAULT_COLOR);
    }

    public static BackAttachmentDataComponent newBackAttachmentWithColor(BackAttachmentsME backAttachment, int backAttachmentColor) {
        return new BackAttachmentDataComponent(backAttachment, backAttachmentColor);
    }

    public static BackAttachmentDataComponent of(ItemStack loose) {
        return new BackAttachmentDataComponent(loose.get(DataComponentTypesME.BACK_ATTACHMENT_DATA).backAttachment(), getDye(loose),
                // Type and colour have their own fields
                loose.getComponentChanges().withRemovedIf(type -> type == DataComponentTypesME.BACK_ATTACHMENT_DATA || type == DataComponentTypes.DYED_COLOR));
    }

    public ItemStack toStack() {
        ItemStack stack = new ItemStack(backAttachment.getItem().orElse(Items.AIR));
        stack.applyChanges(changes);
        stack.set(DataComponentTypesME.BACK_ATTACHMENT_DATA, new BackAttachmentDataComponent(backAttachment, backAttachmentColor));
        applyDye(stack, backAttachmentColor);
        return stack;
    }

    static int getDye(ItemStack loose) {
        DyedColorComponent dye = loose.get(DataComponentTypes.DYED_COLOR);
        return dye != null ? dye.rgb() : DyedColorComponent.DEFAULT_COLOR;
    }

    static void applyDye(ItemStack stack, int color) {
        // Without a dye the default is stored, or 0 in older saves
        if (color == DyedColorComponent.DEFAULT_COLOR || color == 0) {
            stack.remove(DataComponentTypes.DYED_COLOR);
        } else {
            stack.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(color));
        }
    }

    public BackAttachmentDataComponent withColor(int color) {
        return new BackAttachmentDataComponent(backAttachment, color, changes);
    }

    public BackAttachmentsME getBackAttachment(){
        return backAttachment();
    }

    public int backAttachmentColor() {
        return backAttachmentColor;
    }

    @Override
    public void appendTooltip(Item.TooltipContext context, Consumer<Text> textConsumer, TooltipType type, ComponentsAccess components) {
        textConsumer.accept(Text.translatable("tooltip.%s.%s".formatted(MiddleEarth.MOD_ID, this.backAttachment().getName())).formatted(Formatting.GRAY));
    }
}
