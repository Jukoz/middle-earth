package net.sevenstars.middleearth.features.npcs.classes;

import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.classes.pools.BrigandNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.DalishNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.EreborNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.GoblinTownNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.GondorianNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.GundabadNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.IsengardNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.LorienNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.MordorNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.MoriaNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.RohirricNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.ShireNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.WildGoblinNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.WoodlandRealmNpcClassPool;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;

import java.util.List;
import java.util.Map;

public class NpcRegistry {
    // Registration order, which translations follow
    private static final List<NpcClassPool> POOLS = List.of(
            BrigandNpcClassPool.POOL,
            WildGoblinNpcClassPool.POOL,
            DalishNpcClassPool.POOL,
            GondorianNpcClassPool.POOL,
            RohirricNpcClassPool.POOL,
            ShireNpcClassPool.POOL,
            EreborNpcClassPool.POOL,
            LorienNpcClassPool.POOL,
            WoodlandRealmNpcClassPool.POOL,
            MordorNpcClassPool.POOL,
            GoblinTownNpcClassPool.POOL,
            MoriaNpcClassPool.POOL,
            GundabadNpcClassPool.POOL,
            IsengardNpcClassPool.POOL
    );

    public static void bootstrap(Registerable<NpcClass> context) {
        POOLS.forEach(pool -> pool.classes().forEach(context::register));
    }

    // A datapack can replace classes, and a key that names nothing would throw at the first spawn; one that replaces the schedule can lack a track.
    // Dynamic registries are not read again by /reload, so once at start is enough
    public static void validate(DynamicRegistryManager registries) {
        Registry<NpcClass> classes = registries.getOrThrow(DynamicRegistriesME.NPC_CLASS);
        Registry<Race> races = registries.getOrThrow(DynamicRegistriesME.RACE);
        Registry<Faction> factions = registries.getOrThrow(DynamicRegistriesME.FACTION);
        Registry<TexturePresetDataPool> textures = registries.getOrThrow(DynamicRegistriesME.TEXTURE_PRESETS);
        for(Map.Entry<RegistryKey<NpcClass>, NpcClass> entry : classes.getEntrySet()) {
            RegistryKey<NpcClass> key = entry.getKey();
            NpcClass npcClass = entry.getValue();
            require(races, npcClass.race(), key, "race");
            // Throws for a race with no entity type
            npcClass.entityType();
            require(factions, npcClass.faction(), key, "faction");
            require(textures, npcClass.texture(), key, "texture");
            npcClass.mount().ifPresent(mount -> mount.passengers().forEach(passenger -> require(classes, passenger.npcClass(), key, "mount passenger")));
        }
        NpcSchedule.checkTimeline(registries.getOrThrow(RegistryKeys.TIMELINE));
    }

    private static <T> void require(Registry<T> registry, RegistryKey<T> wanted, RegistryKey<NpcClass> npcClass, String field) {
        if(!registry.contains(wanted))
            throw new IllegalStateException("NPC class " + npcClass.getValue() + " has a " + field + " that is not defined: " + wanted.getValue());
    }
}
