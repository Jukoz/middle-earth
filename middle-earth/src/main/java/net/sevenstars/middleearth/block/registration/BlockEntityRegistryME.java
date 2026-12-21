package net.sevenstars.middleearth.block.registration;

import net.sevenstars.middleearth.block.special.skull.OrcSkullBlockEntity;
import net.sevenstars.middleearth.features.storage.StorageBlocks;


import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.beds.CustomBedBlockEntity;
import net.sevenstars.middleearth.block.special.fireBlocks.*;
import net.sevenstars.middleearth.features.cooking.block.plate.PlateBlockEntity;
import net.sevenstars.middleearth.features.storage.block.reinforcedChest.ReinforcedChestBlockEntity;
import net.sevenstars.middleearth.features.storage.block.sack.SackBlockEntity;
import net.sevenstars.middleearth.block.special.skull.OldSkullBlockEntity;
import net.sevenstars.middleearth.block.special.structureManager.StructureManagerBlockEntity;
import net.sevenstars.middleearth.block.special.structureManager.marker.StructureMarkerBlockEntity;
import net.sevenstars.middleearth.features.storage.block.wood_pile.WoodPileBlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.registries.RegistryAliasesME;
import net.sevenstars.middleearth.block.special.beamlamp.BeamLampBlockEntity;
import net.sevenstars.middleearth.block.special.lapidarytable.LapidaryTableBlockEntity;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlockEntity;
import net.sevenstars.middleearth.block.special.ringlore.RingLoreGroundTomeBlockEntity;

public class BlockEntityRegistryME {
    public static BlockEntityType<LapidaryTableBlockEntity> LAPIDARY_TABLE = register("lapidary_table",
            LapidaryTableBlockEntity::new, DecorativeBlockRegistryME.LAPIDARY_TABLE);
    public static BlockEntityType<BeamLampBlockEntity> BEAM_LAMP = register("beam_lamp",
            BeamLampBlockEntity::new,
            DecorativeBlockRegistryME.CITRINE_BULLSEYE_LAMP, DecorativeBlockRegistryME.MIRDAIN_BEAM_LAMP);
    public static BlockEntityType<RingLoreGroundTomeBlockEntity> RING_LORE_GROUND_TOME = register("ring_lore_ground_tome",
            RingLoreGroundTomeBlockEntity::new, DecorativeBlockRegistryME.RING_LORE_GROUND_TOME);
    public static BlockEntityType<RefineryHearthBlockEntity> REFINERY_HEARTH = register("refinery_hearth",
            RefineryHearthBlockEntity::new, DecorativeBlockRegistryME.REFINERY_HEARTH);
    public static BlockEntityType<StructureManagerBlockEntity> STRUCTURE_MANAGER = register("structure_manager", StructureManagerBlockEntity::new,
            DecorativeBlockRegistryME.STRUCTURE_MANAGER,
            DecorativeBlockRegistryME.ORC_STRUCTURE_MANAGER);
    public static BlockEntityType<StructureManagerBlockEntity> ORC_STRUCTURE_MANAGER = register("orc_structure_manager", StructureManagerBlockEntity::new,
            DecorativeBlockRegistryME.ORC_STRUCTURE_MANAGER);
    public static BlockEntityType<StructureMarkerBlockEntity> STRUCTURE_MARKER = register("structure_marker", StructureMarkerBlockEntity::new,
            DecorativeBlockRegistryME.STRUCTURE_MARKER);


    public static BlockEntityType<OldSkullBlockEntity> OLD_SKULL = register("old_skull", OldSkullBlockEntity::new, DecorativeBlockRegistryME.OLD_SKULL);
    public static BlockEntityType<OrcSkullBlockEntity> ORC_SKULL = register("orc_skull", OrcSkullBlockEntity::new, DecorativeBlockRegistryME.ORC_SKULL);
    public static BlockEntityType<net.sevenstars.middleearth.block.special.remains.RemainsBlockEntity> SKELETON = register("skeleton",
            (pos, state) -> new net.sevenstars.middleearth.block.special.remains.RemainsBlockEntity(BlockEntityRegistryME.SKELETON, pos, state),
            DecorativeBlockRegistryME.SKELETON, DecorativeBlockRegistryME.ORC_SKELETON);


