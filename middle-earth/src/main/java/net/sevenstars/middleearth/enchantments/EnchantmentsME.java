package net.sevenstars.middleearth.enchantments;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.Feature;

/**
 * Middle-earth mod enchantment effects registry
 * <hr>
 */
public class EnchantmentsME {
    public static final RegistryKey<Enchantment> AILMENT_PROTECTION = of("ailment_protection");
    public static final RegistryKey<Enchantment> AULE_BLESSING = of("aule_blessing");
    public static final RegistryKey<Enchantment> BANE_OF_GIANTS = of("bane_of_giants");
    public static final RegistryKey<Enchantment> BEHEADING = of("beheading");
    public static final RegistryKey<Enchantment> CELERITY = of("celerity");
    public static final RegistryKey<Enchantment> FIRST_STRIKE = of("first_strike");
    public static final RegistryKey<Enchantment> GALADRIEL_GIFT = of("galadriel_gift");
    public static final RegistryKey<Enchantment> GOOD_TILLED_EARTH = of("good_tilled_earth");
    public static final RegistryKey<Enchantment> GROUNDED = of("grounded");
    public static final RegistryKey<Enchantment> HARVEST = of("harvest");
    public static final RegistryKey<Enchantment> HEWING = of("hewing");
    public static final RegistryKey<Enchantment> HIGH_STEP = of("high_step");
    public static final RegistryKey<Enchantment> MINER_REACH = of("miner_reach");
    public static final RegistryKey<Enchantment> STEALTHY_TRAIL = of("stealthy_trail");
    public static final RegistryKey<Enchantment> STALWART = of("stalwart");
    public static final RegistryKey<Enchantment> STRIDE = of("stride");
    public static final RegistryKey<Enchantment> TREE_FELLER = of("tree_feller");
    public static final RegistryKey<Enchantment> VANTAGE = of("vantage");
    public static final RegistryKey<Enchantment> YAVANNA_TOUCH = of("yavanna_touch");

    private static RegistryKey<Enchantment> of(String path) {
        Identifier id = MiddleEarth.id(path);
        return RegistryKey.of(RegistryKeys.ENCHANTMENT, id);
    }

    public static int getLevel(World world, RegistryKey<Enchantment> enchantment, ItemStack stack) {
        // On the client the enchantment is missing when the server doesn't have the mod
        return world.getRegistryManager().getOptionalEntry(enchantment)
                .map(entry -> EnchantmentHelper.getLevel(entry, stack)).orElse(0);
    }

    public static void registerModEnchantmentEffects() {
        MiddleEarth.LOGGER.logDebugMsg("Registering EnchantmentEffects for " + MiddleEarth.MOD_ID);
        Feature.load(FarmlandMarks.class);
    }
}
