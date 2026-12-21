package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.shire.ShireTexturePresetsPool;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class ShireNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.SHIRE);

    private static final int DARK_BEIGE = 0xa89371;
    private static final int DARK_GREEN = 0x336339;
    private static final int BROWN = 0x59341e;
    private static final int DARK = 0x342c27;

    public static final RegistryKey<NpcClass> PEASANT = POOL.define("peasant", NpcClass.builder(RaceRegistry.HOBBIT, ShireTexturePresetsPool.PEASANT, NpcClass.CIVILIAN_XP, Routine.TIMID_DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.CHAPERON, 2)
                    .add(EquipmentItemsME.STRAW_HAT, 2)
                    .add(EquipmentItemsME.WOVEN_HAT, 2)
                    .none(12))));

    public static final RegistryKey<NpcClass> MILITIA = POOL.define("militia", NpcClass.builder(RaceRegistry.HOBBIT, ShireTexturePresetsPool.MILITIA, NpcClass.SOLDIER_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.STRAW_HAT, 2)
                    .add(EquipmentItemsME.WOVEN_HAT, 2)
                    .add(EquipmentItemsME.BYCOCKET, 2, color(BROWN))
                    .add(EquipmentItemsME.KETTLE_HAT))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GAMBESON, color(DARK))
                    .add(EquipmentItemsME.GAMBESON, color(DARK_BEIGE))
                    .add(EquipmentItemsME.GAMBESON, color(BROWN))
                    .add(EquipmentItemsME.ARMING_COAT, color(DARK), cape(BackAttachmentsME.CLOAK, DARK))
                    .add(EquipmentItemsME.ARMING_COAT, color(DARK_BEIGE), cape(BackAttachmentsME.CLOAK, DARK))
                    .add(EquipmentItemsME.ARMING_COAT, color(BROWN), cape(BackAttachmentsME.CLOAK, DARK)))
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.BRONZE_SWORD)
                    .add(Items.IRON_SWORD)
                    .add(WeaponItemsME.STEEL_SWORD))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none(3)
                    .add(WeaponItemsME.ROUND_SHIELD))));

    public static final RegistryKey<NpcClass> BOUNDER = POOL.define("bounder", NpcClass.builder(RaceRegistry.HOBBIT, ShireTexturePresetsPool.MILITIA, NpcClass.SOLDIER_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.BYCOCKET, 2, color(DARK_GREEN))
                    .add(EquipmentItemsME.BYCOCKET, 2, color(BROWN))
                    .add(EquipmentItemsME.CHAPERON)
                    .none(2))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GAMBESON, color(DARK_GREEN), cape(BackAttachmentsME.CLOAK, BROWN))
                    .add(EquipmentItemsME.GAMBESON, color(BROWN), cape(BackAttachmentsME.CLOAK, DARK_GREEN))
                    .add(EquipmentItemsME.ARMING_COAT, color(DARK_BEIGE), cape(BackAttachmentsME.CLOAK, DARK_GREEN)))
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(Items.BOW, 3)
                    .add(WeaponItemsME.BRONZE_SWORD)
                    .add(Items.IRON_SWORD))
                .none(EquipmentSlot.OFFHAND)
                .sidearm(WeaponItemsME.BRONZE_DAGGER)));

    public static final RegistryKey<NpcClass> SHIRRIFF = POOL.define("shirriff", NpcClass.builder(RaceRegistry.HOBBIT, ShireTexturePresetsPool.SHIRRIFF, NpcClass.VETERAN_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.SHIRRIFF_HAT)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.SURCOAT, color(DARK_BEIGE))
                    .add(EquipmentItemsME.SURCOAT, color(DARK_GREEN)))
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.STEEL_SWORD)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none(3)
                    .add(ToolItemsME.PIPE, 3)
                    .add(ToolItemsME.CLAY_PIPE, 2)
                    .add(ToolItemsME.BRIMMINGBEND_PIPE)
                    .add(Items.BOOK))));
}
