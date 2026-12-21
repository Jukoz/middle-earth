package net.sevenstars.middleearth.config;

import com.mojang.datafixers.util.Pair;
import net.sevenstars.api.config.ConfigProvider;
import net.sevenstars.api.config.SimpleConfig;
import net.sevenstars.middleearth.MiddleEarth;

/**
 * Weather, climate and snow numbers a server can tune. The server sends these to its players when they join, so
 * clouds, wind and far snow match what the server simulates. Snow line changes only reach newly generated land.
 * Per-biome warmth lives in datapack files under data/<namespace>/middle-earth/climate instead.
 */
public class WeatherConfigME {
    public static SimpleConfig CONFIG;
    private static final String PATH = MiddleEarth.MOD_ID + "/config-weather";
    private static ConfigProvider configs;

    // Temperature
    /** °C colder per block above sea level. */
    public static float HEIGHT_COOLING = 0.05f;
    /** °C at or below which rain falls as snow. */
    public static float SNOW_AT = 0;
    /** °C below which rain falls as sleet. */
    public static float SLEET_BELOW = 2;
    /** °C the western sea lifts cold coasts toward. */
    public static float WEST_SEA_MILD_TEMP = 7;
    /** x up to which the western sea's mildness is full. */
    public static double WEST_SEA_FULL_TO_X = 24000;
    /** x where the western sea's mildness has faded out. */
    public static double WEST_SEA_END_X = 44000;

    // Seasons
    /** °C the seasons swing either side of the yearly mean on the coast. */
    public static double SEASON_SWING_COAST = 3;
    /** °C the seasons swing either side of the yearly mean far inland. */
    public static double SEASON_SWING_INLAND = 13;
    /** Blocks from the open sea where the inland swing is reached. */
    public static double INLAND_DISTANCE = 45000;
    /** Share of the seasonal swing taken off in the far south. */
    public static double SOUTH_SWING_CUT = 0.4;

    // Fronts and rain
    /** Chance each weather cell raises a front per period. */
    public static double FRONT_CHANCE = 0.55;
    /** Blocks across each weather cell. */
    public static int FRONT_CELL_SIZE = 24000;
    /** Ticks between chances for a cell to raise a front. */
    public static long FRONT_PERIOD = 36000;
    /** Ticks a front lives. */
    public static long FRONT_LIFE = 57600;
    /** Blocks a tick a front travels. */
    public static double FRONT_SPEED = 0.15;
    /** Ticks rain takes to fade in or out. */
    public static int RAIN_FADE_TICKS = 1200;
    /** How strong the wind blows everywhere, 1 normal. */
    public static double WIND_STRENGTH = 1;

    // Desert
    /** Chance per desert cell and day of a sandstorm. */
    public static double SANDSTORM_CHANCE = 0.33;
    /** Chance per desert cell and day of a haboob. */
    public static double HABOOB_CHANCE = 0.12;
    /** Blocks a tick a dust storm travels. */
    public static double DUST_STORM_SPEED = 0.06;
    /** Most storms /weather can have called at once. */
    public static int MAX_CALLED_STORMS = 4;
    /** °C above which desert heat drains hunger. */
    public static float DESERT_HEAT_FROM = 35;
    /** Exhaustion added each second at full desert heat. */
    public static float DESERT_HEAT_HUNGER = 0.03f;
    /** Blocks mobs can still see a player through thick dust. */
    public static double DUST_SIGHT = 8;
    /** How hard dust storm gusts shove players. */
    public static double DUST_PUSH = 0.06;

    // Snow
    /** Mean °C below which snow lies all year. */
    public static float SNOW_LINE_TEMP = -4;
    /** Mean °C below which patchy snow and snowy grass begin. */
    public static float PATCHY_SNOW_TEMP = 0;

