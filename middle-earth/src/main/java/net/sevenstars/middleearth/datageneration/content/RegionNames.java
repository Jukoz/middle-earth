package net.sevenstars.middleearth.datageneration.content;

import java.util.Map;

// English for the generated en_us file, by region id
public class RegionNames {
    public record Name(String name, String subtitle) {}

    public static final Map<String, Name> ENGLISH = Map.ofEntries(
            // ERIADOR
            region("shire", "The Shire", "Home of the Hobbits"),
            region("white_downs", "The White Downs", "Home of the Free Fair"),
            region("old_forest", "The Old Forest", "Where the trees whisper"),
            region("barrow_downs", "The Barrow-downs", "Tyrn Gorthad"),
            region("arthedain", "Arthedain", "Realm of the Edain"),
            region("cardolan", "Cardolan", "Fallen land of the Dúnedain"),
            region("rhudaur", "Rhudaur", "Once in league with Angmar"),
            region("angmar", "Angmar", "Realm of the Witch-king"),
            region("hills_of_evendim", "Hills of Evendim", "Emyn Uial"),
            region("north_downs", "The North Downs", "By Norbury of the Kings"),
            region("angle", "The Angle", "Between Hoarwell and Loudwater"),
            region("trollshaws", "The Trollshaws", "The Trolls' Wood"),
            region("high_moor", "The High Moor", "At the feet of the Misty Mountains"),
            region("eregion", "Eregion", "Hollin, Land of Holly"),
            region("minhiriath", "Minhiriath", "Between the Rivers"),
            region("enedwaith", "Enedwaith", "The Middle Region"),
            region("dunland", "Dunland", "Land of the Dunlendings"),
            region("lindon", "Lindon", "Land of the Grey Havens"),
            region("blue_mountains", "The Blue Mountains", "Ered Luin"),
            region("western_isles", "The Western Isles", "Remnants of Beleriand"),
            region("forodwaith", "Forodwaith", "The Northern Waste"),
            region("forochel", "Forochel", "Land of the Snowmen"),

            // MISTY MOUNTAINS & VALES OF ANDUIN
            region("misty_mountains", "The Misty Mountains", "Hithaeglir"),
            region("caradhras", "Caradhras", "Redhorn the Cruel"),
            region("celebdil", "Celebdil", "The Silvertine"),
            region("fanuidhol", "Fanuidhol", "Cloudyhead"),
            region("gundabad", "Gundabad", "Where Durin awoke"),
            region("vales_of_anduin", "Vales of Anduin", "Land of the Great River"),
            region("lothlorien", "Lothlórien", "The Golden Wood"),
            region("fangorn_forest", "Fangorn Forest", "The Entwood"),

            // RHOVANION
            region("mirkwood", "Mirkwood", "Once Greenwood the Great"),
            region("mountains_of_mirkwood", "Mountains of Mirkwood", "Emyn Duir"),
            region("dol_guldur", "Dol Guldur", "Hill of Sorcery"),
            region("woodland_realm", "The Woodland Realm", "Realm of the Elvenking"),
            region("east_bight", "The East Bight", "Clearing of the Northmen"),
            region("long_lake", "The Long Lake", "Waters of Esgaroth"),
            region("long_marshes", "The Long Marshes", "Fens of the Forest River"),
            region("dale", "Dale", "Realm of the Bardings"),
            region("lonely_mountain", "The Lonely Mountain", "Erebor"),
            region("desolation_of_the_dragon", "Desolation of the Dragon", "Burned by Smaug"),
            region("iron_hills", "The Iron Hills", "Home of the Longbeards"),
            region("grey_mountains", "The Grey Mountains", "Ered Mithrin"),
            region("withered_heath", "The Withered Heath", "Breeding-ground of dragons"),
            region("rhovanion", "Rhovanion", "Wilderland"),
            region("brown_lands", "The Brown Lands", "Lost gardens of the Entwives"),
            region("dorwinion", "Dorwinion", "Land of Vineyards"),
            region("rhun", "Rhûn", "The East"),
            region("sea_of_rhun", "Sea of Rhûn", "The Inland Sea"),

            // ROHAN & ISENGARD
            region("rohan", "Rohan", "The Riddermark"),
            region("wold", "The Wold", "Uplands of the Riddermark"),
            region("isengard", "Isengard", "The Iron Fortress"),
            region("nan_curunir", "Nan Curunír", "The Wizard's Vale"),
            region("white_mountains", "The White Mountains", "Ered Nimrais"),
            region("druwaith_iaur", "Drúwaith Iaur", "The Old Púkel-land"),

            // GONDOR
            region("gondor", "Gondor", "The South-kingdom"),
            region("anorien", "Anórien", "Sunlending"),
            region("pelennor_fields", "The Pelennor Fields", "Townlands of Minas Tirith"),
            region("osgiliath", "Osgiliath", "Citadel of the Stars"),
            region("ithilien", "Ithilien", "Land of the Moon"),
            region("lossarnach", "Lossarnach", "Flowery Arnach"),
            region("lebennin", "Lebennin", "Land of Five Streams"),
            region("belfalas", "Belfalas", "Land of the Prince"),
            region("lamedon", "Lamedon", "Beneath the White Mountains"),
            region("blackroot_vale", "Blackroot Vale", "Vale of the Morthond"),
            region("ethir_anduin", "Ethir Anduin", "Mouths of the Great River"),
            region("tolfalas", "Tolfalas", "Isle of the Bay of Belfalas"),
            region("harondor", "Harondor", "South Gondor"),

            // BORDERS OF MORDOR
            region("emyn_muil", "Emyn Muil", "The Drear Hills"),
            region("sarn_gebir", "Sarn Gebir", "Rapids of the Great River"),
            region("nen_hithoel", "Nen Hithoel", "The Mist-cool Water"),
            region("nindalf", "Nindalf", "The Wetwang"),
            region("dead_marshes", "The Dead Marshes", "Mere of Dead Faces"),
            region("dagorlad", "Dagorlad", "The Battle Plain"),

            // MORDOR
            region("mordor", "Mordor", "The Land of Shadow"),
            region("gorgoroth", "Gorgoroth", "Valley of Terror"),
            region("mount_doom", "Mount Doom", "Orodruin"),
            region("udun", "Udûn", "The Dark Pit"),
            region("morgul_vale", "Morgul Vale", "Imlad Morgul"),
            region("ephel_duath", "Ephel Dúath", "Mountains of Shadow"),
            region("ered_lithui", "Ered Lithui", "The Ash Mountains"),
            region("nurn", "Núrn", "Slave-fields of Mordor"),
            region("sea_of_nurnen", "Sea of Núrnen", "The Sad Water"),

            // THE SOUTH
            region("harad", "Harad", "The Sunlands"),
            region("umbar", "Umbar", "Haven of the Corsairs")
    );

    private static Map.Entry<String, Name> region(String id, String name, String subtitle) {
        return Map.entry(id, new Name(name, subtitle));
    }
}
