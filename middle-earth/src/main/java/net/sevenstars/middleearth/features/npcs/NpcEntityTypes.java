package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.sevenstars.middleearth.entity.EntitiesME;

public class NpcEntityTypes {
    public static final EntityType<NpcEntity> NPC = EntitiesME.register("npc", EntityType.Builder.create(NpcEntity::new, SpawnGroup.MISC).dimensions(0.6f, 1.8f)
            // Sits half a block lower on a mount, as the model did
            .vehicleAttachment(-0.5f));
}
