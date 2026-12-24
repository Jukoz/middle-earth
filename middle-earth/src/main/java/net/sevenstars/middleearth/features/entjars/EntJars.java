package net.sevenstars.middleearth.features.entjars;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.gen.structure.StructureType;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.Map;

/**
 * The Ent-houses of Fangorn and their jars: the Ent-jar block, the two Ent-draughts it brews (data brews), their
 * Ent-grown and Refreshed effects, and the code-built Ent-house structure, Wellinghall included.
 */
public class EntJars implements Feature {
    public static final Block ENT_JAR = BlockRegistrar.register("ent_jar", EntJarBlock::new,
        AbstractBlock.Settings.copy(Blocks.STONE).strength(2.0F, 6.0F).nonOpaque()
            .luminance(state -> state.get(EntJarBlock.CONTENT) != EntJarBlock.Content.WATER && state.get(EntJarBlock.LEVEL) > 0 ? 5 : 0));
    // registered by hand: the generated item name would clash with the block's own "Ent-jar"
    public static final Item ENT_JAR_ITEM = blockItem();
    public static final BlockEntityType<EntJarBlockEntity> ENT_JAR_ENTITY = BlockEntityRegistryME.register("ent_jar", EntJarBlockEntity::new, ENT_JAR);

    public static final RegistryEntry<StatusEffect> ENT_GROWN = Registry.registerReference(Registries.STATUS_EFFECT,
        MiddleEarth.id("ent_grown"), new EntGrownEffect());
    public static final RegistryEntry<StatusEffect> REFRESHED = Registry.registerReference(Registries.STATUS_EFFECT,
        MiddleEarth.id("refreshed"), new StatusEffect(StatusEffectCategory.BENEFICIAL, 0xB8D97A) { });

    public static final StructureType<EntHouseStructure> ENT_HOUSE = () -> EntHouseStructure.CODEC;

    private static final Map<String, String> NAMES = Map.of(
        "block.middle-earth.ent_jar", "Ent-jar",
        "effect.middle-earth.ent_grown", "Ent-grown",
        "effect.middle-earth.refreshed", "Refreshed",
        "brew.middle-earth.deep_root_ent_draught", "Deep-root Ent-draught",
        "brew.middle-earth.clear_spring_ent_draught", "Clear-spring Ent-draught");

    private static Item blockItem() {
        var key = net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.ITEM, MiddleEarth.id("ent_jar"));
        Item item = Registry.register(Registries.ITEM, key, new BlockItem(ENT_JAR, new Item.Settings().useBlockPrefixedTranslationKey().registryKey(key)));
        Item.BLOCK_ITEMS.put(ENT_JAR, item);
        ItemGroupsME.DECORATIVES_BLOCKS_CONTENT.add(item.getDefaultStack());
        return item;
    }

    @Override
    public void register() {
        NAMES.forEach(TranslationEntries.manualEntries::put);
        Registry.register(Registries.STRUCTURE_TYPE, MiddleEarth.id("ent_house"), ENT_HOUSE);
        EntHousePiece.register();
    }
}
