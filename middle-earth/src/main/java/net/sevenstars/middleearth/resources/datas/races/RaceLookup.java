package net.sevenstars.middleearth.resources.datas.races;

import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.List;
import java.util.Optional;

public class RaceLookup {
    public static List<Race> getAllRaces(World world) {
        return world.getRegistryManager().getOrThrow(DynamicRegistriesME.RACE).stream().toList();
    }

    public static Race getRace(World world, Identifier identifier) {
        Optional<Race> race = world.getRegistryManager().getOrThrow(DynamicRegistriesME.RACE).getOptionalValue(identifier);
        return race.orElse(null);
    }
}
