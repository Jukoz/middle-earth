package net.sevenstars.middleearth.registries.content.races;

import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntityAttributesME;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.List;
import java.util.Map;

public class RacePools {
    public static class RaceAttributes {
        public static final Identifier TOTAL_DAMAGE_MODIFIER = MiddleEarth.id("total_damage");
    }

    public final static Race DWARF;
    public final static Race ELF;
    public final static Race HOBBIT;
    public final static Race HUMAN;
    public final static Race ORC;
    public final static Race URUK;
    public final static Race GOBLIN;
    public final static Race SNAGA;

    static {
        DWARF = new Race(MiddleEarth.id("dwarf"), RaceType.DWARF,
            List.of(
                AttributeRoll.of(EntityAttributes.SCALE, 0.81),
                AttributeRoll.of(EntityAttributes.MAX_HEALTH, 22.0),
                AttributeRoll.of(EntityAttributes.ENTITY_INTERACTION_RANGE, 2.75),
                AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.09),
                AttributeRoll.of(EntityAttributes.MINING_EFFICIENCY, 0.2)),
            Map.of(
                EntityCategories.SHARED, List.of(
                    AttributeRoll.of(EntityAttributes.SCALE, 0.81),
                    AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.27)),
                EntityCategories.MALE, List.of(
                    AttributeRoll.between(EntityAttributes.SCALE, 0.75, 0.81)),
                EntityCategories.FEMALE, List.of(
                    AttributeRoll.between(EntityAttributes.SCALE, 0.73, 0.79))
            ),
            List.of(), List.of(), Race.Intelligence.CAREFUL);

        ELF = new Race(MiddleEarth.id("elf"), RaceType.ELF,
            List.of(
                AttributeRoll.of(EntityAttributes.SCALE, 1.06),
                AttributeRoll.of(EntityAttributes.MAX_HEALTH, 20.0),
                AttributeRoll.of(EntityAttributes.ENTITY_INTERACTION_RANGE, 3.25),
                AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.1),
                AttributeRoll.of(EntityAttributesME.POWDERED_SNOW_IMMUNITY, 1.0f),
                AttributeRoll.of(EntityAttributes.FALL_DAMAGE_MULTIPLIER, 0.75),
                AttributeRoll.of(EntityAttributes.MOVEMENT_EFFICIENCY, 0.3)),
            Map.of(
                EntityCategories.SHARED, List.of(
                    AttributeRoll.of(EntityAttributes.MAX_HEALTH, 14.0),
                    AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.3)),
                EntityCategories.MALE, List.of(
                    AttributeRoll.between(EntityAttributes.SCALE, 1.02, 1.06)),
                EntityCategories.FEMALE, List.of(
                    AttributeRoll.between(EntityAttributes.SCALE, 1.00, 1.03))
            ),
            List.of(), List.of(), Race.Intelligence.CAREFUL);

        HOBBIT = new Race(MiddleEarth.id("hobbit"), RaceType.HOBBIT,
            List.of(
                AttributeRoll.of(EntityAttributes.MAX_HEALTH, 14.0),
                AttributeRoll.of(EntityAttributes.ATTACK_DAMAGE, 1.0).modifier(RaceAttributes.TOTAL_DAMAGE_MODIFIER, -0.2, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                AttributeRoll.of(EntityAttributes.ENTITY_INTERACTION_RANGE, 2.5),
                AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.1),
                AttributeRoll.of(EntityAttributes.SNEAKING_SPEED, 0.435),
                AttributeRoll.of(EntityAttributes.FALL_DAMAGE_MULTIPLIER, 0.90),
                AttributeRoll.of(EntityAttributesME.DETECTION_RANGE, 0.8),
                AttributeRoll.of(EntityAttributes.SCALE, 0.66)),
            Map.of(
                EntityCategories.SHARED, List.of(
                    AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.3)),
                EntityCategories.MALE, List.of(
                    AttributeRoll.between(EntityAttributes.SCALE, 0.63, 0.68)),
                EntityCategories.FEMALE, List.of(
                    AttributeRoll.between(EntityAttributes.SCALE, 0.62, 0.66))
            ),
            List.of(), List.of(), Race.Intelligence.CAREFUL);

        HUMAN = new Race(MiddleEarth.id("human"), RaceType.HUMAN,
            List.of(),
            Map.of(
                EntityCategories.SHARED, List.of(
                    AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.3)),
                EntityCategories.FEMALE, List.of(
                    AttributeRoll.between(EntityAttributes.SCALE, 0.95, 1.0)),
                EntityCategories.MALE, List.of(
                    AttributeRoll.between(EntityAttributes.SCALE, 0.97, 1.01))
            ),
            List.of(), List.of(), Race.Intelligence.CAREFUL);

        ORC = new Race(MiddleEarth.id("orc"), RaceType.ORC,
            List.of(
                AttributeRoll.of(EntityAttributes.SCALE, 0.79),
                AttributeRoll.of(EntityAttributes.MAX_HEALTH, 16.0),
                AttributeRoll.of(EntityAttributes.ENTITY_INTERACTION_RANGE, 2.75),
                AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.1),
                AttributeRoll.of(EntityAttributes.SNEAKING_SPEED, 0.435)),
            Map.of(
                EntityCategories.SHARED, List.of(
                    AttributeRoll.of(EntityAttributes.ATTACK_DAMAGE, 1.0),
                    AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.3)),
                EntityCategories.MALE, List.of(
                        AttributeRoll.between(EntityAttributes.SCALE, 0.75, 0.8))
            ),
            List.of(), List.of(), Race.Intelligence.RASH);

        URUK = new Race(MiddleEarth.id("uruk"), RaceType.URUK,
            List.of(
                AttributeRoll.of(EntityAttributes.SCALE, 1.0),
                AttributeRoll.of(EntityAttributes.MAX_HEALTH, 18.0),
                AttributeRoll.of(EntityAttributes.ENTITY_INTERACTION_RANGE, 3.0),
                AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.105),
                AttributeRoll.of(EntityAttributes.BURNING_TIME, 0.70)),
            Map.of(
                EntityCategories.SHARED, List.of(
                    AttributeRoll.of(EntityAttributes.SCALE, 1.0),
                    AttributeRoll.of(EntityAttributes.MAX_HEALTH, 22.0),
                    AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.27),
                    AttributeRoll.of(EntityAttributes.STEP_HEIGHT, 0.70))
            ),
            List.of(), List.of(), Race.Intelligence.RASH);


        GOBLIN = new Race(MiddleEarth.id("goblin"), RaceType.GOBLIN,
                List.of(
                        AttributeRoll.of(EntityAttributes.SCALE, 0.75),
                        AttributeRoll.of(EntityAttributes.MAX_HEALTH, 14.0),
                        AttributeRoll.of(EntityAttributes.ATTACK_DAMAGE, 1.0).modifier(RaceAttributes.TOTAL_DAMAGE_MODIFIER, -0.1, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        AttributeRoll.of(EntityAttributes.ENTITY_INTERACTION_RANGE, 2.5),
                        AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.105),
                        AttributeRoll.of(EntityAttributes.MINING_EFFICIENCY, 0.2),
                        AttributeRoll.of(EntityAttributesME.CLIMBING_STRENGTH, 100)),
                Map.of(
                    EntityCategories.SHARED, List.of(
                            AttributeRoll.of(EntityAttributes.ATTACK_DAMAGE, 0.9),
                            AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.315),
                            AttributeRoll.of(EntityAttributesME.CLIMBING_STRENGTH, 80)),
                    EntityCategories.MALE, List.of(
                            AttributeRoll.between(EntityAttributes.SCALE, 0.72, 0.76))
                ),
                List.of(), List.of(), Race.Intelligence.RECKLESS);

        SNAGA = new Race(MiddleEarth.id("snaga"), RaceType.SNAGA,
                List.of(
                        AttributeRoll.of(EntityAttributes.SCALE, 0.71),
                        AttributeRoll.of(EntityAttributes.MAX_HEALTH, 12.0),
                        AttributeRoll.of(EntityAttributes.ATTACK_DAMAGE, 1.0).modifier(RaceAttributes.TOTAL_DAMAGE_MODIFIER, -0.2, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        AttributeRoll.of(EntityAttributes.ENTITY_INTERACTION_RANGE, 2.5),
                        AttributeRoll.of(EntityAttributes.BLOCK_INTERACTION_RANGE, 5.5),
                        AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.105)),
                Map.of(
                    EntityCategories.SHARED, List.of(
                            AttributeRoll.of(EntityAttributes.MOVEMENT_SPEED, 0.315)),
                    EntityCategories.MALE, List.of(
                            AttributeRoll.between(EntityAttributes.SCALE, 0.68, 0.72))
                ),
                List.of(), List.of(), Race.Intelligence.RECKLESS);
    }
}
