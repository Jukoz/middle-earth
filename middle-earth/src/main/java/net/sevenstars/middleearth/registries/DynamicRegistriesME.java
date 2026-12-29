package net.sevenstars.middleearth.registries;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryBuilder;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.api.registries.DynamicRegistriesAPI;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.datageneration.providers.dynamic.RegistryProvider;
import net.sevenstars.middleearth.entity.beasts.great_horn.GreatHornVariant;
import net.sevenstars.middleearth.entity.spider.SpiderVariant;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcRegistry;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.features.npcs.settlement.Place;
import net.sevenstars.middleearth.features.npcs.settlement.PlaceRegistry;
import net.sevenstars.middleearth.features.inscription.InscriptionPhrase;
import net.sevenstars.middleearth.features.inscription.InscriptionPhrases;
import net.sevenstars.middleearth.registries.content.biomevents.BiomeEventRegistry;
import net.sevenstars.middleearth.registries.content.greathornvariants.GreatHornVariantRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.registries.content.spidervariants.SpiderVariantRegistry;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;
import net.sevenstars.middleearth.resources.datas.races.Race;

import java.util.List;

public class DynamicRegistriesME extends DynamicRegistriesAPI {
    public static final RegistryKey<Registry<Race>> RACE = RegistryKey.ofRegistry(MiddleEarth.id("race"));
    public static final RegistryKey<Registry<Faction>> FACTION = RegistryKey.ofRegistry(MiddleEarth.id("faction"));
    public static final RegistryKey<Registry<NpcClass>> NPC_CLASS = RegistryKey.ofRegistry(MiddleEarth.id("npc_type"));
    public static final RegistryKey<Registry<NpcJob>> NPC_JOB = RegistryKey.ofRegistry(MiddleEarth.id("npc_role"));
    public static final RegistryKey<Registry<Place>> PLACE = RegistryKey.ofRegistry(MiddleEarth.id("place"));
    public static final RegistryKey<Registry<BiomeEventData>> BIOME_EVENT = RegistryKey.ofRegistry(MiddleEarth.id("biome_event"));

    public static final RegistryKey<Registry<TexturePresetDataPool>> TEXTURE_PRESETS = RegistryKey.ofRegistry(MiddleEarth.id( "texture_presets"));

    public static final RegistryKey<Registry<SpiderVariant>> SPIDER_VARIANTS = RegistryKey.ofRegistry(MiddleEarth.id("spider_variants"));
    public static final RegistryKey<Registry<GreatHornVariant>> GREAT_HORN_VARIANTS = RegistryKey.ofRegistry(MiddleEarth.id("great_horn_variants"));

    public static final RegistryKey<Registry<InscriptionPhrase>> INSCRIPTION = RegistryKey.ofRegistry(MiddleEarth.id("inscription"));

    private record Entry<T>(RegistryKey<Registry<T>> key, Codec<T> codec, RegistryBuilder.BootstrapFunction<T> bootstrap, boolean synced) {
        Entry(RegistryKey<Registry<T>> key, Codec<T> codec, RegistryBuilder.BootstrapFunction<T> bootstrap) {
            this(key, codec, bootstrap, true);
        }

        void register() {
            if(synced)
                DynamicRegistries.registerSynced(key, codec);
            else
                DynamicRegistries.register(key, codec);
        }

        void addTo(RegistryBuilder registryBuilder) {
            registryBuilder.addRegistry(key, bootstrap);
        }
    }

    // Built on each call: the codecs are static fields of classes that reference these keys
    private static List<Entry<?>> entries() {
        return List.of(
                new Entry<>(RACE, Race.CODEC, RaceRegistry::bootstrap),
                new Entry<>(FACTION, Faction.CODEC, FactionRegistry::bootstrap),
                new Entry<>(NPC_CLASS, NpcClass.CODEC, NpcRegistry::bootstrap),
                new Entry<>(NPC_JOB, NpcJob.CODEC, NpcJobs::bootstrap),
                new Entry<>(PLACE, Place.CODEC, PlaceRegistry::bootstrap),
                new Entry<>(BIOME_EVENT, BiomeEventData.CODEC, BiomeEventRegistry::bootstrap),
                new Entry<>(TEXTURE_PRESETS, TexturePresetDataPool.CODEC, TexturePresetsRegistry::bootstrap),
                new Entry<>(SPIDER_VARIANTS, SpiderVariant.CODEC, SpiderVariantRegistry::bootstrap),
                new Entry<>(GREAT_HORN_VARIANTS, GreatHornVariant.CODEC, GreatHornVariantRegistry::bootstrap),
                // Only the server reads these
                new Entry<>(INSCRIPTION, InscriptionPhrase.CODEC, InscriptionPhrases::bootstrap, false)
        );
    }

    public static void register() {
        MiddleEarth.LOGGER.logDebugMsg("Registering Dynamic Entries for " + MiddleEarth.MOD_ID);
        for(Entry<?> entry : entries()) {
            entry.register();
        }
    }

    public static void prepareBoostrap(RegistryBuilder registryBuilder) {
        for(Entry<?> entry : entries()) {
            entry.addTo(registryBuilder);
        }
    }

    public static void addProviders(FabricDataGenerator.Pack pack) {
        for(Entry<?> entry : entries()) {
            pack.addProvider(RegistryProvider.of(entry.key()));
        }
    }
}
