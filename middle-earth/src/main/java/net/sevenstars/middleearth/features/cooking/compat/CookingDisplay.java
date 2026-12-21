package net.sevenstars.middleearth.features.cooking.compat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One cooking recipe as REI shows it, for any of the cooking stations (crockpot, spit, butchering, keg): what goes in,
 * what comes out, and a line of text below (a translation key and its arguments).
 */
public class CookingDisplay extends BasicDisplay {
    public static final DisplaySerializer<CookingDisplay> SERIALIZER = DisplaySerializer.of(
        RecordCodecBuilder.mapCodec(instance -> instance.group(
            Identifier.CODEC.fieldOf("category").forGetter(CookingDisplay::category),
            EntryIngredient.codec().listOf().fieldOf("inputs").forGetter(CookingDisplay::getInputEntries),
            EntryIngredient.codec().listOf().fieldOf("outputs").forGetter(CookingDisplay::getOutputEntries),
            Codec.STRING.fieldOf("note").forGetter(CookingDisplay::note),
            Codec.STRING.listOf().fieldOf("args").forGetter(CookingDisplay::args)
        ).apply(instance, CookingDisplay::new)),
        PacketCodec.tuple(
            Identifier.PACKET_CODEC, CookingDisplay::category,
            EntryIngredient.streamCodec().collect(PacketCodecs.toList()), CookingDisplay::getInputEntries,
            EntryIngredient.streamCodec().collect(PacketCodecs.toList()), CookingDisplay::getOutputEntries,
            PacketCodecs.STRING, CookingDisplay::note,
            PacketCodecs.STRING.collect(PacketCodecs.toList()), CookingDisplay::args,
            CookingDisplay::new));

    private final Identifier category;
    private final String note;
    private final List<String> args;

    public CookingDisplay(Identifier category, List<EntryIngredient> inputs, List<EntryIngredient> outputs, String note, List<String> args) {
        super(inputs, outputs);
        this.category = category;
        this.note = note;
        this.args = args;
    }

    public Identifier category() {
        return category;
    }

    public String note() {
        return note;
    }

    public List<String> args() {
        return args;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return CategoryIdentifier.of(category);
    }

    @Override
    public @Nullable DisplaySerializer<? extends Display> getSerializer() {
        return SERIALIZER;
    }
}
