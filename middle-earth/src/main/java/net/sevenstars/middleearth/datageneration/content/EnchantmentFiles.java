package net.sevenstars.middleearth.datageneration.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.entry.RegistryEntryOwner;
import net.sevenstars.middleearth.MiddleEarth;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

// Enchantments are hand-written JSON. Datagen loads them so that inscriptions can refer to them
public class EnchantmentFiles {
    private static final String FOLDER = "data/" + MiddleEarth.MOD_ID + "/enchantment";

    public static void bootstrap(Registerable<Enchantment> context) {
        RegistryOps<JsonElement> ops = RegistryOps.of(JsonOps.INSTANCE, new RegistryOps.RegistryInfoGetter() {
            @Override
            public <T> Optional<RegistryOps.RegistryInfo<T>> getRegistryInfo(RegistryKey<? extends Registry<? extends T>> registry) {
                return Optional.of(new RegistryOps.RegistryInfo<>(new RegistryEntryOwner<>() {}, context.getRegistryLookup(registry), Lifecycle.stable()));
            }
        });
        Path folder = FabricLoader.getInstance().getModContainer(MiddleEarth.MOD_ID).orElseThrow().findPath(FOLDER).orElseThrow();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.json")) {
            for (Path file : files) {
                String name = file.getFileName().toString().replace(".json", "");
                try (Reader reader = Files.newBufferedReader(file)) {
                    Enchantment enchantment = Enchantment.CODEC.parse(ops, JsonParser.parseReader(reader))
                            .getOrThrow(error -> new IllegalStateException("Broken enchantment " + name + ": " + error));
                    context.register(RegistryKey.of(RegistryKeys.ENCHANTMENT, MiddleEarth.id(name)), enchantment);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
