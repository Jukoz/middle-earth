package net.sevenstars.middleearth.item.items.rings;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.render.item.property.numeric.NumericProperty;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.HeldItemContext;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.InscriptionScrollDataComponent;
import org.jetbrains.annotations.Nullable;

/** Client model property: a scroll's tier ordinal, picking its sprite in range_dispatch. */
public class InscriptionScrollLookProperty implements NumericProperty {
    public static final MapCodec<InscriptionScrollLookProperty> CODEC = MapCodec.unit(new InscriptionScrollLookProperty());

    @Override
    public float getValue(ItemStack stack, @Nullable ClientWorld world, @Nullable HeldItemContext holder, int seed) {
        InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
        return scroll == null ? 0 : scroll.tier().ordinal();
    }

    @Override
    public MapCodec<InscriptionScrollLookProperty> getCodec() {
        return CODEC;
    }
}
