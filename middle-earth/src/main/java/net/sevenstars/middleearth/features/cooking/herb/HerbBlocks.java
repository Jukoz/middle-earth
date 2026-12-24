package net.sevenstars.middleearth.features.cooking.herb;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.special.plants.PickableWildCropBlock;
import net.sevenstars.middleearth.block.special.plants.WildHarvest;

import java.util.EnumMap;
import java.util.Map;

public class HerbBlocks {
    public static final Map<Herb, Block> CROPS = new EnumMap<>(Herb.class);
    public static final Map<Herb, Block> WILD = new EnumMap<>(Herb.class);

    static {
        for (Herb herb : Herb.values()) {
            if (!herb.grows) continue;
            CROPS.put(herb, NatureBlockRegistryME.registerBlock(herb.id + "_crop", settings -> new HerbCropBlock(settings, herb),
                    AbstractBlock.Settings.copy(Blocks.POTATOES), false));
            WILD.put(herb, NatureBlockRegistryME.registerBlock("wild_" + herb.id,
                    s -> new PickableWildCropBlock(s, WildHarvest.snip(() -> HerbItems.FRESH.get(herb), 2)),
                    AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true));
        }
    }

    // hangs from a ceiling or on a wall; herbs hung on it dry, faster in the smoke of a fire below
    public static final Block DRYING_RACK = DecorativeBlockRegistryME.registerBlockWithItem("drying_rack", DryingRackBlock::new,
            AbstractBlock.Settings.copy(Blocks.OAK_FENCE).nonOpaque().noCollision().strength(0.8F));

    public static final BlockEntityType<DryingRackBlockEntity> DRYING_RACK_ENTITY = BlockEntityRegistryME.register("drying_rack",
            DryingRackBlockEntity::new, DRYING_RACK);
}