    // Water ice
    /** °C at which ponds, lakes and still sea shallows start to freeze. */
    public static float POND_FREEZE_TEMP = 0;
    /** °C at which slow rivers grow border ice and carry pans. */
    public static float RIVER_FREEZE_TEMP = -6;
    /** °C at which calm river reaches freeze over. */
    public static float CALM_REACH_FREEZE_TEMP = -8;
    /** °C at which rapids and falls grow border ice. */
    public static float RAPIDS_FREEZE_TEMP = -20;
    /** River flow (vanilla flowing water = 1) up to which a reach counts as calm. */
    public static float CALM_REACH_MAX_SPEED = 0.8f;
    /** River flow from which water counts as rapids. */
    public static float RAPIDS_MIN_SPEED = 1.4f;
    /** Water columns checked for freezing or thawing each server tick. */
    public static int ICE_TICK_BUDGET = 48;
    /** Columns of returning chunks brought up to date each server tick. */
    public static int ICE_CATCH_UP_BUDGET = 256;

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
        configs.addKeyValuePair(new Pair<>(key, value), value instanceof Integer ? "whole number" : "number");
    }

    private static void createConfigs() {
        configs.addSection("Middle-earth weather");
        configs.addComment("Temperatures in °C. Speeds in blocks a second. Times in seconds or minutes as named.");
        configs.addComment("Players get these from the server when they join.");
        configs.addLineJump();

        configs.addComment("Temperature");
        add("°C colder for each block above sea level.", "heightCooling", 0.05);
        add("°C at or below which rain falls as snow.", "snowAt", 0.0);
        add("°C below which rain falls as sleet.", "sleetBelow", 2.0);
        add("°C the western sea warms cold coasts toward (Lindon, the Blue Mountains).", "westSeaMildTemp", 7.0);
        add("x up to which the western sea's warmth is full.", "westSeaFullToX", 24000);
        add("x where the western sea's warmth has faded out.", "westSeaEndX", 44000);
        configs.addLineJump();

        configs.addComment("Seasons");
        add("°C the seasons swing either side of the yearly mean on the coast.", "seasonSwingCoast", 3.0);
        add("°C the seasons swing either side of the yearly mean far inland.", "seasonSwingInland", 13.0);
        add("Blocks from the open sea where the inland swing is reached.", "inlandDistance", 45000);
        add("Share of the seasonal swing taken off in the far south, 0 to 1.", "southSwingCut", 0.4);
        configs.addLineJump();

        configs.addComment("Fronts and rain");
        add("Chance each weather cell starts a front per period, 0 to 1.", "frontChance", 0.55);
        add("Blocks across each weather cell.", "frontCellSize", 24000);
        add("Minutes between chances for a cell to start a front.", "frontEveryMinutes", 30.0);
        add("Minutes a front lasts.", "frontLifeMinutes", 48.0);
        add("Blocks a second a front travels.", "frontSpeed", 3.0);
        add("Seconds rain takes to fade in or out.", "rainFadeSeconds", 60);
        add("How strong the wind blows everywhere. 1 is normal, 0 is still air.", "windStrength", 1.0);
        configs.addLineJump();

        configs.addComment("Desert");
        add("Chance per desert cell and day of a sandstorm, 0 to 1.", "sandstormChance", 0.33);
        add("Chance per desert cell and day of a haboob, 0 to 1.", "haboobChance", 0.12);
        add("Blocks a second a dust storm travels.", "dustStormSpeed", 1.2);
        add("Most storms /weather sandstorm or haboob can have called at once.", "maxCalledStorms", 4);
        add("°C above which desert heat drains hunger.", "desertHeatFrom", 35.0);
        add("Exhaustion added each second at full desert heat (4 is one hunger point). 0 turns it off.", "desertHeatHunger", 0.03);
        add("Blocks mobs can still see a player through thick dust.", "dustSight", 8.0);
        add("How hard dust storm gusts shove players. 0 turns it off.", "dustPush", 0.06);
        configs.addLineJump();

        configs.addComment("Snow (new land only)");
        add("Mean °C below which snow lies all year.", "snowLineTemp", -4.0);
        add("Mean °C below which patchy snow and snowy grass begin.", "patchySnowTemp", 0.0);
        configs.addLineJump();

        configs.addComment("Water ice");
        add("°C at which ponds, lakes and still sea shallows start to freeze.", "pondFreezeTemp", 0.0);
        add("°C at which slow rivers grow ice from their banks and carry ice pans.", "riverFreezeTemp", -6.0);
        add("°C at which calm river reaches freeze over.", "calmReachFreezeTemp", -8.0);
        add("°C at which rapids and falls grow ice at their banks.", "rapidsFreezeTemp", -20.0);
        add("River flow up to which a reach counts as calm (vanilla flowing water is 1).", "calmReachMaxSpeed", 0.8);
        add("River flow from which water counts as rapids.", "rapidsMinSpeed", 1.4);
        add("Water columns checked for freezing or thawing each server tick. 0 stops ice forming or melting.", "iceTickBudget", 48);
        add("Columns of chunks loaded back in brought up to the season's ice each server tick (256 is one chunk). 0 turns catch-up off.", "iceCatchUpBudget", 256);
    }

    private static double num(String key, double def, double min, double max) {
        double v = CONFIG.getOrDefault(key, def);
        return Double.isFinite(v) ? Math.max(min, Math.min(max, v)) : def;
    }

    private static void assignConfigs() {
        HEIGHT_COOLING = (float) num("heightCooling", 0.05, 0, 1);
        SNOW_AT = (float) num("snowAt", 0, -50, 50);
        SLEET_BELOW = (float) num("sleetBelow", 2, SNOW_AT, 50);
        WEST_SEA_MILD_TEMP = (float) num("westSeaMildTemp", 7, -50, 50);
        WEST_SEA_FULL_TO_X = num("westSeaFullToX", 24000, -1e6, 1e6);
        WEST_SEA_END_X = num("westSeaEndX", 44000, WEST_SEA_FULL_TO_X + 1, 1e6);

        SEASON_SWING_COAST = num("seasonSwingCoast", 3, 0, 50);
        SEASON_SWING_INLAND = num("seasonSwingInland", 13, 0, 50);
        INLAND_DISTANCE = num("inlandDistance", 45000, 1, 1e6);
        SOUTH_SWING_CUT = num("southSwingCut", 0.4, 0, 1);

        FRONT_CHANCE = num("frontChance", 0.55, 0, 1);
        FRONT_CELL_SIZE = (int) num("frontCellSize", 24000, 1000, 200000);
        FRONT_PERIOD = Math.round(num("frontEveryMinutes", 30, 1, 1440) * 1200);
        FRONT_LIFE = Math.round(num("frontLifeMinutes", 48, 1, 1440) * 1200);
        FRONT_SPEED = num("frontSpeed", 3, 0, 40) / 20.0;
        RAIN_FADE_TICKS = (int) Math.round(num("rainFadeSeconds", 60, 1, 3600) * 20);
        WIND_STRENGTH = num("windStrength", 1, 0, 5);

        SANDSTORM_CHANCE = num("sandstormChance", 0.33, 0, 1);
        HABOOB_CHANCE = num("haboobChance", 0.12, 0, 1);
        DUST_STORM_SPEED = num("dustStormSpeed", 1.2, 0.05, 20) * 0.05;
        MAX_CALLED_STORMS = (int) num("maxCalledStorms", 4, 1, 64);
        DESERT_HEAT_FROM = (float) num("desertHeatFrom", 35, -50, 100);
        DESERT_HEAT_HUNGER = (float) num("desertHeatHunger", 0.03, 0, 4);
        DUST_SIGHT = num("dustSight", 8, 0, 256);
        DUST_PUSH = num("dustPush", 0.06, 0, 2);

        SNOW_LINE_TEMP = (float) num("snowLineTemp", -4, -50, 50);
        PATCHY_SNOW_TEMP = (float) num("patchySnowTemp", 0, SNOW_LINE_TEMP + 0.1, 60);

        POND_FREEZE_TEMP = (float) num("pondFreezeTemp", 0, -60, 20);
        RIVER_FREEZE_TEMP = (float) num("riverFreezeTemp", -6, -60, 20);
        CALM_REACH_FREEZE_TEMP = (float) num("calmReachFreezeTemp", -8, -60, 20);
        RAPIDS_FREEZE_TEMP = (float) num("rapidsFreezeTemp", -20, -60, 20);
        CALM_REACH_MAX_SPEED = (float) num("calmReachMaxSpeed", 0.8, 0, 10);
        RAPIDS_MIN_SPEED = (float) num("rapidsMinSpeed", 1.4, CALM_REACH_MAX_SPEED, 10);
        ICE_TICK_BUDGET = (int) num("iceTickBudget", 48, 0, 4096);
        ICE_CATCH_UP_BUDGET = (int) num("iceCatchUpBudget", 256, 0, 65536);

        MiddleEarth.LOGGER.logDebugMsg("All weather configs (" + configs.getConfigsList().size() + ") have been set properly");
    }

    /** The values the client needs to draw the same weather, in a fixed order for the join packet. */
    public static double[] toArray() {
        return new double[]{HEIGHT_COOLING, SNOW_AT, SLEET_BELOW, WEST_SEA_MILD_TEMP, WEST_SEA_FULL_TO_X, WEST_SEA_END_X,
                SEASON_SWING_COAST, SEASON_SWING_INLAND, INLAND_DISTANCE, SOUTH_SWING_CUT,
                FRONT_CHANCE, FRONT_CELL_SIZE, FRONT_PERIOD, FRONT_LIFE, FRONT_SPEED, RAIN_FADE_TICKS,
                SANDSTORM_CHANCE, HABOOB_CHANCE, DUST_STORM_SPEED, SNOW_LINE_TEMP, PATCHY_SNOW_TEMP, WIND_STRENGTH,
                POND_FREEZE_TEMP, RIVER_FREEZE_TEMP, CALM_REACH_FREEZE_TEMP, RAPIDS_FREEZE_TEMP, CALM_REACH_MAX_SPEED, RAPIDS_MIN_SPEED};
    }

    /** Takes the server's values on the client; ignored if the layout doesn't match. */
    public static void fromArray(double[] v) {
        if (v.length != 28) return;
        HEIGHT_COOLING = (float) v[0];
        SNOW_AT = (float) v[1];
        SLEET_BELOW = (float) v[2];
        WEST_SEA_MILD_TEMP = (float) v[3];
        WEST_SEA_FULL_TO_X = v[4];
        WEST_SEA_END_X = v[5];
        SEASON_SWING_COAST = v[6];
        SEASON_SWING_INLAND = v[7];
        INLAND_DISTANCE = v[8];
        SOUTH_SWING_CUT = v[9];
        FRONT_CHANCE = v[10];
        FRONT_CELL_SIZE = (int) v[11];
        FRONT_PERIOD = (long) v[12];
        FRONT_LIFE = (long) v[13];
        FRONT_SPEED = v[14];
        RAIN_FADE_TICKS = (int) v[15];
        SANDSTORM_CHANCE = v[16];
        HABOOB_CHANCE = v[17];
        DUST_STORM_SPEED = v[18];
        SNOW_LINE_TEMP = (float) v[19];
        PATCHY_SNOW_TEMP = (float) v[20];
        WIND_STRENGTH = v[21];
        POND_FREEZE_TEMP = (float) v[22];
        RIVER_FREEZE_TEMP = (float) v[23];
        CALM_REACH_FREEZE_TEMP = (float) v[24];
        RAPIDS_FREEZE_TEMP = (float) v[25];
        CALM_REACH_MAX_SPEED = (float) v[26];
        RAPIDS_MIN_SPEED = (float) v[27];
    }

    /** /middle_earth config reload */
    public static void reload() {
        if (CONFIG == null) {
            registerConfigs();
        } else {
            CONFIG.reload();
            assignConfigs();
        }
        net.sevenstars.middleearth.common.weather.ClimateData.settingsChanged();
    }

    /** /middle_earth config reset */
    public static void reset() {
        if (CONFIG != null) {
            CONFIG.delete();
        }
        registerConfigs();
        net.sevenstars.middleearth.common.weather.ClimateData.settingsChanged();
    }
}
