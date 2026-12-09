package net.sevenstars.middleearth.features.smithing.client;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.item.model.ItemModelTypes;
import net.minecraft.client.render.model.ResolvableModel;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HeldItemContext;
import net.sevenstars.middleearth.features.smithing.item.ShapingProgressComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import org.jetbrains.annotations.Nullable;

/**
 * Item model type {@code middle-earth:shaping_target}: an unfinished piece is drawn as the part it is becoming, in its
 * metal and with its heat, so it reads as that part everywhere. A piece without a target uses {@code fallback}.
 */
public record ShapingTargetItemModel(ItemModel fallback) implements ItemModel {
    @Override
    public void update(ItemRenderState state, ItemStack stack, ItemModelManager resolver, ItemDisplayContext displayContext,
                       @Nullable ClientWorld world, @Nullable HeldItemContext heldItemContext, int seed) {
        ShapingProgressComponent progress = stack.get(DataComponentTypesME.SHAPING_PROGRESS);
        if (progress == null || progress.target().isEmpty()) {
            fallback.update(state, stack, resolver, displayContext, world, heldItemContext, seed);
            return;
        }
        ItemStack target = progress.target().copyWithCount(1);
        var heat = stack.get(DataComponentTypesME.TEMPERATURE_DATA);
        if (heat != null) target.set(DataComponentTypesME.TEMPERATURE_DATA, heat);
        resolver.update(state, target, displayContext, world, heldItemContext, seed);
    }

    public record Unbaked(ItemModel.Unbaked fallback) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ItemModelTypes.CODEC.fieldOf("fallback").forGetter(Unbaked::fallback)
        ).apply(i, Unbaked::new));

        @Override
        public MapCodec<Unbaked> getCodec() {
            return CODEC;
        }

        @Override
        public ItemModel bake(ItemModel.BakeContext context) {
            return new ShapingTargetItemModel(fallback.bake(context));
        }

        @Override
        public void resolve(ResolvableModel.Resolver resolver) {
            fallback.resolve(resolver);
        }
    }
}
