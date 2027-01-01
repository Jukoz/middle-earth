package net.sevenstars.middleearth.features.artisan.compat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.fabricmc.fabric.impl.recipe.ingredient.builtin.ComponentsIngredient;
import net.minecraft.component.*;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.Ingredient;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.compat.REICommonPluginME;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableInputsShape;
import net.sevenstars.middleearth.mixin.ComponentsIngredientMixin;
import net.sevenstars.middleearth.features.artisan.recipe.ArtisanRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ArtisanTableDisplay extends BasicDisplay {
    protected String category;

    public static final DisplaySerializer<ArtisanTableDisplay> SERIALIZER = DisplaySerializer.of(
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    EntryIngredient.codec().listOf().fieldOf("inputs").forGetter(ArtisanTableDisplay::getInputEntries),
                    EntryIngredient.codec().listOf().fieldOf("outputs").forGetter(ArtisanTableDisplay::getOutputEntries),
                    Codec.STRING.fieldOf("category").forGetter(ArtisanTableDisplay::getCategory)
            ).apply(instance, ArtisanTableDisplay::new)),
            PacketCodec.tuple(
                    EntryIngredient.streamCodec().collect(PacketCodecs.toList()),
                    ArtisanTableDisplay::getInputEntries,
                    EntryIngredient.streamCodec().collect(PacketCodecs.toList()),
                    ArtisanTableDisplay::getOutputEntries,
                    PacketCodecs.STRING,
                    ArtisanTableDisplay::getCategory,
                    ArtisanTableDisplay::new
            )
    );

    public ArtisanTableDisplay(List<EntryIngredient> inputs, List<EntryIngredient> outputs, String category) {
        super(inputs, outputs);
        this.category = category;
    }

    public ArtisanTableDisplay(ArtisanRecipe recipe) {
        this(getInputs(recipe), getOutputs(recipe), recipe.category);
    }

    private static List<EntryIngredient> getInputs(ArtisanRecipe recipe) {
        List<EntryIngredient> inputs = new ArrayList<>(EntryIngredients.ofIngredients(recipe.getIngredients()));
        int index = 0;
        for(Ingredient ingredient : recipe.getIngredients()) {
            if(index > inputs.size() || index > recipe.inputs.size()) break;
            if(ingredient.getCustomIngredient() instanceof ComponentsIngredient customIngredient) {
                ComponentChanges changedComponents = ((ComponentsIngredientMixin) customIngredient).getComponentChanges();
                // Null when the ingredient doesn't mention a trim
                Optional<? extends ArmorTrim> trim = changedComponents.get(DataComponentTypes.TRIM);
                if(trim != null && trim.isPresent() && trim.get().pattern().matchesId(MiddleEarth.id("smithing_part"))) {
                    ItemStack stackComponentsSmithing = new ItemStack(customIngredient.getMatchingItems().toList().getFirst());
                    stackComponentsSmithing.set(DataComponentTypes.TRIM, trim.get());
                    inputs.set(index, EntryIngredients.of(stackComponentsSmithing));
                }
            }
            index++;
        }
        return inputs;
    }

    private static List<EntryIngredient> getOutputs(ArtisanRecipe recipe) {
        return List.of(EntryIngredients.of(recipe.getOutput()));
    }

    public String getCategory() {
        return this.category;
    }

    public ArtisanTableInputsShape getArtisanTableInputShape() {
        return ArtisanTableInputsShape.getShape(this.category);
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return REICommonPluginME.ARTISAN_TABLE_CATEGORY;
    }

    @Override
    public @Nullable DisplaySerializer<? extends Display> getSerializer() {
        return SERIALIZER;
    }
}
