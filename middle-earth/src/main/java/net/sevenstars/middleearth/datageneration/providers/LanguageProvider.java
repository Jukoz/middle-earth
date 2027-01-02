package net.sevenstars.middleearth.datageneration.providers;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.datageneration.content.RegionNames;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.features.inscription.InscriptionWord;
import net.sevenstars.middleearth.features.regions.Region;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.structure_manager_datas.SpawnNestNodeData;
import net.sevenstars.middleearth.world.biomes.BiomeKeyRegistryME;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class LanguageProvider extends FabricLanguageProvider {

    private final Map<String, String> specialNames = new HashMap<>();

    public LanguageProvider(FabricDataOutput dataOutput, CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        super(dataOutput, "en_us", registryLookup);

        specialNames.put("Izheraban", "Izhêr'Aban");
        specialNames.put("Khagalaban", "Khagal'Aban");
        specialNames.put("Burzulaban", "Burzul'Aban");
        specialNames.put("Nurgon", "Núrgon");
        specialNames.put("Zigilaban", "Zigil'Aban");
        specialNames.put("Simbelmyne", "Simbelmynë");
        specialNames.put("Numenorean", "Númenórean");
        specialNames.put("Uruk Hai", "Uruk-Hai");
        specialNames.put("Burzum Steel", "Búrzum-Steel");
        specialNames.put("Burzum", "Búrzum");
        specialNames.put("Edhel Steel", "Edhel-Steel");
        specialNames.put("Khazad Steel", "Khazâd-Steel");
        specialNames.put("Druwaith", "Drúwaith");
        specialNames.put("Lothlorien", "Lothlórien");
        specialNames.put("Elvenkings Halls", "Elvenking's Halls");
        specialNames.put("Nurn", "Núrn");
        specialNames.put("Rhun", "Rhûn");
        specialNames.put("Anorien", "Anórien");
        specialNames.put("Udun", "Udûn");
        specialNames.put("Morsel", "Morel");
        specialNames.put("Lorien", "Lórien");
        specialNames.put("Nazgul", "Nazgûl");
        specialNames.put("Capital", "Dale Capital");
        specialNames.put("Kings Guard", "King's Guard");
        specialNames.put("Weaver Sting", "Weaver's Sting");
    }

    @Override
    public void generateTranslations(RegistryWrapper.WrapperLookup wrapperLookup, TranslationBuilder translationBuilder) {
        TranslationEntries.blockEntries.forEach(block -> {
            translateBlock(translationBuilder, block);
        });
        translateUnlistedBlocks(translationBuilder);

        TranslationEntries.spawnEggEntries.forEach(spawnEgg -> {
            var path = spawnEgg.getPath();
            if(!path.contains("_spawn_egg"))
                path += "_spawn_egg";

            translationBuilder.add("item." + MiddleEarth.MOD_ID + "." + path, generateName(path));
        });

        TranslationEntries.itemEntries.forEach(item -> {
            translationBuilder.add(item, generateName(Registries.ITEM.getId(item).getPath()));
        });

        TranslationEntries.entityEntries.forEach(entityType -> {
            translationBuilder.add(entityType, generateName(Registries.ENTITY_TYPE.getId(entityType).getPath()));
        });

        BiomeKeyRegistryME.all().forEach(biome -> {
            createTranslation(translationBuilder, "biome", biome.getValue().getPath());
        });

        TranslationEntries.bannerPatternEntries.forEach(name -> {
            createBannerTranslation(translationBuilder, "block", "banner." + name);
        });

        for (MetalTypes metalTypes : MetalTypes.values()){
            createTranslation(translationBuilder, "tooltip", "liquid_" + metalTypes.asString());
        }

        for (BackAttachmentsME cape : BackAttachmentsME.values()){
            createTranslation(translationBuilder, "tooltip", cape.getName());
        }

        for (HelmetAttachmentsME hood : HelmetAttachmentsME.values()){
            createTranslation(translationBuilder, "tooltip", hood.getName());
        }

        for (DispositionType dispositionType : DispositionType.values()){
            createTranslation(translationBuilder, "disposition", dispositionType.name().toLowerCase(Locale.ROOT));
        }

        TranslationEntries.factionEntries.forEach(faction -> {
            createTranslation(translationBuilder, "faction", faction);
        });

        TranslationEntries.npcTypeEntries.forEach(npcData -> {
            createNpcDataTranslation(translationBuilder, "npc_type", npcData);
        });

        TranslationEntries.raceEntries.forEach(race -> {
            createTranslation(translationBuilder, "race", race);
        });

        TranslationEntries.structureManagerEntries.forEach(structureManagerData -> {
            createTranslation(translationBuilder, "structure_manager_data", structureManagerData.getId().getPath());
            for(SpawnNestNodeData spawnNest : structureManagerData.getNpcSpawnNest()) {
                createTranslation(translationBuilder, "structure_nest", spawnNest.getId().getPath());
            }
        });

        TranslationEntries.spawnEntries.forEach(faction -> {
            createTranslation(translationBuilder, "spawn", faction);
        });

        for (InscriptionWord word : InscriptionWord.values()) {
            createTranslation(translationBuilder, "inscription", word.asString());
        }

        Set<String> regionIds = Region.ALL.stream().map(Region::id).collect(Collectors.toSet());
        if (!regionIds.equals(RegionNames.ENGLISH.keySet()))
            throw new IllegalStateException("RegionNames out of step with Region.ALL");
        Region.ALL.forEach(region -> {
            RegionNames.Name english = RegionNames.ENGLISH.get(region.id());
            translationBuilder.add(region.nameKey(), english.name());
            translationBuilder.add(region.subtitleKey(), english.subtitle());
        });

        TranslationEntries.manualEntries.forEach(translationBuilder::add);

        createBannerTranslation(translationBuilder, "item", "round_shield");
        createBannerTranslation(translationBuilder, "item", "heater_shield");
        createBannerTranslation(translationBuilder, "item", "kite_shield");
    }

    public void translateBlock(TranslationBuilder translationBuilder, Block block){
        if (block == null) return;
        translationBuilder.add(block, generateName(Registries.BLOCK.getId(block).getPath()));
        if (block.asItem() == null) return;
        translationBuilder.add(block.asItem(), generateName(Registries.ITEM.getId(block.asItem()).getPath()));
    }

    // Pots, crops, wall variants and blocks whose item is registered apart, the item side has its own entry
    private void translateUnlistedBlocks(TranslationBuilder translationBuilder) {
        Set<Block> listedBlocks = new HashSet<>(TranslationEntries.blockEntries);
        for (Block block : Registries.BLOCK) {
            Identifier id = Registries.BLOCK.getId(block);
            // A key added twice makes datagen fail
            if (!id.getNamespace().equals(MiddleEarth.MOD_ID) || listedBlocks.contains(block)
                    || TranslationEntries.manualEntries.containsKey(block.getTranslationKey()))
                continue;
            // A wall variant shares the item, and so the name, of its standing one
            String path = id.getPath().contains("wall") ? Registries.ITEM.getId(block.asItem()).getPath() : id.getPath();
            translationBuilder.add(block, generateName(path));
        }
    }

    public void createTranslation(TranslationBuilder translationBuilder, String prefix, String suffix){
        String suffixSplit = suffix;
        if (suffix.contains(".")){
            String [] sub = suffix.split("\\.");
            suffixSplit = Arrays.stream(sub).toList().getLast();
        }
        translationBuilder.add(prefix + "." + MiddleEarth.MOD_ID + "." + suffix, generateName(suffixSplit));
    }

    public void createNpcDataTranslation(TranslationBuilder translationBuilder, String prefix, String suffix) {
        StringBuilder generatedName = new StringBuilder();
        if (suffix.contains(".")){
            String [] sub = suffix.split("\\.");
            var splitId = Arrays.stream(sub).toList();

            if(splitId.size() == 3) // Removes the faction when it's a subfaction (Longbeards Erebor Soldier -> Erebor Soldier)
            {
                splitId = Arrays.asList(splitId.get(1), splitId.get(2));
            }

            for(String rawName : splitId){
                if(!generatedName.isEmpty() && (!generatedName.toString().endsWith(" ") || !generatedName.toString().endsWith("-")))
                    generatedName.append(" ");

                generatedName.append(generateName(rawName));
            }
        }

        translationBuilder.add(prefix + "." + MiddleEarth.MOD_ID + "." + suffix, generatedName.toString());
    }

    public void createBannerTranslation(TranslationBuilder translationBuilder, String prefix, String suffix){
        String baseTranslationKey = prefix + "." + MiddleEarth.MOD_ID + "." + suffix;

        translationBuilder.add(baseTranslationKey + ".black", "Black " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".blue", "Blue " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".brown", "Brown " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".cyan", "Cyan " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".gray", "Gray " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".green", "Green " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".light_blue", "Light Blue " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".light_gray", "Light Gray " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".lime", "Lime " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".magenta", "Magenta " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".orange", "Orange " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".pink", "Pink " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".purple", "Purple " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".red", "Red " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".white", "White " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".yellow", "Yellow " + generateName(suffix));
    }

    public String generateName(String registryName) {

        String[] splitName = registryName.split("[_.]");

        for (int i = 0; i < splitName.length; i++) {
            char[] characters = splitName[i].toCharArray();
            characters[0] = Character.toUpperCase(characters[0]);
            splitName[i] = new String(characters);
        }

        String result = String.join(" ", splitName);
        for (Map.Entry<String, String> map : this.specialNames.entrySet()){
            if (result.contains(map.getKey())){
                result = result.replaceAll(map.getKey(), map.getValue());
            }
        }

        result = result.replace(" Of ", " of ");
        result = result.replace(" The ", " the ");

        return result;
    }

}