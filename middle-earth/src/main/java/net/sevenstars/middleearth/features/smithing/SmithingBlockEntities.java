package net.sevenstars.middleearth.features.smithing;

import net.minecraft.block.entity.BlockEntityType;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleVesselBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.stoneanvil.StoneAnvilBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.castingbench.CastingBenchBlockEntity;

public class SmithingBlockEntities {
    public static BlockEntityType<ForgeBlockEntity> FORGE = BlockEntityRegistryME.register("forge", ForgeBlockEntity::new,
            SmithingBlocks.FORGE, SmithingBlocks.DWARVEN_FORGE, SmithingBlocks.ELVEN_FORGE, SmithingBlocks.ORCISH_FORGE);
    public static BlockEntityType<CoalForgeBlockEntity> COAL_FORGE =
            BlockEntityRegistryME.register("coal_forge", CoalForgeBlockEntity::new,
            SmithingBlocks.COAL_FORGE);
    public static BlockEntityType<CrucibleBlockEntity> FOUNDRY = BlockEntityRegistryME.register("foundry", CrucibleBlockEntity::new,
            SmithingBlocks.FOUNDRY, SmithingBlocks.DWARVEN_FOUNDRY, SmithingBlocks.ELVEN_FOUNDRY, SmithingBlocks.ORCISH_FOUNDRY);
    public static BlockEntityType<CrucibleVesselBlockEntity> CRUCIBLE = BlockEntityRegistryME.register("crucible", CrucibleVesselBlockEntity::new,
            SmithingBlocks.CRUCIBLE);
    public static BlockEntityType<CastingBenchBlockEntity> CASTING_BENCH = BlockEntityRegistryME.register("casting_bench", CastingBenchBlockEntity::new,
            SmithingBlocks.CASTING_BENCH);
    public static BlockEntityType<StoneAnvilBlockEntity> STONE_ANVIL = BlockEntityRegistryME.register("stone_anvil", StoneAnvilBlockEntity::new,
            SmithingBlocks.STONE_ANVIL);
    public static BlockEntityType<ShapingAnvilBlockEntity> TREATED_ANVIL = BlockEntityRegistryME.register("treated_anvil", ShapingAnvilBlockEntity::new,
            SmithingBlocks.TREATED_ANVIL,
            SmithingBlocks.DWARVEN_TREATED_ANVIL,
            SmithingBlocks.ELVEN_TREATED_ANVIL,
            SmithingBlocks.ORCISH_TREATED_ANVIL);
    public static BlockEntityType<net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeBlockEntity> LARGE_FORGE = BlockEntityRegistryME.register("large_forge",
            net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeBlockEntity::new, SmithingBlocks.LARGE_FORGE);
    public static BlockEntityType<BellowsBlockEntity> BELLOWS = BlockEntityRegistryME.register("bellows", BellowsBlockEntity::new,
            SmithingBlocks.BELLOWS);
}
