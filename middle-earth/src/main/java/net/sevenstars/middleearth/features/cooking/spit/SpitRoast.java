package net.sevenstars.middleearth.features.cooking.spit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.world.World;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import org.jetbrains.annotations.Nullable;

/**
 * What a roasting spit turns one raw roast into (data/<namespace>/middle-earth/spit_roast): the portions it gives
 * once done, how many, and how many ticks it takes turned by hand (left unturned it takes twice as long), and which 3D
 * roast the spit shows (see items/spit_roast_display.json), carved down as portions are taken.
 */
public record SpitRoast(Item input, ItemStack portion, int portions, int time, java.util.Optional<ItemStack> roasted, String model) {
    public static final Codec<SpitRoast> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Registries.ITEM.getCodec().fieldOf("input").forGetter(SpitRoast::input),
        ItemStack.CODEC.fieldOf("portion").forGetter(SpitRoast::portion),
        Codec.intRange(1, 64).optionalFieldOf("portions", 1).forGetter(SpitRoast::portions),
        Codec.intRange(1, 72000).optionalFieldOf("time", 1200).forGetter(SpitRoast::time),
        // how the finished roast looks on the spit; a portion when left out
        ItemStack.CODEC.optionalFieldOf("roasted").forGetter(SpitRoast::roasted),
        Codec.STRING.optionalFieldOf("model", "").forGetter(SpitRoast::model)
    ).apply(instance, SpitRoast::new));

    public static @Nullable SpitRoast of(World world, ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (SpitRoast roast : world.getRegistryManager().getOrThrow(DynamicRegistriesME.SPIT_ROAST)) {
            if (stack.isOf(roast.input())) return roast;
        }
        return null;
    }
}
