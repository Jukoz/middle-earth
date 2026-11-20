package net.sevenstars.middleearth.item.items.rings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.render.item.property.select.SelectProperty;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.registries.content.rings.RingLoreTomeRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;
import org.jetbrains.annotations.Nullable;

/** Client model property: a tome's look, {@code <texture>_<wear>} (wear ruined, mending or restored), for a select model. */
public record RingLoreTomeLookProperty() implements SelectProperty<String> {
    public static final Type<RingLoreTomeLookProperty, String> TYPE = Type.create(MapCodec.unit(new RingLoreTomeLookProperty()), Codec.STRING);

    @Override
    public @Nullable String getValue(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity holder, int seed,
                                     ItemDisplayContext displayContext) {
        if (world == null) {
            return null;
        }
        return RingLoreTomeRegistry.get(world.getRegistryManager(), RingLore.tome(stack))
                .map(tome -> look(tome, RingLore.wear(stack, world.getRegistryManager()))).orElse(null);
    }

    public static String look(RingLoreTome tome, int wear) {
        return tome.texture() + "_" + RingLore.WEAR_NAMES.get(wear);
    }

    @Override
    public Codec<String> valueCodec() {
        return Codec.STRING;
    }

    @Override
    public Type<RingLoreTomeLookProperty, String> getType() {
        return TYPE;
    }
}
