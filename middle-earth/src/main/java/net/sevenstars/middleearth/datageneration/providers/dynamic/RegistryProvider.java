package net.sevenstars.middleearth.datageneration.providers.dynamic;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;

import java.util.concurrent.CompletableFuture;

// Writes every entry of one dynamic registry
public class RegistryProvider extends FabricDynamicRegistryProvider {
    private final RegistryKey<? extends Registry<?>> registry;

    private RegistryProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture, RegistryKey<? extends Registry<?>> registry) {
        super(output, registriesFuture);
        this.registry = registry;
    }

    public static FabricDataGenerator.Pack.RegistryDependentFactory<RegistryProvider> of(RegistryKey<? extends Registry<?>> registry) {
        return (output, registriesFuture) -> new RegistryProvider(output, registriesFuture, registry);
    }

    @Override
    protected void configure(RegistryWrapper.WrapperLookup registries, Entries entries) {
        entries.addAll(registries.getOrThrow(registry));
    }

    @Override
    public String getName() {
        return registry.getValue().getPath();
    }
}
