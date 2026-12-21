package net.sevenstars.middleearth.features.cooking;

import net.minecraft.block.entity.BlockEntityType;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.features.cooking.block.plate.PlateBlockEntity;

public class CookingBlockEntities {
    public static BlockEntityType<PlateBlockEntity> PLATE = BlockEntityRegistryME.register("plate", PlateBlockEntity::new,
            CookingBlocks.SILVER_PLATE, CookingBlocks.CERAMIC_PLATE, CookingBlocks.ROTTEN_PLATE);
    public static BlockEntityType<net.sevenstars.middleearth.features.cooking.spit.RoastingSpitBlockEntity> ROASTING_SPIT = BlockEntityRegistryME.register("roasting_spit",
            net.sevenstars.middleearth.features.cooking.spit.RoastingSpitBlockEntity::new, CookingBlocks.ROASTING_SPIT);
    public static BlockEntityType<net.sevenstars.middleearth.features.cooking.pot.CookingPotBlockEntity> COOKING_POT = BlockEntityRegistryME.register("cooking_pot",
            net.sevenstars.middleearth.features.cooking.pot.CookingPotBlockEntity::new, CookingBlocks.CROCKPOT);
    public static BlockEntityType<net.sevenstars.middleearth.features.cooking.brew.KegBlockEntity> KEG = BlockEntityRegistryME.register("keg",
            net.sevenstars.middleearth.features.cooking.brew.KegBlockEntity::new, net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.KEG,
            net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.BIG_KEG);
    public static BlockEntityType<net.sevenstars.middleearth.features.cooking.brew.SetDrinksBlockEntity> SET_DRINKS = BlockEntityRegistryME.register("set_drinks",
            net.sevenstars.middleearth.features.cooking.brew.SetDrinksBlockEntity::new, net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.SET_DRINKS);
}
