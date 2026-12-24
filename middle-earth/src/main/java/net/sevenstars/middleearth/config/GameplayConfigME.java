package net.sevenstars.middleearth.config;

import com.mojang.datafixers.util.Pair;
import net.sevenstars.api.config.ConfigProvider;
import net.sevenstars.api.config.SimpleConfig;
import net.sevenstars.middleearth.MiddleEarth;

/**
 * Gameplay numbers a server can tune: brewing, cooking, smithing, coins and deep creature spawns. Values are read
 * when used, so /middle_earth config reload applies them, except the keg sizes, which are set when blocks register.
 * Players get the server's values when they join and after a reload (see {@link GameplayConfigSync}).
 */
public class GameplayConfigME {
    public static SimpleConfig CONFIG;
    private static final String PATH = MiddleEarth.MOD_ID + "/config-gameplay";
    private static ConfigProvider configs;

    // Brewing
    /** Days a brew ages in a keg before it is fine. */
    public static int BREW_FINE_DAYS = 36;
    /** Days a brew ages in a keg before it is fully aged. */
    public static int BREW_AGED_DAYS = 72;
    /** Days a Dorwinion white ages before it sparkles. */
    public static int SPARKLING_DAYS = 12;
    /** Servings a keg holds. Needs a restart. */
    public static int KEG_SERVINGS = 12;
    /** Servings a big keg holds. Needs a restart. */
    public static int BIG_KEG_SERVINGS = 48;
    /** Highest Merry level drinking can reach (4 is Merry V). */
    public static int MERRY_MAX_LEVEL = 4;
    /** Seconds Merry lasts at its lowest level. */
    public static int MERRY_SECONDS = 45;
    /** Extra seconds of Merry per level. */
    public static int MERRY_SECONDS_PER_LEVEL = 15;
    /** Seconds after a Dorwinion wine in which another makes you drowsy. */
    public static int DORWINION_HEADY_SECONDS = 120;
    /** Seconds Drowsy lasts. */
    public static int DROWSY_SECONDS = 60;
    /** Seconds you nod off for when drinking Dorwinion wine while drowsy. */
    public static int NOD_OFF_SECONDS = 4;

    // Cooking
    /** Seconds a crockpot takes to cook once warm. */
    public static int POT_COOK_SECONDS = 20;
    /** Seconds a bunch takes to dry on a rack in open air; a fire below makes it four times faster. */
    public static int DRYING_SECONDS = 1200;

    // Smithing
    /** Seconds a Foundry or Large Forge takes to melt one round, before bellows and racial speed. */
    public static int CRUCIBLE_MELT_SECONDS = 60;
    /** Ingots of molten metal a crucible holds. */
    public static int CRUCIBLE_INGOTS = 64;

    // Coins
    /** Copper coins in a silver coin. */
    public static int COPPER_PER_SILVER = 12;
    /** Silver coins in a gold coin. */
    public static int SILVER_PER_GOLD = 20;

    // Deep creatures
    /** Should deep creatures and cave fish spawn below the Misty Mountains? */
    public static boolean DEEP_CREATURES = true;
    /** Most deep creatures around one player. */
    public static int DEEP_CREATURE_CAP = 6;
    /** Most cave fish around one player. */
    public static int DEEP_FISH_CAP = 8;
    /** Blocks from a player that deep creatures and fish spawn within. */
    public static int DEEP_SPAWN_RADIUS = 40;
    /** Blocks between Lung Krakens. */
    public static int KRAKEN_SPACING = 70;
    /** In-game days before a lake's slain kraken comes back; 0 means never. */
    public static int KRAKEN_RESPAWN_DAYS = 7;

    /** Loads the file once; later calls do nothing. */
    public static void load() {
        if (CONFIG == null) registerConfigs();
    }

    public static void registerConfigs() {
        configs = new ConfigProvider();
        createConfigs();
        CONFIG = SimpleConfig.of(PATH).provider(configs).request();
        assignConfigs();
    }

