package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Util;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;

public class NpcSpawnEggItem extends SpawnEggItem {
    public NpcSpawnEggItem(Settings settings) {
        super(settings);
    }

    // The plain egg has no class: any race, and the NPC picks a class of it
    @Override
    public EntityType<?> getEntityType(ItemStack stack) {
        RegistryEntry<NpcClass> npcClass = stack.get(NpcComponents.NPC_CLASS);
        return npcClass == null ? Util.getRandom(NpcEntityTypes.ALL, Random.create()) : npcClass.value().entityType();
    }
}
