package net.sevenstars.middleearth.features.npcs;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.FactionDataComponent;
import net.sevenstars.middleearth.item.dataComponents.RaceDataComponent;

import java.util.List;

public class NpcItems {
    // A class egg carries its class as a component, the plain egg picks one
    public static final Item NPC_SPAWN_EGG = ItemRegistrar.register("npc_spawn_egg",
            NpcSpawnEggItem::new, new Item.Settings(), null);

    // For builders tagging beds in a template. It glints so it is not taken for a stick, and like the debug stick it never breaks what it is used on
    public static final Item TAG_WAND = ItemRegistrar.register("bed_tag_wand", Item::new,
            new Item.Settings().maxCount(1).component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .component(DataComponentTypes.TOOL, new ToolComponent(List.of(), 1.0f, 0, false)), ItemGroupsME.TOOLS_CONTENTS);

    public static final String RANDOM_NPC_EGG = "npc_random_spawn_egg";
    public static final String RANDOM_NPC_EGG_KEY = MiddleEarth.id(RANDOM_NPC_EGG).toTranslationKey("item");

    public static String translationKey(RegistryKey<NpcClass> npcClass) {
        return npcClass.getValue().withSuffixedPath("_spawn_egg").toTranslationKey("item");
    }

    public static ItemStack npcEgg(RegistryEntry<NpcClass> entry) {
        RegistryKey<NpcClass> key = entry.getKey().orElseThrow();
        NpcClass npcClass = entry.value();
        ItemStack egg = namedEgg(translationKey(key), modelName(key));
        egg.set(NpcComponents.NPC_CLASS, entry);
        egg.set(DataComponentTypesME.FACTION_DATA, new FactionDataComponent(npcClass.faction()));
        egg.set(DataComponentTypesME.RACE_DATA, new RaceDataComponent(npcClass.race().getValue()));
        return egg;
    }

    public static ItemStack randomNpcEgg() {
        return namedEgg(RANDOM_NPC_EGG_KEY, RANDOM_NPC_EGG);
    }

    // The select model's case, and the texture, for a class egg
    public static String modelName(RegistryKey<NpcClass> npcClass) {
        return npcClass.getValue().getPath().replace('.', '_') + "_spawn_egg";
    }

    private static ItemStack namedEgg(String translationKey, String model) {
        ItemStack egg = new ItemStack(NPC_SPAWN_EGG);
        egg.set(DataComponentTypes.ITEM_NAME, Text.translatable(translationKey));
        egg.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of(), List.of(), List.of(model), List.of()));
        return egg;
    }
}