    public static void registerOrRefreshLocalization() {
        if (CONFIG == null) {
            registerConfigs();
        }
        configs = new ConfigProvider();
        createConfigs();
        CONFIG.refreshComments(configs);
        assignConfigs();
    }

    private static void add(String description, String key, Object value) {
        configs.addDescription(description);
        configs.addKeyValuePair(new Pair<>(key, value), value instanceof Boolean ? "boolean" : "int");
    }

    private static void createConfigs() {
        configs.addSection("Middle-earth gameplay");
        configs.addComment("Times are in seconds unless the name says days. Aging days are Middle-earth days.");
        configs.addLineJump();

        configs.addComment("Brewing");
        add("Days a brew ages in a keg before it is fine.", "brewFineDays", 36);
        add("Days a brew ages in a keg before it is fully aged.", "brewAgedDays", 72);
        add("Days a Dorwinion white ages before it sparkles.", "sparklingDays", 12);
        add("Servings a keg holds. Needs a restart.", "kegServings", 12);
        add("Servings a big keg holds. Needs a restart.", "bigKegServings", 48);
        add("Highest Merry level drinking can reach (4 is Merry V).", "merryMaxLevel", 4);
        add("Seconds Merry lasts at its lowest level.", "merrySeconds", 45);
        add("Extra seconds of Merry per level.", "merrySecondsPerLevel", 15);
        add("Seconds after a Dorwinion wine in which another makes you drowsy.", "dorwinionHeadySeconds", 120);
        add("Seconds Drowsy lasts.", "drowsySeconds", 60);
        add("Seconds you nod off for when drinking Dorwinion wine while drowsy.", "nodOffSeconds", 4);
        configs.addLineJump();

        configs.addComment("Cooking");
        add("Seconds a crockpot takes to cook once warm.", "potCookSeconds", 20);
        add("Seconds a bunch takes to dry on a rack in open air. A fire below makes it four times faster.", "dryingSeconds", 1200);
        configs.addLineJump();

        configs.addComment("Smithing");
        add("Seconds a Foundry or Large Forge takes to melt one round, before bellows and racial speed.", "crucibleMeltSeconds", 60);
        add("Ingots of molten metal a crucible holds.", "crucibleIngots", 64);
        configs.addLineJump();

        configs.addComment("Coins");
        add("Copper coins in a silver coin.", "copperPerSilver", 12);
        add("Silver coins in a gold coin.", "silverPerGold", 20);
        configs.addLineJump();

        configs.addComment("Deep creatures");
        add("Should deep creatures and cave fish spawn below the Misty Mountains?", "deepCreatures", true);
        add("Most deep creatures around one player.", "deepCreatureCap", 6);
        add("Most cave fish around one player.", "deepFishCap", 8);
        add("Blocks from a player that deep creatures and fish spawn within (17 or more).", "deepSpawnRadius", 40);
        add("Blocks between Lung Krakens.", "krakenSpacing", 70);
        add("In-game days before a lake's slain kraken comes back (0 for never).", "krakenRespawnDays", 7);
    }

    private static int atLeast(String key, int def, int min) {
        return Math.max(min, CONFIG.getOrDefault(key, def));
    }

