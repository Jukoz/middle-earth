package net.sevenstars.middleearth.datageneration.providers.models;

import net.minecraft.client.item.ItemAsset;
import net.sevenstars.middleearth.features.smithing.datagen.HotMetalsModel;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.client.data.*;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.item.model.RangeDispatchItemModel;
import net.minecraft.client.render.item.model.SelectItemModel;
import net.minecraft.client.render.item.property.bool.BrokenProperty;
import net.minecraft.client.render.item.property.bool.UsingItemProperty;
import net.minecraft.client.render.item.property.numeric.CrossbowPullProperty;
import net.minecraft.client.render.item.property.numeric.UseDurationProperty;
import net.minecraft.client.render.item.property.select.*;
import net.minecraft.client.render.item.tint.DyeTintSource;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.equipment.trim.ArmorTrimAssets;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.item.equipment.trim.ArmorTrimMaterials;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.datageneration.content.CustomItemModels;
import net.sevenstars.middleearth.datageneration.content.models.*;
import net.sevenstars.middleearth.item.EggItemsME;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.registries.content.gems.GemTypeRegistry;
import net.sevenstars.middleearth.resources.datas.gems.GemType;
import net.sevenstars.middleearth.registries.content.rings.RingMetalRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingMetal;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.items.PipeItem;
import net.sevenstars.middleearth.item.items.weapons.CustomDaggerWeaponItem;
import net.sevenstars.middleearth.item.items.weapons.CustomLongswordWeaponItem;
import net.sevenstars.middleearth.features.smithing.client.HeatItemModel;
import net.sevenstars.middleearth.features.smithing.item.HotComponentProperty;
import net.sevenstars.middleearth.item.items.weapons.SneakAttackProperty;
import net.sevenstars.middleearth.item.utils.SmithingTrimMaterialsME;
import net.sevenstars.middleearth.features.npcs.classes.NpcRegistry;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

import static net.minecraft.client.data.ItemModelGenerator.createModelWithInHandVariant;
import java.util.Map;
import net.minecraft.client.render.item.model.EmptyItemModel;
import net.minecraft.client.render.item.tint.ConstantTintSource;
import net.sevenstars.middleearth.item.items.rings.InscriptionScrollLookProperty;
import net.sevenstars.middleearth.item.items.rings.InscriptionWordTintSource;
import net.sevenstars.middleearth.item.items.rings.LorePageLookProperty;
import net.sevenstars.middleearth.item.items.rings.RingLore;
import net.sevenstars.middleearth.item.items.rings.RingLoreTomeLookProperty;
import net.sevenstars.middleearth.registries.content.rings.RingLoreTomeRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import net.sevenstars.middleearth.resources.datas.rings.RingScrollTier;
import net.sevenstars.middleearth.features.smithing.client.ShapingTargetItemModel;

public class ItemModelProvider extends FabricModelProvider {

    public ItemModelProvider(FabricDataOutput output) {
        super(output);
    }

    @Override
    public String getName() {
        return "ItemModelProvider";
    }

    @Override
    public void generateBlockStateModels(BlockStateModelGenerator blockStateModelGenerator) {
    }

