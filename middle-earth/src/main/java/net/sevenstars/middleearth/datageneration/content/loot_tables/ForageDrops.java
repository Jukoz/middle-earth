package net.sevenstars.middleearth.datageneration.content.loot_tables;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.item.ResourceItemsME;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.sevenstars.middleearth.world.biomes.BiomeKeyRegistryME.*;

// What grows where. The first row that fits a biome wins, so realms come before lands and harsh lands before mild ones.
// A biome in no realm forages by its land
public class ForageDrops {
    // An item listed twice is twice as likely
    public record Row(String name, TagKey<Biome> tag, List<ItemConvertible> items) {
    }

    public static final List<Row> ROWS = new ArrayList<>();
    // The biomes each realm's tag holds. Lands use tags that already exist
    public static final Map<TagKey<Biome>, List<RegistryKey<Biome>>> REALM_BIOMES = new LinkedHashMap<>();

    static {
        realm("shire", List.of(
                SHIRE, SHIRE_EDGE, SHIRE_FOREST, SHIRE_HILLS, SHIRE_WOODS),
                Items.BROWN_MUSHROOM, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, NatureBlockRegistryME.WHITE_MUSHROOM, FoodItemsME.STRAWBERRIES, Items.APPLE, NatureBlockRegistryME.WILD_CARROT, NatureBlockRegistryME.WILD_ONION);
        // The golden elanor and pale niphredil of Cerin Amroth, and mallos
        realm("lothlorien", List.of(
                LORIEN_EDGE, LOTHLORIEN, LOTHLORIEN_BLOSSOM, LOTHLORIEN_GLADE),
                NatureBlockRegistryME.ELANOR, NatureBlockRegistryME.NIPHREDIL, NatureBlockRegistryME.MALLOS, FoodItemsME.STRAWBERRIES, Items.SWEET_BERRIES);
        // Evermind grows on the burial mounds of the kings
        realm("rohan", List.of(
                ROHAN, ROHAN_FIELD, ROHAN_FOREST, THE_WOLD, THE_WOLD_WHEAT_FIELD),
                NatureBlockRegistryME.SIMBELMYNE, NatureBlockRegistryME.WILD_WHEAT, NatureBlockRegistryME.WILD_ONION, NatureBlockRegistryME.WILD_CARROT, NatureBlockRegistryME.HEATHER);
        realm("ithilien", List.of(
                ITHILIEN, ITHILIEN_GLADE, ITHILIEN_WASTES, ITHILIEN_WASTES_GLADE),
                NatureBlockRegistryME.ATHELAS, NatureBlockRegistryME.LAVENDER, NatureBlockRegistryME.WILD_GARLIC, NatureBlockRegistryME.WILD_ONION, NatureBlockRegistryME.THISTLE, FoodItemsME.STRAWBERRIES);
        realm("gondor", List.of(
                ANORIEN, ANORIEN_FOOTHILLS, ANORIEN_RIVERSIDE, BELFALAS, BELFALAS_BEACH, BELFALAS_FOREST,
                BELFALAS_HILLS, GONDOR, GONDOR_FOREST, GONDOR_HILL, LAMEDON, LAMEDON_HILLS, LEBENNIN, LEBENNIN_HILLS,
                LEBENNIN_SHORES, LOSSARNACH, LOSSARNACH_CHERRY_BLOSSOM, LOSSARNACH_VALLEY, LOSSARNACH_VALLEY_GREEN,
                LOSSARNACH_VALLEY_ORANGE, LOSSARNACH_VALLEY_RED, LOSSARNACH_VALLEY_YELLOW, OSGILIATH, PELENNOR_FIELDS,
                PELENNOR_WHEAT_FIELD),
                NatureBlockRegistryME.ATHELAS, NatureBlockRegistryME.WILD_WHEAT, NatureBlockRegistryME.WILD_LETTUCE, NatureBlockRegistryME.WILD_ONION, NatureBlockRegistryME.LAVENDER);
        realm("mirkwood", List.of(
                DARK_MIRKWOOD, DARK_MIRKWOOD_EDGE, MIRKWOOD, MIRKWOOD_EDGE, MIRKWOOD_FOOTHILLS, MIRKWOOD_MARSHES,
                MIRKWOOD_MOUNTAINS, MIRKWOOD_MOUNTAINS_BASE, MIRKWOOD_MOUNTAINS_PEAKS, MIRKWOOD_RIVER, MIRKWOOD_SWAMP,
                NORTHERN_MIRKWOOD_MARSHES, NORTHERN_MIRKWOOD_SWAMP),
                Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, NatureBlockRegistryME.GHOSTSHROOM, NatureBlockRegistryME.NETTLES, Items.STICK);
        realm("mordor", List.of(
                EASTERN_NURN, GORGOROTH, GORGOROTH_ASHEN_WOODS, GORGOROTH_DELTA, MORDOR, MORDOR_ASHEN_FOREST,
                MORDOR_HILL, MORDOR_WASTES, MORGUL_FOREST, MORGUL_RIVER, MORGUL_VALE, MOUNT_DOOM, MOUNT_DOOM_PIT,
                NURN, NURN_EDGE, NURN_EDGE_WOODS, NURN_FOREST, NURN_HILL, NURN_RIVER, NURN_SEA, UDUN),
                NatureBlockRegistryME.THISTLE, Items.BONE, Items.DEAD_BUSH);

        land("cave", ConventionalBiomeTags.IS_CAVE, NatureBlockRegistryME.GHOSTSHROOM, NatureBlockRegistryME.WHITE_MUSHROOM, NatureBlockRegistryME.TRUMPET_SHROOM, NatureBlockRegistryME.TUBESHRROM, Items.BROWN_MUSHROOM);
        land("snowy", ConventionalBiomeTags.IS_SNOWY, FoodItemsME.TOUGH_BERRIES, NatureBlockRegistryME.DEAD_HEATHER, Items.STICK);
        land("wasteland", ConventionalBiomeTags.IS_WASTELAND, NatureBlockRegistryME.THISTLE, Items.DEAD_BUSH, Items.BONE);
        land("taiga", ConventionalBiomeTags.IS_TAIGA, Items.SWEET_BERRIES, FoodItemsME.TOUGH_BERRIES, Items.BROWN_MUSHROOM, NatureBlockRegistryME.HEATHER, Items.STICK);
        land("swamp", ConventionalBiomeTags.IS_SWAMP, ResourceItemsME.REEDS, NatureBlockRegistryME.RUSHES, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, NatureBlockRegistryME.WILD_GARLIC);
        land("mountain", ConventionalBiomeTags.IS_MOUNTAIN, FoodItemsME.TOUGH_BERRIES, NatureBlockRegistryME.HEATHER, NatureBlockRegistryME.THISTLE);
        land("desert", ConventionalBiomeTags.IS_DESERT, NatureBlockRegistryME.THISTLE, Items.DEAD_BUSH, Items.CACTUS);
        land("plains", ConventionalBiomeTags.IS_PLAINS, NatureBlockRegistryME.WILD_CARROT, NatureBlockRegistryME.WILD_ONION, NatureBlockRegistryME.WILD_WHEAT, NatureBlockRegistryME.WILD_BEETROOT, NatureBlockRegistryME.WILD_LETTUCE, NatureBlockRegistryME.WILD_FLAX, FoodItemsME.STRAWBERRIES, Items.APPLE);
        land("forest", ConventionalBiomeTags.IS_FOREST, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, Items.SWEET_BERRIES, FoodItemsME.STRAWBERRIES, NatureBlockRegistryME.WILD_GARLIC, NatureBlockRegistryME.NETTLES, Items.STICK);
        land("hill", ConventionalBiomeTags.IS_HILL, NatureBlockRegistryME.HEATHER, NatureBlockRegistryME.THISTLE, NatureBlockRegistryME.WILD_GARLIC, NatureBlockRegistryME.WILD_ONION, FoodItemsME.TOUGH_BERRIES);
        land("river", ConventionalBiomeTags.IS_RIVER, ResourceItemsME.REEDS, NatureBlockRegistryME.RUSHES, NatureBlockRegistryME.WILD_LEEK, Items.BROWN_MUSHROOM);
        land("beach", ConventionalBiomeTags.IS_BEACH, Items.KELP, NatureBlockRegistryME.WILD_LEEK, NatureBlockRegistryME.RUSHES, ResourceItemsME.SWAN_FEATHER);
        land("savanna", ConventionalBiomeTags.IS_SAVANNA, NatureBlockRegistryME.WILD_TOMATO, NatureBlockRegistryME.WILD_BELL_PEPPER, NatureBlockRegistryME.WILD_CUCUMBER, NatureBlockRegistryME.THISTLE);
    }

    private static void realm(String name, List<RegistryKey<Biome>> biomes, ItemConvertible... items) {
        TagKey<Biome> tag = TagKey.of(RegistryKeys.BIOME, MiddleEarth.id("forage/" + name));
        REALM_BIOMES.put(tag, biomes);
        ROWS.add(new Row(name, tag, List.of(items)));
    }

    private static void land(String name, TagKey<Biome> tag, ItemConvertible... items) {
        ROWS.add(new Row(name, tag, List.of(items)));
    }
}