    private static void assignConfigs() {
        BREW_FINE_DAYS = atLeast("brewFineDays", 36, 0);
        BREW_AGED_DAYS = atLeast("brewAgedDays", 72, BREW_FINE_DAYS);
        SPARKLING_DAYS = atLeast("sparklingDays", 12, 0);
        KEG_SERVINGS = atLeast("kegServings", 12, 1);
        BIG_KEG_SERVINGS = atLeast("bigKegServings", 48, 1);
        MERRY_MAX_LEVEL = atLeast("merryMaxLevel", 4, 0);
        MERRY_SECONDS = atLeast("merrySeconds", 45, 1);
        MERRY_SECONDS_PER_LEVEL = atLeast("merrySecondsPerLevel", 15, 0);
        DORWINION_HEADY_SECONDS = atLeast("dorwinionHeadySeconds", 120, 1);
        DROWSY_SECONDS = atLeast("drowsySeconds", 60, 1);
        NOD_OFF_SECONDS = atLeast("nodOffSeconds", 4, 0);

        POT_COOK_SECONDS = atLeast("potCookSeconds", 20, 1);
        DRYING_SECONDS = atLeast("dryingSeconds", 1200, 1);

        CRUCIBLE_MELT_SECONDS = atLeast("crucibleMeltSeconds", 60, 1);
        CRUCIBLE_INGOTS = atLeast("crucibleIngots", 64, 1);

        COPPER_PER_SILVER = atLeast("copperPerSilver", 12, 1);
        SILVER_PER_GOLD = atLeast("silverPerGold", 20, 1);

        DEEP_CREATURES = CONFIG.getOrDefault("deepCreatures", true);
        DEEP_CREATURE_CAP = atLeast("deepCreatureCap", 6, 0);
        DEEP_FISH_CAP = atLeast("deepFishCap", 8, 0);
        DEEP_SPAWN_RADIUS = atLeast("deepSpawnRadius", 40, 17);
        KRAKEN_SPACING = atLeast("krakenSpacing", 70, 1);
        KRAKEN_RESPAWN_DAYS = atLeast("krakenRespawnDays", 7, 0);

        MiddleEarth.LOGGER.logDebugMsg("All gameplay configs (" + configs.getConfigsList().size() + ") have been set properly");
    }

    /** Re-reads this machine's own file without telling anyone. */
    public static void reloadLocal() {
        if (CONFIG == null) {
            registerConfigs();
            return;
        }
        CONFIG.reload();
        assignConfigs();
    }

    /** /middle_earth config reload */
    public static void reload() {
        reloadLocal();
        GameplayConfigSync.syncAll();
    }

    /** /middle_earth config reset */
    public static void reset() {
        if (CONFIG != null) {
            CONFIG.delete();
        }
        registerConfigs();
        GameplayConfigSync.syncAll();
    }

    /** Every value in a fixed order, for the join packet. */
    public static int[] toArray() {
        return new int[]{BREW_FINE_DAYS, BREW_AGED_DAYS, SPARKLING_DAYS, KEG_SERVINGS, BIG_KEG_SERVINGS,
                MERRY_MAX_LEVEL, MERRY_SECONDS, MERRY_SECONDS_PER_LEVEL, DORWINION_HEADY_SECONDS, DROWSY_SECONDS, NOD_OFF_SECONDS,
                POT_COOK_SECONDS, DRYING_SECONDS, CRUCIBLE_MELT_SECONDS, CRUCIBLE_INGOTS, COPPER_PER_SILVER, SILVER_PER_GOLD,
                DEEP_CREATURES ? 1 : 0, DEEP_CREATURE_CAP, DEEP_FISH_CAP, DEEP_SPAWN_RADIUS, KRAKEN_SPACING};
    }

    /** Takes the server's values on the client; ignored if the layout doesn't match. */
    public static boolean fromArray(int[] v) {
        if (v.length != 22) return false;
        BREW_FINE_DAYS = v[0];
        BREW_AGED_DAYS = v[1];
        SPARKLING_DAYS = v[2];
        KEG_SERVINGS = v[3];
        BIG_KEG_SERVINGS = v[4];
        MERRY_MAX_LEVEL = v[5];
        MERRY_SECONDS = v[6];
        MERRY_SECONDS_PER_LEVEL = v[7];
        DORWINION_HEADY_SECONDS = v[8];
        DROWSY_SECONDS = v[9];
        NOD_OFF_SECONDS = v[10];
        POT_COOK_SECONDS = v[11];
        DRYING_SECONDS = v[12];
        CRUCIBLE_MELT_SECONDS = v[13];
        CRUCIBLE_INGOTS = v[14];
        COPPER_PER_SILVER = v[15];
        SILVER_PER_GOLD = v[16];
        DEEP_CREATURES = v[17] != 0;
        DEEP_CREATURE_CAP = v[18];
        DEEP_FISH_CAP = v[19];
        DEEP_SPAWN_RADIUS = v[20];
        KRAKEN_SPACING = v[21];
        return true;
    }
}
