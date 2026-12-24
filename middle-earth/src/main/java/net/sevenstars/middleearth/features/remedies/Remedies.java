package net.sevenstars.middleearth.features.remedies;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.UseCooldownComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Herb remedies: the mortar and pestle, the herb paste it grinds, poultices bound from paste and fabric, the Gondorian
 * Healing Salve, and the Mending Wounds they leave behind.
 */
public class Remedies implements Feature {
    private static final Identifier COOLDOWN_GROUP = MiddleEarth.id("remedy");

    public static final ComponentType<List<Identifier>> HERBS = Registry.register(Registries.DATA_COMPONENT_TYPE, MiddleEarth.id("remedy_herbs"),
        ComponentType.<List<Identifier>>builder().codec(Identifier.CODEC.listOf()).packetCodec(Identifier.PACKET_CODEC.collect(PacketCodecs.toList())).build());

    public static final Block MORTAR = BlockRegistrar.register("mortar_and_pestle", MortarBlock::new,
        AbstractBlock.Settings.copy(Blocks.STONE).strength(1.5F, 6.0F).nonOpaque());
    public static final BlockEntityType<MortarBlockEntity> MORTAR_ENTITY = BlockEntityRegistryME.register("mortar_and_pestle", MortarBlockEntity::new, MORTAR);
    public static final Item MORTAR_ITEM = byHand("mortar_and_pestle", s -> new BlockItem(MORTAR, s.useBlockPrefixedTranslationKey()), ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);

    public static final Item HERB_PASTE = ItemRegistrar.register("herb_paste", HerbPasteItem::new, new Item.Settings().maxCount(16), ItemGroupsME.FOOD_CONTENTS);
    public static final Item POULTICE = ItemRegistrar.register("poultice", s -> new RemedyItem(s, false), remedy(), ItemGroupsME.FOOD_CONTENTS);
    // a salve from creative or /give carries athelas alone
    public static final Item SALVE = byHand("healing_house_salve", s -> new RemedyItem(s.maxCount(16)
        .component(DataComponentTypes.USE_COOLDOWN, new UseCooldownComponent(RemedyItem.COOLDOWN / 20F, Optional.of(COOLDOWN_GROUP)))
        .component(HERBS, List.of(MiddleEarth.id("athelas"))), true), ItemGroupsME.FOOD_CONTENTS);

    public static final RegistryEntry<StatusEffect> MENDING_WOUNDS = Registry.registerReference(Registries.STATUS_EFFECT, MiddleEarth.id("mending_wounds"), new MendingWoundsEffect());

    public static final SpecialCraftingRecipe.SpecialRecipeSerializer<PoulticeRecipe> POULTICE_RECIPE = Registry.register(Registries.RECIPE_SERIALIZER,
        MiddleEarth.id("poultice"), new SpecialCraftingRecipe.SpecialRecipeSerializer<>(PoulticeRecipe::new));

    private static final Map<String, String> NAMES = Map.ofEntries(
        Map.entry("rei.middle-earth.category.mortar_and_pestle", "Mortar and Pestle"),
        Map.entry("rei.middle-earth.category.ent_jar", "Ent-jar"),
        Map.entry("rei.middle-earth.mortar.paste", "Up to 3 herbs, empty hand to grind. Each herb counts once."),
        Map.entry("rei.middle-earth.mortar.salve", "Any grind with athelas in it makes the salve."),
        Map.entry("rei.middle-earth.poultice", "Crafting: one paste and one fabric bind %s poultices."),
        Map.entry("rei.middle-earth.ent_jar.deep_root_ent_draught", "A full jar in Fangorn under leaves or logs, after two days."),
        Map.entry("rei.middle-earth.ent_jar.clear_spring_ent_draught", "A full jar in Fangorn under open sky, after two days."),
        Map.entry("block.middle-earth.mortar_and_pestle", "Mortar and Pestle"),
        Map.entry("item.middle-earth.healing_house_salve", "Gondorian Healing Salve"),
        Map.entry("effect.middle-earth.mending_wounds", "Mending Wounds"),
        Map.entry("tooltip.middle-earth.remedy.heals", "Heals more at once"),
        Map.entry("tooltip.middle-earth.remedy.mends", "Mends faster"),
        Map.entry("tooltip.middle-earth.remedy.clears", "Clears %s"));

    private static Item.Settings remedy() {
        return new Item.Settings().maxCount(16).component(DataComponentTypes.USE_COOLDOWN,
            new UseCooldownComponent(RemedyItem.COOLDOWN / 20F, Optional.of(COOLDOWN_GROUP)));
    }

    // registered by hand where the generated name would be wrong
    private static Item byHand(String name, Function<Item.Settings, Item> factory, List<net.minecraft.item.ItemStack> group) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, MiddleEarth.id(name));
        Item item = Registry.register(Registries.ITEM, key, factory.apply(new Item.Settings().registryKey(key)));
        if (item instanceof BlockItem block) Item.BLOCK_ITEMS.put(block.getBlock(), item);
        group.add(item.getDefaultStack());
        return item;
    }

    @Override
    public void register() {
        NAMES.forEach(TranslationEntries.manualEntries::put);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (taken > 0) MendingWoundsEffect.hurt(entity);
        });
    }
}
