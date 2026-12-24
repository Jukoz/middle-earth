package net.sevenstars.of_beasts_and_wild_things.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.of_beasts_and_wild_things.OfBeastsAndWildThings;

public class EntityTypeTagsWT {
    // Wildlife runs from these as it does from players
    public static final TagKey<EntityType<?>> PREDATORS = TagKey.of(RegistryKeys.ENTITY_TYPE, OfBeastsAndWildThings.id("predators"));
}
