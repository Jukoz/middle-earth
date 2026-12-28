package net.sevenstars.middleearth.features.artisan.recipe;

import net.sevenstars.middleearth.features.artisan.ArtisanBlocks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.impl.recipe.ingredient.CustomIngredientImpl;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.RecipeBookCategory;
import net.sevenstars.middleearth.common.recipe.MultipleStackRecipeInput;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.HelmetAttachmentDataComponent;
import net.sevenstars.middleearth.item.items.armor.CustomChestplateItem;
import net.sevenstars.middleearth.item.items.armor.CustomHelmetItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

import java.util.List;

public class ArtisanRecipe implements Recipe<MultipleStackRecipeInput> {
    public final String category;
    public final ItemStack output;
    public final String disposition;
    public final List<Ingredient> inputs;
    public final int xp;

    public ArtisanRecipe(String category, ItemStack output, List<Ingredient> recipeItems, String disposition, int xp) {
        this.category = category;
        this.output = output;
        this.inputs = recipeItems;
        this.disposition = disposition;
        this.xp = xp;
    }

    public ArtisanRecipe(String category, ItemStack output, List<Ingredient> recipeItems) {
        this.category = category;
        this.output = output;
        this.inputs = recipeItems;
        this.disposition = null;
        this.xp = 0;
    }

    public ItemStack createIcon() {
        return new ItemStack(ArtisanBlocks.ARTISAN_TABLE);
    }

    @Override
    public boolean matches(MultipleStackRecipeInput input, World world) {
        int i = 0;
        for (int j = 0; j < input.size(); j++) {
            ItemStack itemStack = input.getStackInSlot(j);
            if (itemStack.isEmpty()) continue;
            i++;
        }

        if(i != this.inputs.size()) return false;

        for (int j = 0; j < inputs.size(); j++) {
            Ingredient ingredient = this.inputs.get(j);
            if (!ingredient.test(input.getStackInSlot(j))) {
                return false;
            }

            /*if (ingredient.getMatchingStacks().length == 1){
                for (ItemStack itemStack2 : ingredient.getMatchingStacks()) {
                    if (!Objects.equals(itemStack2.get(DataComponentTypes.TRIM), input.getStackInSlot(j).get(DataComponentTypes.TRIM))) return false;
                }
            }*/
        }

        return !losesAttachment(input);
    }

