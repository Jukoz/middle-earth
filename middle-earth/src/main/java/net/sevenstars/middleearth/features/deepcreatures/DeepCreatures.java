package net.sevenstars.middleearth.features.deepcreatures;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.EntityBucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.block.Block;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.registries.RegistryAliasesME;

import java.util.List;
import java.util.function.Function;

/**
 * The creatures of the deeps under the Misty Mountains: the five Nameless creatures, which
 * carry numbered ids and no names, the blind cave fish and the fungus-stricken dead. They spawn only through
 * {@link DeepCreatureSpawner}.
 */
public class DeepCreatures implements Feature {
    public static final String NAMELESS = "Nameless Creature";

    public static final EntityType<FrearEntity> FREAR = nameless(1,
        EntityType.Builder.create(FrearEntity::new, SpawnGroup.MONSTER).dimensions(2.6F, 3.1F).maxTrackingRange(10));
    public static final EntityType<FrearBabyEntity> FREAR_BABY = nameless(2,
        EntityType.Builder.create(FrearBabyEntity::new, SpawnGroup.AMBIENT).dimensions(1.0F, 0.5F).maxTrackingRange(8));
    public static final EntityType<IsopodEntity> ISOPOD = nameless(3,
        EntityType.Builder.create(IsopodEntity::new, SpawnGroup.MONSTER).dimensions(1.2F, 0.75F).maxTrackingRange(8));
    public static final EntityType<SilentOneEntity> SILENT_ONE = nameless(4,
        EntityType.Builder.create(SilentOneEntity::new, SpawnGroup.MONSTER).dimensions(1.6F, 1.0F).maxTrackingRange(10));
    public static final EntityType<LungKrakenEntity> LUNG_KRAKEN = nameless(5,
        EntityType.Builder.create(LungKrakenEntity::new, SpawnGroup.MONSTER).dimensions(4.5F, 3.5F).maxTrackingRange(12));

    public static final EntityType<BlindCaveFishEntity> BLIND_CAVE_FISH = named("blind_cave_fish", "Blind Cave Fish",
        EntityType.Builder.create(BlindCaveFishEntity::new, SpawnGroup.WATER_AMBIENT).dimensions(0.5F, 0.3F).maxTrackingRange(4));

    public static final EntityType<FungusDeadEntity> FUNGUS_DWARF = named("fungus_stricken_dwarf", "Fungus-stricken Dwarf",
        EntityType.Builder.create(FungusDeadEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.45F).maxTrackingRange(8));
    public static final EntityType<FungusDeadEntity> FUNGUS_ORC = named("fungus_stricken_orc", "Fungus-stricken Orc",
        EntityType.Builder.create(FungusDeadEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.6F).maxTrackingRange(8));
    public static final EntityType<FungusDeadEntity> FUNGUS_GOBLIN = named("fungus_stricken_goblin", "Fungus-stricken Goblin",
        EntityType.Builder.create(FungusDeadEntity::new, SpawnGroup.MONSTER).dimensions(0.55F, 1.45F).maxTrackingRange(8));
    public static final EntityType<FungusDeadEntity> FUNGUS_TROLL = named("fungus_stricken_troll", "Fungus-stricken Troll",
        EntityType.Builder.create(FungusDeadEntity::new, SpawnGroup.MONSTER).dimensions(2.2F, 3.5F).maxTrackingRange(10));

    public static final Item BLIND_CAVE_FISH_ITEM = item("blind_cave_fish", "Blind Cave Fish", Item::new,
        new Item.Settings().food(new FoodComponent(2, 0.1F, false)), ItemGroupsME.FOOD_CONTENTS);
    public static final Item COOKED_BLIND_CAVE_FISH = item("cooked_blind_cave_fish", "Cooked Blind Cave Fish", Item::new,
        new Item.Settings().food(new FoodComponent(5, 6.0F, false)), ItemGroupsME.FOOD_CONTENTS);
    public static final Item BLIND_CAVE_FISH_BUCKET = item("blind_cave_fish_bucket", "Bucket of Blind Cave Fish",
        s -> new EntityBucketItem(BLIND_CAVE_FISH, Fluids.WATER, SoundEvents.ITEM_BUCKET_EMPTY_FISH, s),
        new Item.Settings().maxCount(1).recipeRemainder(Items.BUCKET), ItemGroupsME.FOOD_CONTENTS);

    public static final List<Item> SPAWN_EGGS = List.of(
        egg(FREAR, "nameless_thing_1", NAMELESS), egg(FREAR_BABY, "nameless_thing_2", NAMELESS),
        egg(ISOPOD, "nameless_thing_3", NAMELESS), egg(SILENT_ONE, "nameless_thing_4", NAMELESS),
        egg(LUNG_KRAKEN, "nameless_thing_5", NAMELESS), egg(BLIND_CAVE_FISH, "blind_cave_fish", "Blind Cave Fish"),
        egg(FUNGUS_DWARF, "fungus_stricken_dwarf", "Fungus-stricken Dwarf"), egg(FUNGUS_ORC, "fungus_stricken_orc", "Fungus-stricken Orc"),
        egg(FUNGUS_GOBLIN, "fungus_stricken_goblin", "Fungus-stricken Goblin"), egg(FUNGUS_TROLL, "fungus_stricken_troll", "Fungus-stricken Troll"));

