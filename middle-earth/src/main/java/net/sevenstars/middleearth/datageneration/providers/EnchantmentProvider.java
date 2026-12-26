package net.sevenstars.middleearth.datageneration.providers;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;

import java.util.concurrent.CompletableFuture;

public class EnchantmentProvider extends FabricDynamicRegistryProvider {

    public EnchantmentProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void configure(RegistryWrapper.WrapperLookup wrapperLookup, Entries entries) {
        RegistryWrapper.Impl<Enchantment> enchantments = wrapperLookup.getOrThrow(RegistryKeys.ENCHANTMENT);

        // The others still load from hand-written files that no longer match their Java values
        entries.add(enchantments, EnchantmentsME.GALADRIEL_GIFT);
        entries.add(enchantments, EnchantmentsME.GOOD_TILLED_EARTH);
        entries.add(enchantments, EnchantmentsME.HARVEST);
        entries.add(enchantments, EnchantmentsME.YAVANNA_TOUCH);
    }

    @Override
    public String getName() {
        return MiddleEarth.MOD_ID + " Enchantments";
    }
}
