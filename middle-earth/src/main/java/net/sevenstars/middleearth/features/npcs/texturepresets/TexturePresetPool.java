package net.sevenstars.middleearth.features.npcs.texturepresets;

import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.factions.Faction;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// Must not touch TexturePresetsRegistry: it reads every pool while it initialises
public class TexturePresetPool {
    private final RegistryKey<Faction> faction;
    private final Map<RegistryKey<TexturePresetDataPool>, TexturePresetDataPool> presets = new LinkedHashMap<>();

    public TexturePresetPool(RegistryKey<Faction> faction) {
        this.faction = faction;
    }

    // Id is "<faction>.<name>"
    public RegistryKey<TexturePresetDataPool> define(String name, TexturePresetDataPool data) {
        RegistryKey<TexturePresetDataPool> key = RegistryKey.of(DynamicRegistriesME.TEXTURE_PRESETS, MiddleEarth.idAggregate(faction.getValue().getPath(), name));
        if(presets.containsKey(key))
            throw new IllegalStateException("Texture preset " + key.getValue() + " is defined twice");
        presets.put(key, data);
        return key;
    }

    public Map<RegistryKey<TexturePresetDataPool>, TexturePresetDataPool> presets() {
        return Collections.unmodifiableMap(presets);
    }
}
