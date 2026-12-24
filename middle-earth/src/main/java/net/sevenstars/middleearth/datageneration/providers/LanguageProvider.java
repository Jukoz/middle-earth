package net.sevenstars.middleearth.datageneration.providers;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.block.special.structureManager.marker.MarkerKind;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.sevenstars.middleearth.datageneration.content.GemTranslations;
import net.sevenstars.middleearth.datageneration.content.RingTranslations;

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
        specialNames.put("Taur Nu Fuin", "Taur-nu-Fuin");
        specialNames.put("Numenorean", "Númenórean");
        specialNames.put("Feanorian", "Fëanorean");
        specialNames.put("Uruk Hai", "Uruk-Hai");
        specialNames.put("Burzum Steel", "Búrzum-Steel");
        specialNames.put("Burzum", "Búrzum");
        specialNames.put("Edhel Steel", "Edhel-Steel");
        specialNames.put("Khazad Steel", "Khazâd-Steel");
        specialNames.put("Thikil Mahalul", "Thikil-Mahalul");
        specialNames.put("Druwaith", "Drúwaith");
        specialNames.put("Delduwath", "Deldúwath");
        specialNames.put("Thon Veleg", "Thôn Veleg");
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
        specialNames.put("Hobbit Barbers Kit", "Hobbit Barber's Kit");
        specialNames.put("Mannish Barbers Set", "Mannish Barber's Set");
        specialNames.put("Coal Forge", "Forge Hearth");
        specialNames.put("Crucible Tongs", "Locking Crucible Tongs");
        specialNames.put("Noldorin Statue Aged", "Aged Noldorin Statue");
        specialNames.put("Feanorian Star Brooch", "Fëanorean Star Brooch");
        specialNames.put("Noldorin Statue Cracked", "Cracked Noldorin Statue");
        specialNames.put("Noldorin Statue Mossy", "Mossy Noldorin Statue");
        specialNames.put("Noldorin Statue Ruined", "Ruined Noldorin Statue");
        specialNames.put("Sea Buckthorn Berries", "Buckthorn Berries");
    }

    @Override
    public void generateTranslations(RegistryWrapper.WrapperLookup wrapperLookup, TranslationBuilder translationBuilder) {
        TranslationEntries.blockEntries.forEach(block -> {
            translateBlock(translationBuilder, block);
        });

        TranslationEntries.spawnEggEntries.forEach(spawnEgg -> {
            var path = spawnEgg.getPath();
            if(!path.contains("_spawn_egg"))
                path += "_spawn_egg";

            translationBuilder.add("item." + MiddleEarth.MOD_ID + "." + path, generateName(path));
        });

        // The job replaces the noun: Shire Baker, Rohan Herdsman
        NpcJobs.all().forEach(job -> {
            String path = job.getValue().getPath();
            translationBuilder.add("npc_role." + MiddleEarth.MOD_ID + "." + path, "%s " + generateName(path));
        });

        TranslationEntries.itemEntries.forEach(item -> {
            translationBuilder.add(item, generateName(Registries.ITEM.getId(item).getPath()));
        });

        TranslationEntries.entityEntries.forEach(entityType -> {
            translationBuilder.add(entityType, generateName(Registries.ENTITY_TYPE.getId(entityType).getPath()));
        });

        TranslationEntries.biomeEntries.forEach(name -> {
            translationBuilder.add("biome." + MiddleEarth.MOD_ID + "." + name, generateName(name));
        });

        TranslationEntries.bannerPatternEntries.forEach(name -> {
            createBannerTranslation(translationBuilder, "block", "banner." + name);
        });

        for (BackAttachmentsME cape : BackAttachmentsME.values()){
            createTranslation(translationBuilder, "tooltip", cape.getName());
        }

        for (HelmetAttachmentsME hood : HelmetAttachmentsME.values()){
            createTranslation(translationBuilder, "tooltip", hood.getName());
        }

        for (DispositionType dispositionType : DispositionType.values()){
            createTranslation(translationBuilder, "disposition", dispositionType.name().toLowerCase(java.util.Locale.ROOT));
        }

        TranslationEntries.factionEntries.forEach(faction -> {
            createTranslation(translationBuilder, "faction", faction);
        });

        TranslationEntries.npcClassEntries.forEach(npcData -> {
            createNpcDataTranslation(translationBuilder, "npc_type", npcData);
        });

        TranslationEntries.raceEntries.forEach(race -> {
            createTranslation(translationBuilder, "race", race);
        });

        TranslationEntries.structureManagerEntries.forEach(structureManagerData -> {
            createTranslation(translationBuilder, "structure_manager_data", structureManagerData.getId().getPath());
        });

        for(MarkerKind kind : MarkerKind.values()) {
            createTranslation(translationBuilder, "structure_marker", kind.asString());
        }

        TranslationEntries.spawnEntries.forEach(faction -> {
            createTranslation(translationBuilder, "spawn", faction);
        });

        TranslationEntries.inscriptionEntries.forEach(inscription -> {
            createTranslation(translationBuilder, "inscription", inscription);
        });

        TranslationEntries.manualEntries.forEach(translationBuilder::add);
        net.sevenstars.middleearth.datageneration.content.AppearanceTranslations.ENTRIES.forEach(translationBuilder::add);
        GemTranslations.ENTRIES.forEach(translationBuilder::add);
        RingTranslations.ENTRIES.forEach(translationBuilder::add);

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
        translationBuilder.add(baseTranslationKey + ".light_gray", "light Gray " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".lime", "Lime " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".magenta", "Magenta " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".orange", "Orange " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".pink", "Pink " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".purple", "Purple " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".red", "Red " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".white", "White " + generateName(suffix));
        translationBuilder.add(baseTranslationKey + ".yellow", "yellow " + generateName(suffix));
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

        result = result.replace(" Flecked ", "-flecked ");
        result = result.replace(" Of ", " of ");
        result = result.replace(" The ", " the ");

        return result;
    }

}