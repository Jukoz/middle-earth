package net.sevenstars.middleearth.features.npcs;

import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.races.Race;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// The names of each people. They are the same in every language
public class NpcNames {
    // Blocks round a new resident or wild NPC within which it takes no name in use
    private static final int NEIGHBOURS = 160;

    // Orcs have one list for both
    private record Names(List<String> men, List<String> women) {}

    private static final Names ORCS = names("Azgur, Bolgrat, Dushnak, Fagrub, Ghashur, Gorzak, Grishnar, Hargul, Krimpak, Lugrat, Mauzog, Nazdur, Orgush, Radbag, Shagram, Snagrat, Ufgash, Urzul, Yazgat, Zagdush, Balgur, Brughash, Drubnak, Gashnar, Grubak, Kruldug, Lagdur, Mugrish, Rukhnar, Skurgat, Throqash, Uzgrim");
    private static final Names NORTHMEN = names("Alrik, Arn, Asmund, Bersi, Brandur, Dagmar, Eskil, Finn, Gunnar, Halvard, Ivar, Ketil, Leif, Orm, Ragnar, Sigurd, Stigr, Torsten, Ulf, Yngvar, Aki, Bjorn, Egil, Einar, Frode, Geir, Hakon, Helgi, Knut, Olaf, Roald, Sven",
            "Alfhild, Asta, Bergljot, Dagny, Eira, Embla, Frida, Gudrun, Hilda, Inga, Liv, Ragna, Runa, Signe, Sigrid, Solveig, Thora, Tove, Unn, Ylva");
    private static final Names DUNEDAIN = names("Adrahil, Amlach, Angbor, Arandur, Baranor, Belecthor, Borlas, Cirion, Dervorin, Duilin, Egalmoth, Forlong, Golasgil, Hallas, Hirluin, Ingold, Malbeth, Orodir, Targon, Turamir, Aldamir, Belegorn, Calmacil, Derufin, Elatan, Falastur, Galador, Herion, Minardil, Ostoher, Tarannon, Vorondil",
            "Aerwen, Almarian, Andril, Berethil, Elwen, Emeldir, Finduil, Gilwen, Gloredhel, Hareth, Ivorwen, Laurien, Lothwen, Meleth, Meneliel, Mirien, Morneth, Riannel, Silmarien, Vidumavi");

    private static final Map<RegistryKey<Race>, Names> RACES = Map.of(
            RaceRegistry.ELF, names("Aerandir, Amdiron, Belegon, Calion, Celebron, Curuion, Daeron, Edhelon, Faelon, Galdaer, Gelmir, Haldion, Ithilion, Laeron, Lindaer, Maethor, Nestron, Orodren, Saeron, Thalion",
                    "Aerin, Amareth, Celebreth, Eirien, Eleniel, Faeleth, Gaelin, Glirien, Idhrien, Iorwen, Laerwen, Lalaith, Lothiel, Mirwen, Nimlas, Nimriel, Rinniel, Silivren, Tinuel, Uilos"),
            RaceRegistry.DWARF, names("Andvar, Balfur, Brokk, Burin, Dolgar, Durak, Farin, Flosi, Frar, Gimrod, Grerin, Hanar, Hornbor, Loni, Nali, Narvi, Skafid, Skirfir, Thrar, Virfir",
                    "Bryndis, Dagna, Eydis, Gerda, Groa, Halldis, Hervor, Hjordis, Jorunn, Kara, Oddny, Ragnhild, Runhild, Sigdis, Svana, Thordis, Thyra, Valdis, Vigdis, Yrsa"),
            RaceRegistry.HOBBIT, names("Adalgrim, Andwise, Blanco, Bodo, Cotman, Doderic, Dudo, Erling, Falco, Griffo, Halfred, Hending, Hobson, Largo, Longo, Milo, Minto, Odo, Tolman, Wilcome",
                    "Amaranth, Asphodel, Belba, Bell, Celandine, Daisy, Dora, Eglantine, Gilly, Hilda, Linda, Lily, Marigold, May, Myrtle, Pansy, Peony, Poppy, Primula, Ruby"),
            RaceRegistry.ORC, ORCS,
            RaceRegistry.URUK, ORCS,
            RaceRegistry.SNAGA, ORCS,
            RaceRegistry.GOBLIN, ORCS);

    // Men differ by realm. The Black Numenoreans of Mordor are kin to Gondor
    private static final Map<RegistryKey<Faction>, Names> REALMS_OF_MEN = Map.of(
            FactionRegistry.ROHAN, names("Aldhelm, Beornred, Cenred, Ceorl, Deorwin, Eadric, Eadwulf, Folcred, Fram, Garulf, Godric, Guthlaf, Heorstan, Herefara, Holdwine, Leofric, Osric, Wulfgar, Wulfstan, Wynstan, Aelfric, Brytta, Cuthred, Dunstan, Edric, Grimwald, Haleth, Hereward, Leofstan, Oswin, Sigeric, Wilfrid",
                    "Aelfled, Aelfwyn, Beornwyn, Cwen, Cyneburg, Eadgyth, Ealswith, Edlyn, Frithswith, Godgifu, Godwyn, Hildeburg, Hildeth, Leofwyn, Mildred, Osgyth, Sunngifu, Wulfrun, Wynflaed, Wynn"),
            FactionRegistry.GONDOR, DUNEDAIN,
            FactionRegistry.MORDOR, DUNEDAIN);

    private static Names names(String all) {
        return names(all, all);
    }

    private static Names names(String men, String women) {
        return new Names(List.of(men.split(", ")), List.of(women.split(", ")));
    }

    // The names in use round a spot
    static Set<String> near(ServerWorld world, BlockPos pos) {
        return world.getEntitiesByClass(NpcEntity.class, new Box(pos).expand(NEIGHBOURS), NpcEntity::hasIdentity).stream()
                .flatMap(npc -> npc.identity().name().stream()).collect(Collectors.toCollection(HashSet::new));
    }

    // One not taken, while there are any left
    static String roll(NpcClass npcClass, EntityCategories category, Set<String> taken, Random random) {
        Names names = npcClass.race() == RaceRegistry.HUMAN ? REALMS_OF_MEN.getOrDefault(npcClass.faction(), NORTHMEN) : RACES.get(npcClass.race());
        List<String> all = category == EntityCategories.FEMALE ? names.women : names.men;
        List<String> free = all.stream().filter(name -> !taken.contains(name)).toList();
        return Util.getRandom(free.isEmpty() ? all : free, random);
    }
}
