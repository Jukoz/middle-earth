package net.sevenstars.middleearth.features.instruments;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** A playable instrument. Using it opens the note screen; using it on the ground while sneaking sets it down. */
public class InstrumentItem extends BlockItem {
    /** Set by the client to open the note screen; servers never open it. */
    public static BiConsumer<InstrumentKind, Hand> openScreen = (kind, hand) -> { };

    private final InstrumentKind kind;

    public InstrumentItem(InstrumentBlock block, Settings settings) {
        super(block, settings);
        this.kind = block.kind();
    }

    public InstrumentKind kind() {
        return kind;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player != null && player.isSneaking()) return super.useOnBlock(context);
        return ActionResult.PASS;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) openScreen.accept(kind, hand);
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent display, Consumer<Text> tooltip, TooltipType type) {
        // the name is in the people's own tongue; this line gives it in plain English
        tooltip.accept(Text.translatable(getTranslationKey() + ".gloss").formatted(Formatting.GRAY, Formatting.ITALIC));
        tooltip.accept(Text.translatable("item." + MiddleEarth.MOD_ID + ".instrument.tooltip").formatted(Formatting.GRAY));
    }
}
