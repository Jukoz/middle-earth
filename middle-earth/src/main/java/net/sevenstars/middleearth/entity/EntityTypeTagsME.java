package net.sevenstars.middleearth.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

public class EntityTypeTagsME {
    public static TagKey<EntityType<?>> UNGOLIENI = of("ungolieni");
    public static TagKey<EntityType<?>> GAME = of("game");
    // Npcs hunt these as game where nobody keeps them
    public static TagKey<EntityType<?>> WILD_LIVESTOCK = of("wild_livestock");
    // Attacked on sight unless the faction says otherwise. Vanilla monsters are in code
    public static TagKey<EntityType<?>> NPC_ENEMIES = of("npc_enemies");
    // Wargs and gaurhoth hunt these, though not tamed or ridden ones unless also in warg_prey_when_tamed
    public static TagKey<EntityType<?>> WARG_PREY = of("warg_prey");
    public static TagKey<EntityType<?>> WARG_PREY_WHEN_TAMED = of("warg_prey_when_tamed");
    // Wildlife runs from these as it does from players
    public static TagKey<EntityType<?>> WILD_PREDATORS = TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of("wild-things", "predators"));

    private static TagKey<EntityType<?>> of(String id) {
        return TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(MiddleEarth.MOD_ID, id));
    }
}
