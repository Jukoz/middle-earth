package net.sevenstars.middleearth.features.npcs;

import net.minecraft.block.entity.Spawner;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Util;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;

public class NpcSpawnEggItem extends SpawnEggItem {
    public NpcSpawnEggItem(Settings settings) {
        super(settings);
    }

    // A spawner takes only the entity type from an egg, and would spawn any class of the race
    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if(context.getWorld().getBlockEntity(context.getBlockPos()) instanceof Spawner)
            return ActionResult.FAIL;
        return super.useOnBlock(context);
    }

    // The plain egg has no class: any race, and the NPC picks a class of it
    @Override
    public EntityType<?> getEntityType(ItemStack stack) {
        RegistryEntry<NpcClass> npcClass = stack.get(NpcComponents.NPC_CLASS);
        return npcClass == null ? Util.getRandom(NpcEntityTypes.ALL, Random.create()) : npcClass.value().entityType();
    }
}
