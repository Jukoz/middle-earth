package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.item.equipment.trim.ArmorTrimPattern;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Optional;

/**
 * REI's item list is built with the integrated server's registries in singleplayer, so a smithing part taken from it
 * holds trim entries the client's registry does not know and cannot send. A creative stack's trim is re-bound to the
 * client's entries of the same keys before it goes to the server.
 */
@Mixin(ClientPlayerInteractionManager.class)
public class CreativeTrimMixin {
    @ModifyVariable(method = "clickCreativeStack", at = @At("HEAD"), argsOnly = true)
    private ItemStack middleearth$clientTrimOnClick(ItemStack stack) {
        return middleearth$rebind(stack);
    }

    @ModifyVariable(method = "dropCreativeStack", at = @At("HEAD"), argsOnly = true)
    private ItemStack middleearth$clientTrimOnDrop(ItemStack stack) {
        return middleearth$rebind(stack);
    }

    private static ItemStack middleearth$rebind(ItemStack stack) {
        ArmorTrim trim = stack.get(DataComponentTypes.TRIM);
        MinecraftClient client = MinecraftClient.getInstance();
        if (trim == null || client.getNetworkHandler() == null) return stack;
        DynamicRegistryManager registries = client.getNetworkHandler().getRegistryManager();
        Optional<RegistryEntry.Reference<ArmorTrimMaterial>> material = trim.material().getKey()
            .flatMap(key -> registries.getOrThrow(RegistryKeys.TRIM_MATERIAL).getOptional(key));
        Optional<RegistryEntry.Reference<ArmorTrimPattern>> pattern = trim.pattern().getKey()
            .flatMap(key -> registries.getOrThrow(RegistryKeys.TRIM_PATTERN).getOptional(key));
        if (material.isEmpty() || pattern.isEmpty() || material.get() == trim.material() && pattern.get() == trim.pattern()) return stack;
        ItemStack copy = stack.copy();
        copy.set(DataComponentTypes.TRIM, new ArmorTrim(material.get(), pattern.get()));
        return copy;
    }
}
