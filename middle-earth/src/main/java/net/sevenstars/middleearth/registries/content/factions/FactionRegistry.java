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

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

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

    private static final List<RegistryKey<Faction>> GOOD = List.of(GONDOR, ROHAN, DALE, LONGBEARDS, LONGBEARDS_EREBOR, LOTHLORIEN, WOODLAND_REALM, SHIRE);
    private static final List<RegistryKey<Faction>> EVIL = List.of(MORDOR, HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD, GOBLIN_TOWN, MORIA, ISENGARD);
    private static final List<RegistryKey<Faction>> OUTLAWS = List.of(BRIGAND, WILD_GOBLINS);
    private static final List<Set<RegistryKey<Faction>>> ALLIES = List.of(Set.of(LONGBEARDS, LONGBEARDS_EREBOR), Set.of(HOBGOBLIN_TRIBES, HOBGOBLIN_TRIBES_GUNDABAD));

    // Good and evil each hold together, outlaws are everyone's enemy, each other's too
    public static List<InitialDiplomacy> diplomacyOf(RegistryKey<Faction> faction) {
        return Stream.of(GOOD, EVIL, OUTLAWS).flatMap(List::stream).filter(other -> !other.equals(faction))
                .map(other -> new InitialDiplomacy(other, affinity(faction, other))).toList();
    }

    private static AffinityLevel affinity(RegistryKey<Faction> faction, RegistryKey<Faction> other) {
        if(ALLIES.contains(Set.of(faction, other)))
            return AffinityLevel.ALLY;
        boolean sameSide = GOOD.contains(faction) && GOOD.contains(other) || EVIL.contains(faction) && EVIL.contains(other);
        return sameSide ? AffinityLevel.FRIENDLY : AffinityLevel.HOSTILE;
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
