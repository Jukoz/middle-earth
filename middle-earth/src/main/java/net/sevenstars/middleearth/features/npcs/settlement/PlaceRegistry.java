package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.pools.BrigandNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.DalishNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.EreborNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.GondorianNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.GundabadNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.IsengardNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.LorienNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.MordorNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.RohirricNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.ShireNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.WoodlandRealmNpcClassPool;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

public class PlaceRegistry {
    public static final RegistryKey<Place> BRIGAND_DUNGEON = key("brigand_dungeon_pool");
    public static final RegistryKey<Place> DALE_VILLAGE = key("dale_village_pool");
    public static final RegistryKey<Place> DALE_KEEP = key("dale_keep_pool");
    public static final RegistryKey<Place> EREBOR_GENERIC = key("erebor_generic_pool");
    public static final RegistryKey<Place> GONDOR_VILLAGE = key("gondor_village_pool");
    public static final RegistryKey<Place> GONDOR_LORD = key("gondor_lord_pool");
    public static final RegistryKey<Place> GUNDABAD_CAMP = key("gundabad_camp_pool");
    public static final RegistryKey<Place> ISENGARD_CAMP = key("isengard_camp_pool");
    public static final RegistryKey<Place> LOTHLORIEN_HAMLET = key("lothlorien_hamlet_pool");
    public static final RegistryKey<Place> MORDOR_CAMP = key("mordor_camp_pool");
    public static final RegistryKey<Place> MORIA_HALL = key("moria_hall_pool");
    public static final RegistryKey<Place> ROHAN_VILLAGE = key("rohan_village_pool");
    public static final RegistryKey<Place> ROHAN_MILITARY = key("rohan_military_pool");
    public static final RegistryKey<Place> SHIRE_VILLAGE = key("shire_village_pool");
    public static final RegistryKey<Place> WOODLAND_REALM_HAMLET = key("woodland_realm_hamlet_pool");
    public static final RegistryKey<Place> WOODLAND_REALM_HALL = key("woodland_realm_hall_pool");

