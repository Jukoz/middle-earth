package net.sevenstars.middleearth;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.Features;
import net.sevenstars.middleearth.features.building.GenericBlockSetRegistryME;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.sevenstars.middleearth.features.generation.Generation;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import net.sevenstars.api.enums.LangCategory;
import net.sevenstars.api.utils.ModLogger;
import net.sevenstars.middleearth.features.npcs.Npcs;
import net.sevenstars.middleearth.block.registration.*;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.entity.EntityAttributesME;
import net.sevenstars.middleearth.entity.TrackedDataHandlerRegistryME;
import net.sevenstars.middleearth.entity.ai.brain.ActivitiesME;
import net.sevenstars.middleearth.entity.ai.brain.MemoryModulesME;
import net.sevenstars.middleearth.entity.ai.brain.SensorsME;
import net.sevenstars.middleearth.features.npcs.ai.NpcSensors;
import net.sevenstars.middleearth.event.EventRegistryME;
import net.sevenstars.middleearth.gui.ScreenHandlerRegistryME;
import net.sevenstars.middleearth.item.*;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.item.utils.armor.DyeablePiecesME;
import net.sevenstars.middleearth.network.ServerNetworkHandlerME;
import net.sevenstars.api.network.connections.ConnectionToClient;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import net.sevenstars.middleearth.recipe.RecipeSerializerRegistryME;
import net.sevenstars.middleearth.recipe.RecipesME;
import net.sevenstars.middleearth.features.inscription.recipe.InscriptionWordBank;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.registries.RegistriesME;
import net.sevenstars.middleearth.sound.SoundsME;
import net.sevenstars.middleearth.statusEffects.StatusEffectRegistryME;
import net.sevenstars.api.utils.IdentifierUtil;
import net.sevenstars.middleearth.utils.LootModifiers;
import net.sevenstars.middleearth.utils.resources.FileUtils;
import net.sevenstars.middleearth.block.special.lapidarytable.LapidaryTableBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryPartBlock;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.item.items.rings.RingKnowledge;
import net.sevenstars.middleearth.item.items.rings.RingLoreChestLoot;
import net.sevenstars.middleearth.item.items.rings.RingSlot;
import net.sevenstars.middleearth.light.BeamLights;
import net.sevenstars.middleearth.light.HeldLights;
import net.sevenstars.middleearth.light.LanternToggling;
import net.sevenstars.middleearth.recipe.lapidary.GemKnowledge;
import net.sevenstars.middleearth.recipe.lapidary.LapidaryKnowledge;

import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.CrosshairHuds;

public class MiddleEarth implements ModInitializer {
	public static final String MOD_ID = "middle-earth";
	public static final String OLD_MOD_ID = "me";
	public static final String MOD_VERSION = "1.1.0-1.21.11-xper";
	public static final boolean IS_DEBUG = true;
	public static final boolean ENABLE_INSTANT_BOOTING = true;
	public static final ModLogger LOGGER = new ModLogger(MOD_ID, IS_DEBUG);