    /*public static BlockEntityType<CrockpotBlockEntity> CROCKPOT = register("crockpot", CrockpotBlockEntity::new,
            ModDecorativeBlocks.CERAMIC_CROCKPOT,
            ModDecorativeBlocks.CROCKPOT);*/
    public static BlockEntityType<BrazierBlockEntity> BIG_BRAZIER = register("big_brazier", BrazierBlockEntity::new,
            DecorativeBlockRegistryME.BIG_BRAZIER);
    public static BlockEntityType<SmallBrazierBlockEntity> SMALL_BRAZIER = register("small_brazier", SmallBrazierBlockEntity::new,
            DecorativeBlockRegistryME.SMALL_BRAZIER);
    public static BlockEntityType<GildedBrazierBlockEntity> GILDED_BIG_BRAZIER = register("gilded_big_brazier", GildedBrazierBlockEntity::new,
            DecorativeBlockRegistryME.GILDED_BIG_BRAZIER);
    public static BlockEntityType<GildedSmallBrazierBlockEntity> GILDED_SMALL_BRAZIER = register("gilded_small_brazier", GildedSmallBrazierBlockEntity::new,
            DecorativeBlockRegistryME.GILDED_SMALL_BRAZIER);
    public static BlockEntityType<FireBowlBlockEntity> FIRE_BOWL = register("fire_bowl", FireBowlBlockEntity::new,
            DecorativeBlockRegistryME.FIRE_BOWL);
    public static BlockEntityType<BonfireBlockEntity> BONFIRE = register("bonfire", BonfireBlockEntity::new,
            DecorativeBlockRegistryME.BONFIRE);
    public static BlockEntityType<ChimneyBlockEntity> CHIMNEY = register("chimney", ChimneyBlockEntity::new,
            DecorativeBlockRegistryME.CHIMNEY);
    public static BlockEntityType<CustomBedBlockEntity> BED = register("bed", CustomBedBlockEntity::new,
            DecorativeBlockRegistryME.FANCY_BED,
            DecorativeBlockRegistryME.FUR_BED,
            DecorativeBlockRegistryME.STRAW_BED);

    public static void registerBlockEntities() {
        BlockEntityType.BARREL.addSupportedBlock(StorageBlocks.SMALL_CRATE);
        BlockEntityType.BARREL.addSupportedBlock(StorageBlocks.THIN_BARREL);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.AMPHORA);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.BROWN_AMPHORA);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.BROWN_JUG);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.GRAY_POT);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.LARGE_JUG);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.GRAY_VASE);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.DWARVEN_VASE);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.BROWN_JAR);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.CLAY_JAR);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.GRAY_JAR);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.BROWN_FAT_POT);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.FAT_POT);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.GRAY_FAT_POT);
        BlockEntityType.DECORATED_POT.addSupportedBlock(DecorativeBlockRegistryME.POT_OF_GOLD);

        BlockEntityType.LECTERN.addSupportedBlock(DecorativeBlockRegistryME.STONE_LECTERN);
        BlockEntityType.CHISELED_BOOKSHELF.addSupportedBlock(DecorativeBlockRegistryME.CHISELED_DOLOMITE_BOOKSHELF);

        BlockEntityType.TRIAL_SPAWNER.addSupportedBlock(DecorativeBlockRegistryME.BRIGAND_TRIAL_SPAWNER);
        BlockEntityType.TRIAL_SPAWNER.addSupportedBlock(DecorativeBlockRegistryME.SPIDER_TRIAL_SPAWNER);
        BlockEntityType.VAULT.addSupportedBlock(DecorativeBlockRegistryME.BRIGAND_VAULT);
        BlockEntityType.VAULT.addSupportedBlock(DecorativeBlockRegistryME.SPIDER_VAULT);
        BlockEntityType.TRIAL_SPAWNER.addSupportedBlock(DecorativeBlockRegistryME.BARROW_SARCOPHAGUS_SPAWNER);
        BlockEntityType.VAULT.addSupportedBlock(DecorativeBlockRegistryME.BARROW_VAULT);
    }

    public static <T extends BlockEntity> BlockEntityType<T> register(String name,
                                                                       FabricBlockEntityTypeBuilder.Factory<? extends T> entityFactory,
                                                                       Block... blocks) {
        Identifier id = Identifier.of(MiddleEarth.MOD_ID, name);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.BLOCK_ENTITY_TYPE, name));

        return Registry.register(Registries.BLOCK_ENTITY_TYPE, id, FabricBlockEntityTypeBuilder.<T>create(entityFactory, blocks).build());
    }
}