    // A nest says who lives in a bed, never what they do: the job is on the bed. Folk may roll militia, workers are the plain worker class
    public static void bootstrap(Registerable<Place> context) {
        context.register(BRIGAND_DUNGEON, Place.builder()
                .nest("thug", Nest.people()
                        .add(BrigandNpcClassPool.THUG, 1))
                .nest("bandit", Nest.people()
                        .add(BrigandNpcClassPool.THIEF, 3)
                        .add(BrigandNpcClassPool.THUG, 2)
                        .add(BrigandNpcClassPool.MERCENARY, 1))
                .nest("prisoner", prisoners())
                .nest("mercenary", Nest.people()
                        .add(BrigandNpcClassPool.MERCENARY, 1))
                .nest("leader", Nest.people()
                        .add(BrigandNpcClassPool.CHIEFTAIN, 1)).build());

        context.register(DALE_VILLAGE, Place.builder()
                .nest("folk", Nest.people()
                        .add(DalishNpcClassPool.PEASANT, 3)
                        .add(DalishNpcClassPool.MILITIA, 1))
                .nest("worker", Nest.people()
                        .add(DalishNpcClassPool.PEASANT, 1)).build());

        context.register(DALE_KEEP, Place.builder()
                .nest("leader", Nest.people()
                        .add(DalishNpcClassPool.VETERAN, 1)
                        .add(DalishNpcClassPool.SERGEANT, 2))
                .nest("worker", Nest.people()
                        .add(DalishNpcClassPool.PEASANT, 1))
                .nest("prisoner", prisoners())
                .nest("soldier", Nest.people()
                        .add(DalishNpcClassPool.SOLDIER, 4)
                        .add(DalishNpcClassPool.ARCHER, 3)
                        .add(DalishNpcClassPool.MILITIA, 2))
                .nest("elite", Nest.people()
                        .add(DalishNpcClassPool.KNIGHT, 4)
                        .add(DalishNpcClassPool.VETERAN, 3)
                        .add(DalishNpcClassPool.SOLDIER, 2)).build());

        context.register(EREBOR_GENERIC, Place.builder()
                .nest("leader", Nest.people()
                        .add(EreborNpcClassPool.LEADER, 1))
                .nest("guard", Nest.people()
                        .add(EreborNpcClassPool.VETERAN, 1)
                        .add(EreborNpcClassPool.GATEWARDEN, 1)
                        .add(EreborNpcClassPool.ELITE, 1))
                .nest("soldier", Nest.people()
                        .add(EreborNpcClassPool.SOLDIER, 3)
                        .add(EreborNpcClassPool.ARCHER, 2)
                        .add(EreborNpcClassPool.MILITIA, 5))
                .nest("worker", Nest.people()
                        .add(EreborNpcClassPool.PEASANT, 1))
                .nest("prisoner", prisoners()).build());

        context.register(GONDOR_VILLAGE, Place.builder()
                .nest("folk", Nest.people()
                        .add(GondorianNpcClassPool.PEASANT, 3)
                        .add(GondorianNpcClassPool.MILITIA, 1))
                .nest("worker", Nest.people()
                        .add(GondorianNpcClassPool.PEASANT, 1)).build());

        context.register(GONDOR_LORD, Place.builder()
                .nest("leader", Nest.people()
                        .add(GondorianNpcClassPool.LEADER, 1))
                .nest("guard", Nest.people()
                        .add(GondorianNpcClassPool.VETERAN, 1)
                        .add(GondorianNpcClassPool.KNIGHT, 1))
                .nest("soldier", Nest.people()
                        .add(GondorianNpcClassPool.VETERAN, 2)
                        .add(GondorianNpcClassPool.SOLDIER, 3)
                        .add(GondorianNpcClassPool.MILITIA, 5))
                .nest("worker", Nest.people()
                        .add(GondorianNpcClassPool.PEASANT, 1))
                .nest("prisoner", prisoners()).build());

        context.register(GUNDABAD_CAMP, goblins().build());

        context.register(ISENGARD_CAMP, Place.builder()
                .nest("folk", Nest.people()
                        .add(IsengardNpcClassPool.SNAGA, 1)
                        .add(IsengardNpcClassPool.WARRIOR, 1))
                .nest("worker", Nest.people()
                        .add(IsengardNpcClassPool.SNAGA, 1))
                .nest("soldier", Nest.people()
                        .add(IsengardNpcClassPool.WARRIOR, 1)
                        .add(IsengardNpcClassPool.URUK_HAI_SCOUT, 1)
                        .add(IsengardNpcClassPool.URUK_HAI_SOLDIER, 1))
                .nest("elite", Nest.people()
                        .add(IsengardNpcClassPool.URUK_HAI_BERSERKER, 1)
                        .add(IsengardNpcClassPool.URUK_HAI_VETERAN, 1))
                .nest("guard", Nest.people()
                        .add(IsengardNpcClassPool.ORTHANC_GUARD, 1)).build());

        context.register(LOTHLORIEN_HAMLET, Place.builder()
                .nest("folk", Nest.people()
                        .add(LorienNpcClassPool.CIVILIAN, 4)
                        .add(LorienNpcClassPool.SENTINEL, 2)
                        .add(LorienNpcClassPool.RANGER, 1))
                .nest("worker", Nest.people()
                        .add(LorienNpcClassPool.CIVILIAN, 1))
                .nest("warrior", Nest.people()
                        .add(LorienNpcClassPool.WARRIOR, 1)).build());

        context.register(MORDOR_CAMP, Place.builder()
                .nest("folk", Nest.people()
                        .add(MordorNpcClassPool.SNAGA, 1)
                        .add(MordorNpcClassPool.SCOUT, 1)
                        .add(MordorNpcClassPool.MILITIA, 1))
                .nest("worker", Nest.people()
                        .add(MordorNpcClassPool.SNAGA, 1))
                .nest("warrior", Nest.people()
                        .add(MordorNpcClassPool.WARRIOR, 1)).build());

        context.register(MORIA_HALL, goblins().build());

        context.register(ROHAN_VILLAGE, Place.builder()
                .nest("folk", Nest.people()
                        .add(RohirricNpcClassPool.PEASANT, 3)
                        .add(RohirricNpcClassPool.MILITIA, 1))
                .nest("worker", Nest.people()
                        .add(RohirricNpcClassPool.PEASANT, 1)).build());

        context.register(ROHAN_MILITARY, Place.builder()
                .nest("soldier", Nest.people()
                        .add(RohirricNpcClassPool.SOLDIER, 3)
                        .add(RohirricNpcClassPool.KNIGHT, 1))
                .nest("guard", Nest.people()
                        .add(RohirricNpcClassPool.ROYAL_GUARD, 1))
                .nest("leader", Nest.people()
                        .add(RohirricNpcClassPool.EORLING_MARSHAL, 1)).build());

        // Every hobbit is a plain peasant, so there are no workers apart from the folk
        context.register(SHIRE_VILLAGE, Place.builder()
                .nest("folk", Nest.people()
                        .add(ShireNpcClassPool.PEASANT, 1))
                .nest("shirriff", Nest.people()
                        .add(ShireNpcClassPool.SHIRRIFF, 1)
                        .add(ShireNpcClassPool.MILITIA, 1)).build());

        context.register(WOODLAND_REALM_HAMLET, Place.builder()
                .nest("folk", Nest.people()
                        .add(WoodlandRealmNpcClassPool.RANGER, 1)
                        .add(WoodlandRealmNpcClassPool.ARTISAN, 2))
                .nest("worker", Nest.people()
                        .add(WoodlandRealmNpcClassPool.ARTISAN, 1)).build());

        context.register(WOODLAND_REALM_HALL, Place.builder()
                .nest("leader", Nest.people()
                        .add(WoodlandRealmNpcClassPool.COMMANDER, 1))
                .nest("worker", Nest.people()
                        .add(WoodlandRealmNpcClassPool.ARTISAN, 1))
                .nest("prisoner", prisoners())
                .nest("soldier", Nest.people()
                        .add(WoodlandRealmNpcClassPool.WARRIOR, 3)
                        .add(WoodlandRealmNpcClassPool.RANGER, 2)
                        .add(WoodlandRealmNpcClassPool.HUNTER, 2)
                        .add(WoodlandRealmNpcClassPool.LANCER, 1))
                .nest("elite", Nest.people()
                        .add(WoodlandRealmNpcClassPool.WARRIOR, 1)
                        .add(WoodlandRealmNpcClassPool.ELVEN_KINGS_GUARD, 2)
                        .add(WoodlandRealmNpcClassPool.WARDEN_OF_THE_GLADE, 2)).build());
    }

    private static RegistryKey<Place> key(String name) {
        return RegistryKey.of(DynamicRegistriesME.PLACE, MiddleEarth.id(name));
    }

    // The nests of a goblin place, which Gundabad and Moria share
    private static Place.Builder goblins() {
        return Place.builder()
                .nest("folk", Nest.people()
                        .add(GundabadNpcClassPool.GOBLIN, 1)
                        .add(GundabadNpcClassPool.MILITIA, 1))
                .nest("worker", Nest.people()
                        .add(GundabadNpcClassPool.GOBLIN, 1))
                .nest("soldier", Nest.people()
                        .add(GundabadNpcClassPool.WARRIOR, 2)
                        .add(GundabadNpcClassPool.SCOUT, 1))
                .nest("elite", Nest.people()
                        .add(GundabadNpcClassPool.VETERAN, 1));
    }

    // Who is held in a cell
    private static Nest.Builder prisoners() {
        return Nest.people()
                .add(BrigandNpcClassPool.THIEF, 1)
                .add(BrigandNpcClassPool.THUG, 1);
    }
}
