package net.sevenstars.middleearth.features.npcs.classes;

import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.factions.Faction;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// Must not touch NpcRegistry: NpcRegistry reads every pool while it initialises
public class NpcClassPool {
    private final RegistryKey<Faction> faction;
    private final Map<RegistryKey<NpcClass>, NpcClass> classes = new LinkedHashMap<>();

    public NpcClassPool(RegistryKey<Faction> faction) {
        this.faction = faction;
    }

    // Id is "<faction>.<name>"
    public RegistryKey<NpcClass> define(String name, NpcClass.Builder builder) {
        RegistryKey<NpcClass> key = RegistryKey.of(DynamicRegistriesME.NPC_CLASS, MiddleEarth.idAggregate(faction.getValue().getPath(), name));
        if(classes.containsKey(key))
            throw new IllegalStateException("NPC class " + key.getValue() + " is defined twice");
        classes.put(key, builder.build(key, faction));
        return key;
    }

    public Map<RegistryKey<NpcClass>, NpcClass> classes() {
        return Collections.unmodifiableMap(classes);
    }
}
