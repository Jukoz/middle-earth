package net.sevenstars.middleearth.features.npcs;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.util.Util;
import net.minecraft.util.math.random.Random;

public class NpcSpawnEggItem extends SpawnEggItem {
    public NpcSpawnEggItem(Settings settings) {
        super(settings);
    }

    // The random egg names no entity: any race, and the NPC picks a type of it
    @Override
    public EntityType<?> getEntityType(ItemStack stack) {
        return stack.contains(DataComponentTypes.ENTITY_DATA) ? super.getEntityType(stack) : Util.getRandom(NpcEntityTypes.ALL, Random.create());
    }
}
