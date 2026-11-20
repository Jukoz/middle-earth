package net.sevenstars.middleearth.item.items.rings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.render.item.property.select.SelectProperty;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import org.jetbrains.annotations.Nullable;

/** Client model property: a lore page's look ({@code sheet_ink}) from its registry entry, for a select model. */
public record LorePageLookProperty() implements SelectProperty<String> {
    public static final Type<LorePageLookProperty, String> TYPE = Type.create(MapCodec.unit(new LorePageLookProperty()), Codec.STRING);

    @Override
    public @Nullable String getValue(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity holder, int seed,
                                     ItemDisplayContext displayContext) {
        RegistryKey<RingLorePage> key = stack.get(DataComponentTypesME.LORE_PAGE);
        if (world == null || key == null) {
            return null;
        }
        return RingLorePageRegistry.get(world.getRegistryManager(), key).map(RingLorePage::look).orElse(null);
    }

    @Override
    public Codec<String> valueCodec() {
        return Codec.STRING;
    }

    @Override
    public Type<LorePageLookProperty, String> getType() {
        return TYPE;
    }
}