    private boolean losesAttachment(MultipleStackRecipeInput input) {
        long capes = input.items().stream().filter(stack -> stack.getItem() instanceof CustomChestplateItem
                && stack.contains(DataComponentTypesME.BACK_ATTACHMENT_DATA)).count();
        long hoods = input.items().stream().filter(stack -> stack.getItem() instanceof CustomHelmetItem
                && stack.contains(DataComponentTypesME.HELMET_ATTACHMENT_DATA)).count();
        if (hoods > 1 || capes > 1) return true;

        // The commander helmet's skull takes the place of a hood and has no item of its own
        HelmetAttachmentDataComponent builtIn = this.output.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);
        if (builtIn == null || builtIn.helmetAttachment().getItem().isPresent()) return false;
        return hoods > 0;
    }

    @Override
    public ItemStack craft(MultipleStackRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        ItemStack result = this.output.copy();
        int damage = 0;
        // Backwards, so the first piece wins where two have the same component
        for (ItemStack stack : input.items().reversed()) {
            if (isGear(stack)) {
                result.applyChanges(stack.getComponentChanges().withRemovedIf(type -> !isKept(type, stack, result)));
                damage = Math.max(damage, stack.getDamage());
            }
        }
        if (result.contains(DataComponentTypes.MAX_DAMAGE)) {
            int maxDamage = (int) (result.getMaxDamage() + result.getMaxDamage() * 0.25);
            result.set(DataComponentTypes.MAX_DAMAGE, maxDamage);
            // A worn piece can have more damage than the new one takes
            if (damage > 0) result.setDamage(Math.min(damage, maxDamage - 1));
        }
        return result;
    }

    private static boolean isGear(ItemStack stack) {
        // Skulls can be worn too, but they stack
        return stack.getMaxCount() == 1 && (stack.contains(DataComponentTypes.MAX_DAMAGE) || stack.contains(DataComponentTypes.EQUIPPABLE));
    }

    private static boolean isKept(ComponentType<?> type, ItemStack stack, ItemStack result) {
        // Both are set anew, a kept maximum would grow with every upgrade
        if (type == DataComponentTypes.MAX_DAMAGE || type == DataComponentTypesME.ARTISAN_DATA) return false;
        // Two pieces give the worse wear of both
        if (type == DataComponentTypes.DAMAGE) return false;
        if (type == DataComponentTypes.DYED_COLOR) return result.isIn(ItemTags.DYEABLE);
        // On loose capes and hoods these say which one it is
        if (type == DataComponentTypesME.BACK_ATTACHMENT_DATA) return stack.getItem() instanceof CustomChestplateItem && stack.contains(type);
        if (type == DataComponentTypesME.HELMET_ATTACHMENT_DATA) return stack.getItem() instanceof CustomHelmetItem && stack.contains(type);
        return true;
    }

    public ItemStack getOutput() {
        return output;
    }

    public int getXp() {
        return xp;
    }

    public DefaultedList<Ingredient> getIngredients() {
        DefaultedList<Ingredient> defaultedList = DefaultedList.of();
        defaultedList.addAll(this.inputs);
        return defaultedList;
    }

    public String getDisposition() {
        return disposition;
    }

    @Override
    public RecipeSerializer<? extends Recipe<MultipleStackRecipeInput>> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<? extends Recipe<MultipleStackRecipeInput>> getType() {
        return Type.INSTANCE;
    }

    @Override
    public IngredientPlacement getIngredientPlacement() {
        return null;
    }

    @Override
    public RecipeBookCategory getRecipeBookCategory() {
        return null;
    }

    public static class Type implements RecipeType<ArtisanRecipe> {
        private Type() {}
        public static final Type INSTANCE = new Type();
        public static final String ID = "artisan_table";
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return true;
    }

    public static class Serializer implements RecipeSerializer<ArtisanRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        public static final String ID = "artisan_table";
        private final MapCodec<ArtisanRecipe> codec;
        private final PacketCodec<RegistryByteBuf, ArtisanRecipe> packetCodec;

        protected Serializer() {
            this.codec = RecordCodecBuilder.mapCodec((instance) -> instance.group(
                    Codec.STRING.fieldOf("category").forGetter(recipe -> recipe.category),
                    ItemStack.CODEC.fieldOf("output").forGetter(recipe -> recipe.output),
                    Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.inputs),
                    Codec.STRING.fieldOf("disposition").forGetter(recipe -> recipe.disposition),
                    Codec.INT.fieldOf("xp").forGetter(recipe -> recipe.xp)
            ).apply(instance, ArtisanRecipe::new));

            this.packetCodec = PacketCodec.ofStatic(Serializer::write, Serializer::read);
        }

        @Override
        public MapCodec<ArtisanRecipe> codec() {
            return this.codec;
        }

        @Override
        public PacketCodec<RegistryByteBuf, ArtisanRecipe> packetCodec() {
            return this.packetCodec;
        }

        private static ArtisanRecipe read(RegistryByteBuf buf) {
            String category = buf.readString();
            ItemStack output = ItemStack.PACKET_CODEC.decode(buf);
            int i = buf.readVarInt();
            DefaultedList<Ingredient> defaultedList = DefaultedList.ofSize(i);
            defaultedList.replaceAll(empty -> CustomIngredientImpl.PACKET_CODEC.decode(buf));
            String disposition = buf.readString();
            int xp = buf.readVarInt();
            return new ArtisanRecipe(category, output, defaultedList, disposition, xp);
        }

        private static void write(RegistryByteBuf buf, ArtisanRecipe recipe) {
            buf.writeString(recipe.category);
            ItemStack.PACKET_CODEC.encode(buf, recipe.output);
            buf.writeVarInt(recipe.inputs.size());
            for (Ingredient ingredient : recipe.inputs) {
                CustomIngredientImpl.PACKET_CODEC.encode(buf, ingredient);
            }
            buf.writeString(recipe.disposition);
            buf.writeVarInt(recipe.xp);
        }
    }
}