    private static final List<ItemModelGenerator.TrimMaterial> TRIM_MATERIALS = List.of(
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.QUARTZ, ArmorTrimMaterials.QUARTZ),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.IRON, ArmorTrimMaterials.IRON),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.NETHERITE, ArmorTrimMaterials.NETHERITE),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.REDSTONE, ArmorTrimMaterials.REDSTONE),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.COPPER, ArmorTrimMaterials.COPPER),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.GOLD, ArmorTrimMaterials.GOLD),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.EMERALD, ArmorTrimMaterials.EMERALD),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.DIAMOND, ArmorTrimMaterials.DIAMOND),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.LAPIS, ArmorTrimMaterials.LAPIS),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.AMETHYST, ArmorTrimMaterials.AMETHYST),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.RESIN, ArmorTrimMaterials.RESIN),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("jade"), SmithingTrimMaterialsME.JADE),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("lead"), SmithingTrimMaterialsME.LEAD),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("tin"), SmithingTrimMaterialsME.TIN),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("zinc"), SmithingTrimMaterialsME.ZINC),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("bronze"), SmithingTrimMaterialsME.BRONZE),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("brass"), SmithingTrimMaterialsME.BRASS),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("crude"), SmithingTrimMaterialsME.CRUDE),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("silver"), SmithingTrimMaterialsME.SILVER),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("steel"), SmithingTrimMaterialsME.STEEL),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("khazad_steel"), SmithingTrimMaterialsME.KHAZAD_STEEL),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("edhel_steel"), SmithingTrimMaterialsME.EDHEL_STEEL),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("burzum_steel"), SmithingTrimMaterialsME.BURZUM_STEEL),
            new ItemModelGenerator.TrimMaterial(ArmorTrimAssets.of("mithril"), SmithingTrimMaterialsME.MITHRIL)
    );


    @Override
    public void generateItemModels(ItemModelGenerator itemModelGenerator) {

        for (Item item : SimpleItemModel.items) {
            itemModelGenerator.register(item, Models.GENERATED);
        }

        for (Item item : SimpleHandheldItemModel.items) {
            itemModelGenerator.register(item, Models.HANDHELD);
        }

        for (Item item : SimpleHandheldItemModel.daggers) {
            registerDaggerItemModels(itemModelGenerator, item);
        }

        for (Item item : SimpleBigItemModel.items) {
            registerWeaponBigItemModels(itemModelGenerator, item);
        }

        for (Item item : SimpleBigItemModel.bigBows) {
            registerBigBowItemModels(itemModelGenerator, item);
        }

        for (Item item : SimpleBowItemModel.items) {
            registerBow(itemModelGenerator, item);
        }

        for (Item item : SimpleCrossbowItemModel.items) {
            registerCrossbow(itemModelGenerator, item);
        }

        for (Item item : SimpleSpearModel.items) {
            registerSpearModels(itemModelGenerator, item);
        }

        for (Item item : SimpleBigItemModel.genericItems) {
            registerGenericBigModels(itemModelGenerator, item);
        }

        for (Item item : WeaponItemsME.shields) {
            registerShield(itemModelGenerator, item);
        }

        for (SimpleArtefactModels.Artefact artefact : SimpleArtefactModels.artefacts) {
            registerArtefact(itemModelGenerator, artefact.artefact(), artefact.dualModel());
        }

        for (Item item : HotMetalsModel.ingots) {
            registerHotIngotsItem(item, itemModelGenerator);
        }

        for (Item item : HotMetalsModel.nuggets) {
            registerHotNuggetItem(item, itemModelGenerator);
        }

        for (Item item : HotMetalsModel.nuggies) {
            registerHotItem(item, itemModelGenerator);
        }

        // Dyeables needs to be done manually (because of layers)

        SimpleDyeableItemModel.items.forEach(item -> {
            registerDyeableArmor(item, itemModelGenerator);
        });

        registerGems(itemModelGenerator);
        registerRing(itemModelGenerator);
        registerRingLore(itemModelGenerator);

        registerPalettedItem(ResourceItemsME.ROD, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.LARGE_ROD, itemModelGenerator);
        // drawn as the part it is becoming; a piece with no target shows as a plain iron ingot
        itemModelGenerator.output.accept(ResourceItemsME.UNFINISHED_PIECE, new ShapingTargetItemModel.Unbaked(
                ItemModels.basic(Models.GENERATED.upload(ResourceItemsME.UNFINISHED_PIECE,
                        TextureMap.layer0(Identifier.ofVanilla("item/iron_ingot")), itemModelGenerator.modelCollector))));

        registerPalettedItem(ResourceItemsME.PICKAXE_HEAD, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.AXE_HEAD, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.SHOVEL_HEAD, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.HOE_HEAD, itemModelGenerator);

        registerPalettedItem(ResourceItemsME.BLADE, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.SHORT_BLADE, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.LONG_BLADE, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.SWORD_HILT, itemModelGenerator);

        registerPalettedItem(ResourceItemsME.MAIL_RING, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.MAIL, itemModelGenerator);

        registerPalettedItem(ResourceItemsME.SCALE, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.SCALE_MAIL, itemModelGenerator);

        registerPalettedItem(ResourceItemsME.ARMOR_PLATE, itemModelGenerator);

        registerPalettedItem(ResourceItemsME.HELMET_PLATE, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.SHIELD_BORDER, itemModelGenerator);
        registerPalettedItem(ResourceItemsME.SHIELD_PLATE, itemModelGenerator);

        List<SelectItemModel.SwitchCase> models = new ArrayList<>(List.of());

        NpcRegistry.allNpcClasses.forEach(npcDataRegistryKey -> {
            String id = npcDataRegistryKey.getValue().getPath().replaceAll("npc_data.middle-earth.", "").replaceAll("\\.", "_") + "_spawn_egg";

            var item = ItemModels.switchCase(id,
                    ItemModels.basic(Models.GENERATED.upload(MiddleEarth.id("item/" + id),
                            TextureMap.layer0(MiddleEarth.id( "item/" + id)),
                            itemModelGenerator.modelCollector
                    )));

            if(!models.contains(item))
                models.add(item);
        });
        ItemModel.Unbaked fallbackModel = ItemModels.basic(itemModelGenerator.upload(EggItemsME.NPC_SPAWN_EGG, Models.GENERATED));

        String randomNpcEggId = "npc_random_spawn_egg";
        var randomNpcEgg = ItemModels.switchCase(randomNpcEggId,
            ItemModels.basic(Models.GENERATED.upload(MiddleEarth.idFilePath( "item", randomNpcEggId),
                    TextureMap.layer0(MiddleEarth.idFilePath( "item", randomNpcEggId)),
                    itemModelGenerator.modelCollector
            )));

        if(!models.contains(randomNpcEgg))
            models.add(randomNpcEgg);

        itemModelGenerator.output.accept(EggItemsME.NPC_SPAWN_EGG,
                new SelectItemModel.Unbaked(new SelectItemModel.UnbakedSwitch(new CustomModelDataStringProperty(0), models), Optional.of(fallbackModel)));
    }

    public final void registerDaggerItemModels(ItemModelGenerator itemModelGenerator, Item item) {
        ItemModel.Unbaked unbakedHand = ItemModels.basic(itemModelGenerator.upload(item, Models.HANDHELD));
        ItemModel.Unbaked unbakedHandStrike = ItemModels.basic(CustomItemModels.DAGGER_STRIKE.upload(ModelIds.getItemSubModelId(item, "_strike"),
                TextureMap.layer0(TextureMap.getId(item)), itemModelGenerator.modelCollector));
        //ItemModels.basic(itemModelGenerator.registerSubModel(item, "_strike", CustomItemModels.DAGGER_STRIKE));

        itemModelGenerator.output.accept(item, ItemModels.condition(new SneakAttackProperty(), unbakedHandStrike, unbakedHand));
    }

    public final void registerWeaponBigItemModels(ItemModelGenerator itemModelGenerator, Item item) {
        ItemModel.Unbaked unbakedHand;
        if (Registries.ITEM.getId(item).getPath().contains("staff")){
            unbakedHand = ItemModels.basic(itemModelGenerator.upload(item, CustomItemModels.BIG_WEAPON_STAFF));
        } else {
            unbakedHand = ItemModels.basic(itemModelGenerator.upload(item, CustomItemModels.BIG_WEAPON));
        }
        ItemModel.Unbaked unbakedInventory = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_inventory", Models.GENERATED));

        if (item instanceof CustomLongswordWeaponItem longswordWeaponItem){
            ItemModel.Unbaked unbakedHandBlocking = ItemModels.basic(CustomItemModels.BIG_WEAPON_BLOCKING.upload(ModelIds.getItemSubModelId(item, "_blocking"), TextureMap.layer0(TextureMap.getId(item)), itemModelGenerator.modelCollector));
            itemModelGenerator.output.accept(longswordWeaponItem, ItemModels.condition(new UsingItemProperty(),
                    ItemModels.select(new DisplayContextProperty(), unbakedHandBlocking,
                            ItemModels.switchCase(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED), unbakedInventory)),
                    ItemModels.select(new DisplayContextProperty(), unbakedHand,
                            ItemModels.switchCase(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED), unbakedInventory))));
        } else {
            itemModelGenerator.output.accept(item, createModelWithInHandVariant(unbakedInventory, unbakedHand));
        }
    }

    public final void registerGenericBigModels(ItemModelGenerator itemModelGenerator, Item item) {
        if (item instanceof PipeItem) {
            registerPipeItemModels(itemModelGenerator, item);
            return;
        }

        ItemModel.Unbaked unbakedHand = ItemModels.basic(ModelIds.getItemModelId(item));
        ItemModel.Unbaked unbakedInventory = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_inventory", Models.GENERATED));

        itemModelGenerator.output.accept(item, createModelWithInHandVariant(unbakedInventory, unbakedHand));
    }

    public final void registerPipeItemModels(ItemModelGenerator itemModelGenerator, Item item) {
        String path = Registries.ITEM.getId(item).getPath();
        ItemModel.Unbaked unbakedHand = ItemModels.basic(ModelIds.getItemModelId(item));
        ItemModel.Unbaked unbakedSmokingHand = ItemModels.basic(Identifier.of(MiddleEarth.MOD_ID, "item/smoking_" + path));
        ItemModel.Unbaked unbakedInventory = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_inventory", Models.GENERATED));

        itemModelGenerator.output.accept(item, ItemModels.select(new DisplayContextProperty(),
                ItemModels.condition(ItemModels.usingItemProperty(), unbakedSmokingHand, unbakedHand),
                ItemModels.switchCase(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED), unbakedInventory)));
    }

    public final void registerArtefact(ItemModelGenerator itemModelGenerator, Item item, Boolean dualModel) {
        if(item instanceof CustomDaggerWeaponItem) {
            ItemModel.Unbaked unbakedHand = ItemModels.basic(itemModelGenerator.upload(item, Models.HANDHELD));
            ItemModel.Unbaked unbakedBroken = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_broken", Models.HANDHELD));
            ItemModel.Unbaked unbakedHandStrike = ItemModels.basic(CustomItemModels.DAGGER_STRIKE.upload(ModelIds.getItemSubModelId(item, "_strike"),
                    TextureMap.layer0(TextureMap.getId(item)), itemModelGenerator.modelCollector));

            itemModelGenerator.output.accept(item, ItemModels.condition(new SneakAttackProperty(), unbakedHandStrike,
                    ItemModels.condition(new BrokenProperty(), unbakedBroken, unbakedHand)));
        } else if (dualModel) {
            ItemModel.Unbaked unbakedHand = ItemModels.basic(itemModelGenerator.upload(item, CustomItemModels.BIG_WEAPON));
            ItemModel.Unbaked unbakedInventory = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_inventory", Models.GENERATED));
            ItemModel.Unbaked unbakedHandBlocking = ItemModels.basic(CustomItemModels.BIG_WEAPON_BLOCKING.upload(ModelIds.getItemSubModelId(item, "_blocking"), TextureMap.layer0(TextureMap.getId(item)), itemModelGenerator.modelCollector));

            ItemModel.Unbaked unbakedBrokenHand = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_broken", CustomItemModels.BIG_WEAPON));
            ItemModel.Unbaked unbakedBrokenInventory = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_broken_inventory", Models.GENERATED));
            ItemModel.Unbaked unbakedBrokenHandBlocking = ItemModels.basic(CustomItemModels.BIG_WEAPON_BLOCKING.upload(
                    ModelIds.getItemSubModelId(item, "_broken_blocking"), TextureMap.layer0(TextureMap.getId(item)), itemModelGenerator.modelCollector));

            itemModelGenerator.output.accept(item, ItemModels.condition(new BrokenProperty(),
                    ItemModels.select(new DisplayContextProperty(), ItemModels.condition(new UsingItemProperty(), unbakedBrokenHandBlocking, unbakedBrokenHand),
                            ItemModels.switchCase(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED), unbakedBrokenInventory)),
                    ItemModels.select(new DisplayContextProperty(), ItemModels.condition(new UsingItemProperty(), unbakedHandBlocking, unbakedHand),
                            ItemModels.switchCase(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED), unbakedInventory))));
        } else {
            ItemModel.Unbaked unbaked = ItemModels.basic(itemModelGenerator.upload(item, Models.HANDHELD));
            ItemModel.Unbaked unbakedBroken = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_broken", Models.HANDHELD));

            itemModelGenerator.registerCondition(item, new BrokenProperty(), unbakedBroken, unbaked);
        }

    }

    public final void registerSpearModels(ItemModelGenerator itemModelGenerator, Item item) {
        ItemModel.Unbaked unbakedHand = ItemModels.basic(itemModelGenerator.upload(item, CustomItemModels.SPEAR_IN_HAND));
        ItemModel.Unbaked unbakedInventory = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_inventory", Models.GENERATED));

        itemModelGenerator.output.accept(item, ItemModels.select(new DisplayContextProperty(), unbakedHand,
                ItemModels.switchCase(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND,
                        ItemDisplayContext.FIXED, ItemDisplayContext.ON_SHELF), unbakedInventory)),
                new ItemAsset.Properties(true, false, 1.95f));
    }

    public final void registerShield(ItemModelGenerator itemModelGenerator, Item item) {
        ItemModel.Unbaked unbaked = ItemModels.basic(ModelIds.getItemModelId(item));
        ItemModel.Unbaked unbaked2 = ItemModels.basic(ModelIds.getItemSubModelId(item, "_blocking"));
        itemModelGenerator.registerCondition(item, ItemModels.usingItemProperty(), unbaked2, unbaked);
    }

    public final void registerBigBowItemModels(ItemModelGenerator itemModelGenerator, Item item) {
        ItemModel.Unbaked unbakedHand = ItemModels.basic(itemModelGenerator.upload(item, CustomItemModels.LONGBOW));
        ItemModel.Unbaked unbakedHand2 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_0", CustomItemModels.LONGBOW));
        ItemModel.Unbaked unbakedHand3 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_1", CustomItemModels.LONGBOW));
        ItemModel.Unbaked unbakedHand4 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_2", CustomItemModels.LONGBOW));

        ItemModel.Unbaked unbakedIventory = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_inventory", Models.GENERATED));
        ItemModel.Unbaked unbakedIventory2 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_0_inventory", Models.GENERATED));
        ItemModel.Unbaked unbakedIventory3 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_1_inventory", Models.GENERATED));
        ItemModel.Unbaked unbakedIventory4 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_2_inventory", Models.GENERATED));


        itemModelGenerator.output.accept(item, ItemModels.select(new DisplayContextProperty(), ItemModels.condition(ItemModels.usingItemProperty(),
                ItemModels.rangeDispatch(
                        new UseDurationProperty(false), 0.05F, unbakedHand2,
                        ItemModels.rangeDispatchEntry(unbakedHand3, 0.65F),
                        ItemModels.rangeDispatchEntry(unbakedHand4, 0.9F)), unbakedHand), ItemModels.switchCase(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED), ItemModels.condition(ItemModels.usingItemProperty(),
                ItemModels.rangeDispatch(
                        new UseDurationProperty(false), 0.05F, unbakedIventory2,
                        ItemModels.rangeDispatchEntry(unbakedIventory3, 0.65F),
                        ItemModels.rangeDispatchEntry(unbakedIventory4, 0.9F)), unbakedIventory))));

    }

    public final void registerBow(ItemModelGenerator itemModelGenerator, Item item) {
        ItemModel.Unbaked unbaked = ItemModels.basic(itemModelGenerator.upload(item, CustomItemModels.BOW));
        ItemModel.Unbaked unbaked2 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_0", Models.BOW));
        ItemModel.Unbaked unbaked3 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_1", Models.BOW));
        ItemModel.Unbaked unbaked4 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_2", Models.BOW));
        itemModelGenerator.output.accept(item, ItemModels.condition(ItemModels.usingItemProperty(), ItemModels.rangeDispatch(new UseDurationProperty(false), 0.05F, unbaked2, new RangeDispatchItemModel.Entry[]{ItemModels.rangeDispatchEntry(unbaked3, 0.65F), ItemModels.rangeDispatchEntry(unbaked4, 0.9F)}), unbaked));
    }

    public final void registerCrossbow(ItemModelGenerator itemModelGenerator, Item item) {
        ItemModel.Unbaked unbaked = ItemModels.basic(itemModelGenerator.upload(item, CustomItemModels.CROSSBOW));
        ItemModel.Unbaked unbaked2 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_0", Models.CROSSBOW));
        ItemModel.Unbaked unbaked3 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_1", Models.CROSSBOW));
        ItemModel.Unbaked unbaked4 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_pulling_2", Models.CROSSBOW));
        ItemModel.Unbaked unbaked5 = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_arrow", Models.CROSSBOW));
        // No crossbow has a firework-loaded texture, so a loaded rocket shows the arrow-loaded one
        itemModelGenerator.output.accept(item, ItemModels.select(new ChargeTypeProperty(), ItemModels.condition(ItemModels.usingItemProperty(), ItemModels.rangeDispatch(new CrossbowPullProperty(), unbaked2, new RangeDispatchItemModel.Entry[]{ItemModels.rangeDispatchEntry(unbaked3, 0.58F), ItemModels.rangeDispatchEntry(unbaked4, 1.0F)}), unbaked), new SelectItemModel.SwitchCase[]{ItemModels.switchCase(CrossbowItem.ChargeType.ARROW, unbaked5), ItemModels.switchCase(CrossbowItem.ChargeType.ROCKET, unbaked5)}));
    }

    public final Identifier registerSubModelWithSingletonTexture(Item item, String suffix, Model model, BiConsumer<Identifier, ModelSupplier> modelCollector) {
        return model.upload(ModelIds.getItemSubModelId(item, suffix), TextureMap.layer0(TextureMap.getId(item)), modelCollector);
    }

    //TODO might need a rework cause of new tint thingy
    public final void registerDyeableArmor(Item armor, ItemModelGenerator itemModelGenerator) {
        Identifier identifier = ModelIds.getItemModelId(armor);
        Identifier identifier2 = TextureMap.getId(armor);
        Identifier identifier3 = TextureMap.getSubId(armor, "_overlay");

        Models.GENERATED_TWO_LAYERS.upload(identifier, TextureMap.layered(identifier2, identifier3), itemModelGenerator.modelCollector);
        ItemModel.Unbaked unbaked2 = ItemModels.tinted(identifier, new DyeTintSource(-6265536));

        itemModelGenerator.output.accept(armor, unbaked2);
    }

    /** Gem textures are paletted per gem type (blocks atlas, middle-earth:gem_palettes). */
    private static final Model GEM_MODEL = new Model(Optional.of(MiddleEarth.id("item/gem")), Optional.empty(), TextureKey.LAYER0);
    /**
     * Cut gems: the paletted gem, and over it its cut's glint (item/cut_gem_glint/<cut>, animated). A paletted sprite
     * cannot animate, so the glint is a layer of its own, white and see-through, shared by every gem type of the cut.
     */
    private static final Model CUT_GEM_MODEL = new Model(Optional.of(MiddleEarth.id("item/gem")), Optional.empty(),
            TextureKey.LAYER0, TextureKey.LAYER1);
    /**
     * Opal and moonstone add a layer of animated colour (item/<folder>/<shape>), under the glint on cuts: opal's
     * play-of-colour flecks, moonstone's drifting blue sheen.
     */
    private static final Model CUT_OVERLAY_MODEL = new Model(Optional.of(MiddleEarth.id("item/gem")), Optional.empty(),
            TextureKey.LAYER0, TextureKey.LAYER1, TextureKey.LAYER2);
    private static final Map<RegistryKey<GemType>, String> GEM_OVERLAYS = Map.of(
            GemTypeRegistry.OPAL, "opal_flecks", GemTypeRegistry.MOONSTONE, "moonstone_sheen");
    /** Which of Sind's three raw shapes each gem uses. */
    private static final Map<String, Integer> RAW_GEM_SHAPES = Map.ofEntries(
            Map.entry("adamant", 1), Map.entry("ruby", 1), Map.entry("sapphire", 1), Map.entry("beryl", 2),
            Map.entry("hadorite", 2), Map.entry("opal", 2), Map.entry("onyx", 3), Map.entry("moonstone", 3));

    private void registerGems(ItemModelGenerator itemModelGenerator) {
        ResourceItemsME.RAW_GEMS.forEach((gemType, item) -> {
            String gem = GemTypeRegistry.name(gemType);
            int shape = RAW_GEM_SHAPES.get(gem);
            Identifier texture = MiddleEarth.id("item/raw_gem/raw_" + shape + "_" + gem);
            String overlay = GEM_OVERLAYS.get(gemType);
            Identifier model = overlay != null
                    ? CUT_GEM_MODEL.upload(item, TextureMap.layered(texture, MiddleEarth.id("item/" + overlay + "/raw_" + shape)),
                            itemModelGenerator.modelCollector)
                    : GEM_MODEL.upload(item, TextureMap.layer0(texture), itemModelGenerator.modelCollector);
            itemModelGenerator.output.accept(item, ItemModels.basic(model));
        });
        ResourceItemsME.CUT_GEMS.forEach((cut, item) -> {
            List<SelectItemModel.SwitchCase<RegistryKey<GemType>>> cases = new ArrayList<>();
            Identifier glint = MiddleEarth.id("item/cut_gem_glint/" + cut.id());
            for (RegistryKey<GemType> gemType : GemTypeRegistry.ALL) {
                String texture = "item/cut_gem/" + cut.id() + "_" + GemTypeRegistry.name(gemType);
                String overlay = GEM_OVERLAYS.get(gemType);
                Identifier model = overlay != null
                        ? CUT_OVERLAY_MODEL.upload(MiddleEarth.id(texture), TextureMap.layered(MiddleEarth.id(texture),
                                MiddleEarth.id("item/" + overlay + "/" + cut.id()), glint), itemModelGenerator.modelCollector)
                        : CUT_GEM_MODEL.upload(MiddleEarth.id(texture), TextureMap.layered(MiddleEarth.id(texture), glint),
                                itemModelGenerator.modelCollector);
                cases.add(ItemModels.switchCase(gemType, ItemModels.basic(model)));
            }
            Identifier fallback = CUT_GEM_MODEL.upload(MiddleEarth.id("item/cut_gem/" + cut.id()),
                    TextureMap.layered(MiddleEarth.id("item/cut_gem/" + cut.id()), glint), itemModelGenerator.modelCollector);
            itemModelGenerator.output.accept(item, ItemModels.select(new ComponentSelectProperty<>(DataComponentTypesME.GEM_TYPE),
                    ItemModels.basic(fallback), cases));
        });
    }

    private void registerRing(ItemModelGenerator itemModelGenerator) {
        // the inventory keeps the big sprite; hands, tongs, frames and the ground draw a small one at full pixel size
        ItemModel.Unbaked big = ringModel(itemModelGenerator, "", ItemModelProvider::uploadSmallRingSprite, SMALL_ITEM_TWO_LAYERS);
        ItemModel.Unbaked small = ringModel(itemModelGenerator, "_small", ItemModelProvider::uploadRingSprite, Models.GENERATED_TWO_LAYERS);
        itemModelGenerator.output.accept(ToolItemsME.RING, ItemModels.select(new DisplayContextProperty(), big,
                ItemModels.switchCase(List.of(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                        ItemDisplayContext.THIRD_PERSON_LEFT_HAND, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                        ItemDisplayContext.FIXED, ItemDisplayContext.GROUND), small)));
    }

    private ItemModel.Unbaked ringModel(ItemModelGenerator itemModelGenerator, String size,
                                        java.util.function.BiFunction<String, ItemModelGenerator, Identifier> upload, Model twoLayers) {
        List<SelectItemModel.SwitchCase<RegistryKey<RingMetal>>> metals = new ArrayList<>();
        for (RegistryKey<RingMetal> metal : RingMetalRegistry.ALL) {
            String name = RingMetalRegistry.name(metal);
            metals.add(ItemModels.switchCase(metal, ItemModels.condition(ItemModels.hasComponentProperty(DataComponentTypesME.GEM_TYPE),
                    ItemModels.basic(upload.apply("item/ring/ring_set" + size + "_" + name, itemModelGenerator)),
                    ItemModels.basic(upload.apply("item/ring/ring" + size + "_" + name, itemModelGenerator)))));
        }
        ItemModel.Unbaked ring = ItemModels.select(new ComponentSelectProperty<>(DataComponentTypesME.RING_METAL),
                ItemModels.basic(MiddleEarth.id("item/ring/ring" + size + "_gold")), metals);

        List<SelectItemModel.SwitchCase<RegistryKey<GemType>>> gems = new ArrayList<>();
        for (RegistryKey<GemType> gemType : GemTypeRegistry.ALL) {
            String overlay = GEM_OVERLAYS.get(gemType);
            Identifier ringGem = MiddleEarth.id("item/ring/gem" + size + "_" + GemTypeRegistry.name(gemType));
            Identifier gemModel = overlay != null
                    ? twoLayers.upload(ringGem, TextureMap.layered(
                            ringGem, MiddleEarth.id("item/" + overlay + "/ring_gem" + size)), itemModelGenerator.modelCollector)
                    : upload.apply("item/ring/gem" + size + "_" + GemTypeRegistry.name(gemType), itemModelGenerator);
            gems.add(ItemModels.switchCase(gemType, ItemModels.basic(gemModel)));
        }
        ItemModel.Unbaked gem = ItemModels.select(new ComponentSelectProperty<>(DataComponentTypesME.GEM_TYPE),
                new EmptyItemModel.Unbaked(), gems);

        Identifier heated = upload.apply("item/ring/ring" + size + "_heated", itemModelGenerator);
        return new HeatItemModel.Unbaked(ItemModels.composite(ring, gem), heated);
    }

    private void registerRingLore(ItemModelGenerator itemModelGenerator) {
        // Each tier's sprite with a grey tie layer tinted in the word's colour.
        List<RangeDispatchItemModel.Entry> scrolls = new ArrayList<>();
        ItemModel.Unbaked tattered = null;
        for (RingScrollTier tier
                : RingScrollTier.values()) {
            Identifier base = MiddleEarth.id("item/ring_lore/inscription_scroll/" + tier.asString());
            Identifier model = Models.GENERATED_TWO_LAYERS.upload(base,
                    TextureMap.layered(base, base.withSuffixedPath("_tie")), itemModelGenerator.modelCollector);
            ItemModel.Unbaked tinted = ItemModels.tinted(model, new ConstantTintSource(-1),
                    new InscriptionWordTintSource());
            if (tier.ordinal() == 0) {
                tattered = tinted;
            } else {
                scrolls.add(ItemModels.rangeDispatchEntry(tinted, tier.ordinal()));
            }
        }
        itemModelGenerator.output.accept(ToolItemsME.INSCRIPTION_SCROLL, ItemModels.rangeDispatch(
                new InscriptionScrollLookProperty(), tattered, scrolls));

        // Every sheet in every ink: the atlas palette-swaps the sheets into these sprites.
        List<SelectItemModel.SwitchCase<String>> pages = new ArrayList<>();
        for (String sheet : RingLorePage.SHEETS) {
            for (String ink : RingLorePage.INKS) {
                pages.add(ItemModels.switchCase(sheet + "_" + ink,
                        ItemModels.basic(uploadRingSprite("item/ring_lore/page/" + sheet + "_" + ink, itemModelGenerator))));
            }
        }
        itemModelGenerator.output.accept(ToolItemsME.LOST_LORE_PAGE, ItemModels.select(
                new LorePageLookProperty(),
                ItemModels.basic(MiddleEarth.id("item/ring_lore/page/normal_iron_gall")), pages));
        // Every built-in tome texture at every wear stage.
        List<SelectItemModel.SwitchCase<String>> tomes = new ArrayList<>();
        for (String texture : RingLoreTomeRegistry.TEXTURES) {
            for (String wear : RingLore.WEAR_NAMES) {
                tomes.add(ItemModels.switchCase(texture + "_" + wear,
                        ItemModels.basic(uploadRingSprite("item/ring_lore/tome/" + texture + "_" + wear, itemModelGenerator))));
            }
        }
        itemModelGenerator.output.accept(ToolItemsME.RING_LORE_TOME, ItemModels.select(
                new RingLoreTomeLookProperty(),
                ItemModels.basic(MiddleEarth.id("item/ring_lore/tome/craft_of_the_mirdain_ruined")), tomes));
    }

    // the ring and its gems use a parent with small hand, ground and frame transforms, so it is held at its real size
    private static final Model SMALL_ITEM = new Model(Optional.of(MiddleEarth.id("item/ring/small_item")), Optional.empty(), TextureKey.LAYER0);
    private static final Model SMALL_ITEM_TWO_LAYERS = new Model(Optional.of(MiddleEarth.id("item/ring/small_item")), Optional.empty(),
            TextureKey.LAYER0, TextureKey.LAYER1);

    private static Identifier uploadSmallRingSprite(String sprite, ItemModelGenerator itemModelGenerator) {
        Identifier id = MiddleEarth.id(sprite);
        return SMALL_ITEM.upload(id, TextureMap.layer0(id), itemModelGenerator.modelCollector);
    }

    private static Identifier uploadRingSprite(String sprite, ItemModelGenerator itemModelGenerator) {
        Identifier id = MiddleEarth.id(sprite);
        return Models.GENERATED.upload(id, TextureMap.layer0(id), itemModelGenerator.modelCollector);
    }

    public final void registerPalettedItem(Item item, ItemModelGenerator itemModelGenerator) {
        Identifier identifierItem = Identifier.of(MiddleEarth.MOD_ID, "item/" + Registries.ITEM.getId(item).getPath());

        Identifier identifier2 = TextureMap.getId(item);

        List<SelectItemModel.SwitchCase<RegistryKey<ArmorTrimMaterial>>> list = new ArrayList<>(TRIM_MATERIALS.size());
        ItemModelGenerator.TrimMaterial trimMaterial;
        ItemModel.Unbaked unbaked;

        for (Iterator<ItemModelGenerator.TrimMaterial> var9 = TRIM_MATERIALS.iterator(); var9.hasNext(); list.add(ItemModels.switchCase(trimMaterial.materialKey(), unbaked))) {
            trimMaterial = var9.next();
            Identifier identifier4 = identifierItem.withSuffixedPath("_" + trimMaterial.assets().base().suffix() + "_trim");

            itemModelGenerator.uploadArmor(identifier4, identifier2,
                    Identifier.of(MiddleEarth.MOD_ID, "trims/" + identifierItem.getPath().replaceAll("item", "items") + "_trim" + "_" + trimMaterial.assets().base().suffix()));
            unbaked = ItemModels.basic(identifier4);
        }

        ItemModel.Unbaked unbaked2;
        Models.GENERATED.upload(identifierItem, TextureMap.layer0(identifier2), itemModelGenerator.modelCollector);
        unbaked2 = ItemModels.basic(identifierItem);

        Identifier hotModel = itemModelGenerator.registerSubModel(item, "_hot", Models.GENERATED);

        itemModelGenerator.output.accept(item, new HeatItemModel.Unbaked(ItemModels.select(new TrimMaterialProperty(), unbaked2, list), hotModel));
    }

    public final void registerHotIngotsItem(Item item, ItemModelGenerator itemModelGenerator) {
        ItemModel.Unbaked unbakedItem = ItemModels.basic(itemModelGenerator.upload(item, Models.GENERATED));
        String idPath = "ingot_hot";
        if(item == ResourceItemsME.BRONZE_INGOT || item == ResourceItemsME.BRASS_INGOT) {
            idPath = "medium_ingot_hot";
        } else if(item == ResourceItemsME.TIN_INGOT || item == ResourceItemsME.ZINC_INGOT) {
            idPath = "cube_ingot_hot";
        } else if(item == ResourceItemsME.LEAD_INGOT) {
            idPath = "tall_small_ingot_hot";
        } else if(item == ResourceItemsME.EDHEL_STEEL_INGOT || item == ResourceItemsME.MITHRIL_INGOT) {
            idPath = "small_ingot_hot";
        } else if(item == ResourceItemsME.KHAZAD_STEEL_INGOT || item == ResourceItemsME.THIKIL_MAHALUL_INGOT) {
            idPath = "tall_ingot_hot";
        } else if(item == ResourceItemsME.BURZUM_STEEL_INGOT) {
            idPath = "thick_ingot_hot";
        } else if(item == ResourceItemsME.CRUDE_INGOT) {
            idPath = "crude_ingot_hot";
        }

        Identifier textureId = MiddleEarth.idFilePath( "item", idPath);
        Identifier hotModel = Models.GENERATED.upload(ModelIds.getItemSubModelId(item, "_hot"),
                TextureMap.layer0(textureId), itemModelGenerator.modelCollector);

        itemModelGenerator.output.accept(item, new HeatItemModel.Unbaked(unbakedItem, hotModel));
    }

    public final void registerHotNuggetItem(Item item, ItemModelGenerator itemModelGenerator) {
        ItemModel.Unbaked unbakedItem = ItemModels.basic(itemModelGenerator.upload(item, Models.GENERATED));
        // each metal's nugget has its own outline, so each has its own hot texture
        Identifier textureId = MiddleEarth.idFilePath("item", Registries.ITEM.getId(item).getPath() + "_hot");
        Identifier hotModel = Models.GENERATED.upload(ModelIds.getItemSubModelId(item, "_hot"),
                TextureMap.layer0(textureId), itemModelGenerator.modelCollector);

        itemModelGenerator.output.accept(item, new HeatItemModel.Unbaked(unbakedItem, hotModel));
    }

    public final void registerHotItem(Item item, ItemModelGenerator itemModelGenerator) {
        ItemModel.Unbaked unbakedItem = ItemModels.basic(itemModelGenerator.upload(item, Models.GENERATED));
        ItemModel.Unbaked unbakedHotItem = ItemModels.basic(itemModelGenerator.registerSubModel(item, "_hot", Models.GENERATED));

        itemModelGenerator.output.accept(item, ItemModels.condition(new HotComponentProperty(), unbakedHotItem, unbakedItem));
    }

}