    public static final RegistryEntry<StatusEffect> DREAD = effect("dread", "Dread", new DreadEffect(StatusEffectCategory.HARMFUL, 0x2b2a24));

    // death messages, one per creature; the Lung Kraken's pull and the frear's sweep use the same as their bite
    public static final RegistryKey<DamageType> FREAR_DAMAGE = death("nameless_frear", "%1$s was broken by something in the dark");
    public static final RegistryKey<DamageType> ISOPOD_DAMAGE = death("nameless_isopod", "%1$s was picked clean by the scuttling dark");
    public static final RegistryKey<DamageType> SILENT_ONE_DAMAGE = death("nameless_silent_one", "%1$s was taken from above");
    public static final RegistryKey<DamageType> KRAKEN_DAMAGE = death("nameless_kraken", "%1$s was dragged into the black water");

    public static final SoundEvent ISOPOD_AMBIENT = sound("isopod_ambient", "Nameless creature chitters");
    public static final SoundEvent ISOPOD_HISS = sound("isopod_hiss", "Nameless creature hisses");
    public static final SoundEvent ISOPOD_HURT = sound("isopod_hurt", "Nameless creature hurts");
    public static final SoundEvent ISOPOD_DEATH = sound("isopod_death", "Nameless creature dies");
    public static final SoundEvent ISOPOD_STEP = sound("isopod_step", "Nameless creature scuttles");

    public static final TagKey<Block> BREAKABLE_LIGHTS = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("nameless_breakable_lights"));
    public static final TagKey<Block> STEALABLE_TORCHES = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("nameless_stealable_torches"));

    private static <T extends Entity> EntityType<T> nameless(int number, EntityType.Builder<T> builder) {
        return named("nameless_thing_" + number, NAMELESS, builder);
    }

    private static <T extends Entity> EntityType<T> named(String name, String title, EntityType.Builder<T> builder) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, MiddleEarth.id(name));
        EntityType<T> type = Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
        TranslationEntries.manualEntries.put("entity." + MiddleEarth.MOD_ID + "." + name, title);
        return type;
    }

    private static Item item(String name, String title, Function<Item.Settings, Item> factory, Item.Settings settings, List<ItemStack> group) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, MiddleEarth.id(name));
        Item item = factory.apply(settings.registryKey(key));
        if (group != null) group.add(item.getDefaultStack());
        TranslationEntries.manualEntries.put("item." + MiddleEarth.MOD_ID + "." + name, title);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        return Registry.register(Registries.ITEM, key, item);
    }

    private static Item egg(EntityType<? extends MobEntity> type, String name, String title) {
        return item(name + "_spawn_egg", title + " Spawn Egg", SpawnEggItem::new, new Item.Settings().spawnEgg(type), ItemGroupsME.SPAWN_EGGS_CONTENTS);
    }

    private static RegistryEntry<StatusEffect> effect(String name, String title, StatusEffect effect) {
        TranslationEntries.manualEntries.put("effect." + MiddleEarth.MOD_ID + "." + name, title);
        return Registry.registerReference(Registries.STATUS_EFFECT, MiddleEarth.id(name), effect);
    }

    private static SoundEvent sound(String name, String subtitle) {
        Identifier id = MiddleEarth.id(name);
        TranslationEntries.manualEntries.put("sounds." + MiddleEarth.MOD_ID + "." + name, subtitle);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    private static RegistryKey<DamageType> death(String name, String message) {
        String key = "death.attack." + MiddleEarth.MOD_ID + "." + name;
        TranslationEntries.manualEntries.put(key, message);
        TranslationEntries.manualEntries.put(key + ".player", message);
        return RegistryKey.of(RegistryKeys.DAMAGE_TYPE, MiddleEarth.id(name));
    }

    @Override
    public void register() {
        FabricDefaultAttributeRegistry.register(FREAR, FrearEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(FREAR_BABY, FrearBabyEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ISOPOD, IsopodEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SILENT_ONE, SilentOneEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(LUNG_KRAKEN, LungKrakenEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(BLIND_CAVE_FISH, BlindCaveFishEntity.createFishAttributes());
        FabricDefaultAttributeRegistry.register(FUNGUS_DWARF, FungusDeadEntity.createAttributes(24, 4, 0.16));
        FabricDefaultAttributeRegistry.register(FUNGUS_ORC, FungusDeadEntity.createAttributes(20, 4, 0.16));
        FabricDefaultAttributeRegistry.register(FUNGUS_GOBLIN, FungusDeadEntity.createAttributes(14, 3, 0.17));
        FabricDefaultAttributeRegistry.register(FUNGUS_TROLL, FungusDeadEntity.createAttributes(70, 10, 0.15));

        SpawnRestriction.register(BLIND_CAVE_FISH, SpawnLocationTypes.IN_WATER, Heightmap.Type.OCEAN_FLOOR, (type, world, reason, pos, random) -> true);
        SpawnRestriction.register(LUNG_KRAKEN, SpawnLocationTypes.IN_WATER, Heightmap.Type.OCEAN_FLOOR, (type, world, reason, pos, random) -> true);

        DeepFishing.register();
        DeepCreatureSpawner.register();
    }
}