    @Override
	public void onInitialize() {
		new FileUtils(getClass().getClassLoader());

		// Load order is creative tab order, so these four go first, in this order
		BlockRegistryME.registerModBlocks();
		DecorativeBlockRegistryME.registerModBlocks();
		StoneBlockSetRegistryME.registerModBlockSets();
		DecorativeItemsME.registerModItems();
		net.sevenstars.middleearth.block.registration.StatueRemnantsME.register();

		LOGGER.logInfoMsg("");
		LOGGER.logInfoMsg("================ MiddleEarth ================");

		net.sevenstars.middleearth.perf.GenTraffic.init();
		ServerNetworkHandlerME.register(new ConnectionToClient());
		Npcs.register();
		EventRegistryME.register();
		net.sevenstars.middleearth.config.WeatherConfigME.load();
		net.sevenstars.middleearth.config.GameplayConfigSync.register();
		net.sevenstars.middleearth.perf.coldsave.ColdCompactor.register();
		net.sevenstars.middleearth.perf.pregen.Pregen.register();
		net.sevenstars.middleearth.perf.cpu.CoreBudget.register();
		net.sevenstars.middleearth.perf.memory.MemoryGovernor.register();
		net.sevenstars.middleearth.perf.ChunkStats.register();
		// register on server start
		// *** FABRIC EVENT ***
		ServerLifecycleEvents.SERVER_STARTING.register(
				server -> {
					ServerConfigME.registerConfigs();
					net.sevenstars.middleearth.config.GameplayConfigME.reload();
				}
		);

		RecipesME.registerRecipes();
		DataComponentTypesME.registerModComponentTypes();

		CommandRegistryME.register();
		StatusEffectRegistryME.registerStatusEffects();

		OreStoneSetRegistryME.registerModBlockSets();
		WeaponItemsME.registerModItems();
		EquipmentItemsME.registerModItems();
		DyeablePiecesME.addDyeablePieces();
		ToolItemsME.registerModItems();
		FoodItemsME.registerModItems();
		ResourceItemsME.registerModItems();
		EggItemsME.registerModItems();
		ItemGroupsME.register();
		EntityAttributesME.register();

		WoodBlockSetRegistryME.registerModBlockSets();
		StoneBlockSetRegistryME.registerModBlockSets();
		DecorativeItemsME.registerModItems();
		NatureBlockItemsME.registerModItems();
		BlockRegistryME.registerModBlocks();
		DecorativeBlockRegistryME.registerModBlocks();
		Features.ALL.forEach(Feature::register);
		NatureBlockRegistryME.registerModBlocks();
		GenericBlockSetRegistryME.registerModBlockSets();

		EnchantmentsME.registerModEnchantmentEffects();

		RegistriesME.registerFuels();
		RegistriesME.registerToolTipAppenders();
		RegistriesME.registerFlammableBlocks();
		RegistriesME.registerTillableBlocks();
		RegistriesME.registerShovelPaths();
		RegistriesME.registerAgingCopperBlocks();
		RegistriesME.registerComposterBlocks();
		RegistriesME.registerBedPointsOfInterest();
		RegistriesME.registerCauldronBehaviour();
		RegistriesME.registerLandPathNodeTypesBlocks();

		BlockEntityRegistryME.registerBlockEntities();

		ScreenHandlerRegistryME.registerAllScreenHandlers();
		RecipeSerializerRegistryME.registerRecipeSerializers();

		TrackedDataHandlerRegistryME.register();



		EntitiesME.registerModEntities();
		net.sevenstars.middleearth.loot.LootTablesME.registerModLootTables();

		// Entity AI
		SensorsME.registerModSensors();
		NpcSensors.register();
		ActivitiesME.registerModActivities();
		MemoryModulesME.registerModMemoryModules();

		SoundsME.registerModSounds();
		ParticleTypeRegistryME.registerParticleTypes();
		StatusEffectRegistryME.registerStatusEffects();

		Generation.register();

		LootModifiers.modifyLootTables();
		GemKnowledge.register();
		RingKnowledge.register();
		LapidaryKnowledge.register();
		RingSlot.register();
		RingLoreChestLoot.register();
		LapidaryTableBlock.registerEvents();
		RefineryPartBlock.registerEvents();
		RefineryTongsItem.registerEvents();
		net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AnvilClicks.register();
		net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleClicks.register();
		net.sevenstars.middleearth.features.smithing.block.castingbench.CastingBenchClicks.register();
		net.sevenstars.middleearth.features.smithing.heat.Cooling.register();
		net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AnvilGrip.register();
		net.sevenstars.middleearth.features.smithing.block.forge.ForgeHold.register();
		net.sevenstars.middleearth.features.smithing.block.forge.ForgeClicks.register();
		net.sevenstars.middleearth.features.smithing.block.OilCauldron.register();
		InscriptionWordBank.addWordsToBank();
		net.sevenstars.middleearth.entity.beard.PlayerBeard.register();
		net.sevenstars.middleearth.entity.appearance.PlayerAppearance.register();
		HeldLights.registerDefaults();
		BeamLights.register();
		LanternToggling.register();

		// Dynamic Data
        DynamicRegistriesME.register();
        ActionWheels.register();
        CrosshairHuds.register();
        net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AnvilWheels.register();
        net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleWheels.register();
        net.sevenstars.middleearth.features.smithing.block.castingbench.CastingBenchWheels.register();
		RegistriesME.registerRegistryAliases();
	}

	// Logger
	public static void logRegistryMsg(String registry) {
		LOGGER.logDebugMsg("Registering Mod " +  registry + " for " + MOD_ID);
	}
	// Identifiers
	public static Identifier id(String path){
		return IdentifierUtil.build(MOD_ID, path);
	}
	public static Identifier idFilePath(String... names){
		return IdentifierUtil.build(MOD_ID, stringAggregate('/', names));
	}
	public static Identifier idVanilla(String... names){
		return IdentifierUtil.ofVanilla(stringAggregate('/', names));
	}
	public static Identifier idAggregate(String... names){
		return IdentifierUtil.buildAggregate(MOD_ID, names);
	}
	public static String stringAggregate(char delimiter, String... names){
		return IdentifierUtil.createAggregateValue(delimiter, names);
	}
	public static Identifier idAggregate(char delimiter, String... names){
		return IdentifierUtil.build(MOD_ID, IdentifierUtil.createAggregateValue(delimiter, names));
	}
	public static Identifier ofId(String stringId){
		return IdentifierUtil.getIdentifierFromString(stringId);
	}
	public static Identifier appendSuffix(Identifier base, String suffix) {
		String id = base.toString();
		return Identifier.of(id + suffix);
	}
	// NPC layers ask for these every frame, so each prefixed id is built once
	private static final java.util.Map<Identifier, java.util.Map<Identifier, Identifier>> PREFIXED = new java.util.concurrent.ConcurrentHashMap<>();
	public static Identifier appendPrefix(Identifier base, Identifier prefixId) {
		if(base == null)
			return null;
		java.util.Map<Identifier, Identifier> byBase = PREFIXED.get(prefixId);
		if (byBase == null) byBase = PREFIXED.computeIfAbsent(prefixId, k -> new java.util.concurrent.ConcurrentHashMap<>());
		Identifier prefixed = byBase.get(base);
		if (prefixed == null) {
			prefixed = base.withPrefixedPath(prefixId.getPath() + "/");
			byBase.put(base, prefixed);
		}
		return prefixed;
	}

	// Translation Keys
	public static String rawTranslationKey(LangCategory category, String value){
		return category.Prefix + "." + value;
	}

	public static String rawTranslationKey(LangCategory category, Identifier value){
		return value.toTranslationKey(category.Prefix);
	}
	public static String rawTranslationKey(String prefix, String value){
		return prefix + "." + value;
	}
}
