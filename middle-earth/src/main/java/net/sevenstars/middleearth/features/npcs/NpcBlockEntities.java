package net.sevenstars.middleearth.features.npcs;

import net.minecraft.block.entity.BlockEntityType;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.features.npcs.settlement.MarkerBlockEntity;

public class NpcBlockEntities {
    public static BlockEntityType<MarkerBlockEntity> MARKER = BlockEntityRegistryME.register("structure_marker", MarkerBlockEntity::new,
            NpcBlocks.STRUCTURE_MARKER);
}
