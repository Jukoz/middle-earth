package net.sevenstars.middleearth.recipe;


import net.minecraft.recipe.SpecialCraftingRecipe;
import net.sevenstars.middleearth.MiddleEarth;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class RecipeSerializerRegistryME<T extends Recipe<?>> {

    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<BackAttachmentRecipe> CUSTOM_ARMOR_BACK_ATTACHMENT = register("custom_armor_back_attachment", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(BackAttachmentRecipe::new));
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<BackAttachmentRemovalRecipe> CUSTOM_ARMOR_BACK_ATTACHMENT_REMOVAL = register("custom_armor_back_attachment_removal", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(BackAttachmentRemovalRecipe::new));
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<HelmetAttachmentRecipe> CUSTOM_ARMOR_HELMET_ATTACHMENT = register("custom_armor_helmet_attachment", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(HelmetAttachmentRecipe::new));
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<HelmetAttachmentRemovalRecipe> CUSTOM_ARMOR_HELMET_ATTACHMENT_REMOVAL = register("custom_armor_helmet_attachment_removal", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(HelmetAttachmentRemovalRecipe::new));
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<MountArmorAddonRemovalRecipe> CUSTOM_MOUNT_ARMOR_ADDON_REMOVAL = register("custom_mount_armor_addon_removal", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(MountArmorAddonRemovalRecipe::new));
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<MountArmorSideSkullAddonRecipe> CUSTOM_MOUNT_ARMOR_SIDE_SKULL_ADDON = register("custom_mount_armor_side_skull_addon", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(MountArmorSideSkullAddonRecipe::new));
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<MountArmorTopSkullAddonRecipe> CUSTOM_MOUNT_ARMOR_TOP_SKULL_ADDON = register("custom_mount_armor_top_skull_addon", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(MountArmorTopSkullAddonRecipe::new));

    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<CustomItemDecorationRecipe> CUSTOM_ITEM_DECORATION = register("custom_item_decoration", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(CustomItemDecorationRecipe::new));

    /** Player Book + any gem notes: binds the notes' Gem Studies into the book. */
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<net.sevenstars.middleearth.recipe.lapidary.EyewearLensesRecipe> EYEWEAR_LENSES = register("eyewear_lenses", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(net.sevenstars.middleearth.recipe.lapidary.EyewearLensesRecipe::new));
    /** Ring Lore Tome + any of its own lost pages: binds them all in. */
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<RingLoreTomeBindingRecipe> RING_LORE_TOME_BINDING = register("ring_lore_tome_binding", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(RingLoreTomeBindingRecipe::new));
    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<net.sevenstars.middleearth.recipe.lapidary.GemStudiesBookRecipe> GEM_STUDIES_BOOK = register("gem_studies_book", new SpecialCraftingRecipe.SpecialRecipeSerializer<>(net.sevenstars.middleearth.recipe.lapidary.GemStudiesBookRecipe::new));


    static <S extends RecipeSerializer<T>, T extends Recipe<?>> S register(String id, S serializer) {
        return Registry.register(Registries.RECIPE_SERIALIZER, Identifier.of(MiddleEarth.MOD_ID, id), serializer);
    }

    public static void registerRecipeSerializers(){
        MiddleEarth.LOGGER.logDebugMsg("Registering Mod Recipe Serializers for " + MiddleEarth.MOD_ID);
    }
}
