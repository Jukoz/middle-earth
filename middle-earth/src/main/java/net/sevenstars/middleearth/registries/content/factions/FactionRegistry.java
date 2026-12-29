package net.sevenstars.middleearth.registries.content.factions;

import net.minecraft.registry.Registerable;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.registries.content.factions.pools.*;
import net.sevenstars.middleearth.resources.datas.common.AffinityLevel;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.data.InitialDiplomacy;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnDataHandler;

import java.util.ArrayList;
import java.util.List;

import static net.sevenstars.middleearth.resources.datas.common.AffinityLevel.*;

public class FactionRegistry {
    private static final RegistryKey<Registry<Faction>> FACTION_KEY = DynamicRegistriesME.FACTION;

    public final static RegistryKey<Faction> GONDOR = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("gondor"));
    public final static RegistryKey<Faction> ROHAN = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("rohan"));
    public final static RegistryKey<Faction> DALE = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("dale"));
    public final static RegistryKey<Faction> LONGBEARDS = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("longbeards"));
    public final static RegistryKey<Faction> LONGBEARDS_EREBOR = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.idAggregate(LONGBEARDS.getValue().getPath(), "erebor"));
    public final static RegistryKey<Faction> LOTHLORIEN = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("lothlorien"));
    public final static RegistryKey<Faction> WOODLAND_REALM = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("woodland_realm"));
    public final static RegistryKey<Faction> MORDOR = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("mordor"));
    public final static RegistryKey<Faction> HOBGOBLIN_TRIBES =  DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("hobgoblin_tribes"));
    public final static RegistryKey<Faction> HOBGOBLIN_TRIBES_GUNDABAD =  DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.idAggregate(HOBGOBLIN_TRIBES.getValue().getPath(), "gundabad"));
    public final static RegistryKey<Faction> GOBLIN_TOWN =  DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("goblin_town"));
    public final static RegistryKey<Faction> MORIA =  DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("moria"));
    public final static RegistryKey<Faction> ISENGARD = DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("isengard"));
    public final static RegistryKey<Faction> SHIRE =  DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("shire"));
    public final static RegistryKey<Faction> BRIGAND =  DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("brigand"));
    public final static RegistryKey<Faction> WILD_GOBLINS =  DynamicRegistriesME.of(FACTION_KEY, MiddleEarth.id("wild_goblins"));

    private record Pair(RegistryKey<Faction> first, RegistryKey<Faction> second, AffinityLevel affinity) {
    }

    // Each pair stands once and holds both ways; a pair left out is neutral
    private static final List<Pair> DIPLOMACY = new ArrayList<>();

    static {
        pairs(FRIENDLY, GONDOR, ROHAN, DALE, LONGBEARDS, LONGBEARDS_EREBOR, LOTHLORIEN, WOODLAND_REALM, SHIRE);
        pairs(HOSTILE, GONDOR, MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, ROHAN, DALE, LONGBEARDS, LONGBEARDS_EREBOR, LOTHLORIEN, WOODLAND_REALM, SHIRE);
        pairs(HOSTILE, ROHAN, MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, DALE, LONGBEARDS, LONGBEARDS_EREBOR, LOTHLORIEN, WOODLAND_REALM, SHIRE);
        pairs(HOSTILE, DALE, MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD, BRIGAND, WILD_GOBLINS);
        pairs(ALLY, LONGBEARDS, LONGBEARDS_EREBOR);
        pairs(FRIENDLY, LONGBEARDS, LOTHLORIEN, WOODLAND_REALM, SHIRE);
        pairs(HOSTILE, LONGBEARDS, MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, LONGBEARDS_EREBOR, LOTHLORIEN, WOODLAND_REALM, SHIRE);
        pairs(HOSTILE, LONGBEARDS_EREBOR, MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, LOTHLORIEN, WOODLAND_REALM, SHIRE);
        pairs(HOSTILE, LOTHLORIEN, MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, WOODLAND_REALM, SHIRE);
        pairs(HOSTILE, WOODLAND_REALM, MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD);
        pairs(HOSTILE, MORDOR, SHIRE, BRIGAND, WILD_GOBLINS);
        pairs(ALLY, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD);
        pairs(FRIENDLY, HOBGOBLIN_TRIBES, GOBLIN_TOWN, MORIA, ISENGARD);
        pairs(HOSTILE, HOBGOBLIN_TRIBES, SHIRE, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD);
        pairs(HOSTILE, HOBGOBLIN_TRIBES_GUNDABAD, SHIRE, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, GOBLIN_TOWN, MORIA, ISENGARD);
        pairs(HOSTILE, GOBLIN_TOWN, SHIRE, BRIGAND, WILD_GOBLINS);
        pairs(FRIENDLY, MORIA, ISENGARD);
        pairs(HOSTILE, MORIA, SHIRE, BRIGAND, WILD_GOBLINS);
        pairs(HOSTILE, ISENGARD, SHIRE, BRIGAND, WILD_GOBLINS);
        pairs(HOSTILE, SHIRE, BRIGAND, WILD_GOBLINS);
        pairs(HOSTILE, BRIGAND, WILD_GOBLINS);
    }

    // The first faction against each of the others
    @SafeVarargs
    private static void pairs(AffinityLevel affinity, RegistryKey<Faction> first, RegistryKey<Faction>... others) {
        for(RegistryKey<Faction> other : others)
            DIPLOMACY.add(new Pair(first, other, affinity));
    }

    public static List<InitialDiplomacy> diplomacyOf(RegistryKey<Faction> faction) {
        List<InitialDiplomacy> diplomacy = new ArrayList<>();
        for(Pair pair : DIPLOMACY) {
            if(pair.first().equals(faction))
                diplomacy.add(new InitialDiplomacy(pair.second(), pair.affinity()));
            else if(pair.second().equals(faction))
                diplomacy.add(new InitialDiplomacy(pair.first(), pair.affinity()));
        }
        return diplomacy;
    }

    public static void bootstrap(Registerable<Faction> context) {
        RegistryEntryLookup<Faction> registryEntryLookup = context.getRegistryLookup(FACTION_KEY);

        register(context, registryEntryLookup, GONDOR, GondorFactionPool.GONDOR);
        register(context, registryEntryLookup, ROHAN, RohanFactionPool.ROHAN);
        register(context, registryEntryLookup, DALE, DaleFactionPool.DALE);
        register(context, registryEntryLookup, LONGBEARDS, LongbeardsFactionPool.LONGBEARDS);
        register(context, registryEntryLookup, LONGBEARDS_EREBOR, LongbeardsFactionPool.EREBOR);
        register(context, registryEntryLookup, LOTHLORIEN, LothlorienFactionPool.LOTHLORIEN);
        register(context, registryEntryLookup, WOODLAND_REALM, WoodlandRealmFactionPool.WOODLAND_REALM);
        register(context, registryEntryLookup, MORDOR, MordorFactionPool.MORDOR);
        register(context, registryEntryLookup, HOBGOBLIN_TRIBES, HobgoblinTribesFactionPool.HOBGOBLIN_TRIBES);
        register(context, registryEntryLookup, HOBGOBLIN_TRIBES_GUNDABAD, HobgoblinTribesFactionPool.GUNDABAD);
        register(context, registryEntryLookup, GOBLIN_TOWN, GoblinTownFactionPool.GOBLIN_TOWN);
        register(context, registryEntryLookup, MORIA, MoriaFactionPool.MORIA);
        register(context, registryEntryLookup, ISENGARD, IsengardFactionPool.ISENGARD);
        register(context, registryEntryLookup, SHIRE, ShireFactionPool.SHIRE);
        register(context, registryEntryLookup, BRIGAND, BrigandFactionPool.BRIGAND);
        register(context, registryEntryLookup, WILD_GOBLINS, WildGoblinsFactionPool.WILD_GOBLIN);
    }

    private static void register(Registerable<Faction> context, RegistryEntryLookup<Faction> registryEntryLookup, RegistryKey<Faction> registryKey, Faction element){
        DynamicRegistriesME.register(context, registryEntryLookup, registryKey, element);
        // [LANG datagen]
        TranslationEntries.factionEntries.add(registryKey.getValue().getPath());
        SpawnDataHandler spawnDataHandler = element.getSpawnData();
        if(spawnDataHandler != null)
            for(Identifier spawnId : spawnDataHandler.getAllSpawnIdentifiers())
                TranslationEntries.spawnEntries.add(spawnId.getPath());
    }
}
