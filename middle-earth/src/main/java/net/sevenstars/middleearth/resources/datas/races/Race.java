package net.sevenstars.middleearth.resources.datas.races;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;

import java.util.*;

public class Race {
    private static final String ID_FIELD = "id";
    private static final String TYPE_FIELD = "type";
    private static final String BASE_ATTRIBUTE_FIELD = "base_attributes";
    private static final String CATEGORY_BASED_ATTRIBUTE_FIELD = "category_based_attributes";
    private static final String COMMAND_JOIN_FIELD = "command_join";
    private static final String COMMAND_LEAVE_FIELD = "command_leave";
    private static final String INTELLIGENCE_FIELD = "intelligence";

    // The drop an npc of the race takes to reach its target: any, one its health can bear, or none that hurts
    public enum Intelligence implements StringIdentifiable {
        RECKLESS, RASH, CAREFUL;

        public static final Codec<Intelligence> CODEC = StringIdentifiable.createCodec(Intelligence::values);

        @Override
        public String asString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<Race> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf(ID_FIELD).forGetter(Race::getId),
            Codec.STRING.xmap(name -> RaceType.valueOf(name.toUpperCase(Locale.ROOT)), raceType -> raceType.name()).fieldOf(TYPE_FIELD).forGetter(Race::getRaceType),
            AttributeRoll.CODEC.listOf().fieldOf(BASE_ATTRIBUTE_FIELD).forGetter(Race::getBaseAttributes),
            Codec.unboundedMap(EntityCategories.CODEC, AttributeRoll.CODEC.listOf()).fieldOf(CATEGORY_BASED_ATTRIBUTE_FIELD).forGetter(Race::getCategoryAttributes),
            Codec.list(Codec.STRING, 0, 5).optionalFieldOf(COMMAND_JOIN_FIELD, List.of()).forGetter(Race::getJoinCommands),
            Codec.list(Codec.STRING, 0, 5).optionalFieldOf(COMMAND_LEAVE_FIELD, List.of()).forGetter(Race::getLeaveCommands),
            Intelligence.CODEC.fieldOf(INTELLIGENCE_FIELD).forGetter(Race::getIntelligence)
    ).apply(instance, Race::new));

    private final Identifier id;
    private final RaceType raceType;
    private final String translatableKey;
    private final List<AttributeRoll> baseAttributes;
    private final Map<EntityCategories, List<AttributeRoll>> categoryAttributes;
    private final List<String> joinCommands;
    private final List<String> leaveCommands;
    private final Intelligence intelligence;

    public Race(Identifier id, RaceType raceType, List<AttributeRoll> baseAttributes, Map<EntityCategories, List<AttributeRoll>> categoryAttributes, List<String> joinCommands, List<String> leaveCommands, Intelligence intelligence) {
        this.id = id;
        this.raceType = raceType;
        this.translatableKey = "race.".concat(this.id.toTranslationKey());
        this.baseAttributes = List.copyOf(baseAttributes);
        // Keeps the categories in a fixed order for datagen
        this.categoryAttributes = new EnumMap<>(EntityCategories.class);
        this.categoryAttributes.putAll(categoryAttributes);
        this.joinCommands = List.copyOf(joinCommands);
        this.leaveCommands = List.copyOf(leaveCommands);
        this.intelligence = intelligence;
    }

    public Identifier getId() {
        return id;
    }

    public List<AttributeRoll> getBaseAttributes() {
        return baseAttributes;
    }

    public Map<EntityCategories, List<AttributeRoll>> getCategoryAttributes() {
        return categoryAttributes;
    }

    public List<String> getJoinCommands() {
        return joinCommands;
    }

    public List<String> getLeaveCommands() {
        return leaveCommands;
    }

    public Intelligence getIntelligence() {
        return intelligence;
    }

    public MutableText getFullName() {
        return Text.translatable(translatableKey);
    }

    public void applyPlayerAttributes(PlayerEntity playerEntity){
        AttributeRoll.apply(baseAttributes, playerEntity);
    }

    public void removePlayerModifiers(PlayerEntity playerEntity){
        AttributeRoll.removeModifiers(baseAttributes, playerEntity);
    }

    public String getTranslatableKey() {
        return translatableKey;
    }

    public RaceType getRaceType() {
        return raceType;
    }

    // Base, then the shared pool, then the npc's own category
    public List<AttributeRoll> npcAttributes(EntityCategories category) {
        List<AttributeRoll> all = new ArrayList<>(baseAttributes);
        all.addAll(categoryAttributes.getOrDefault(EntityCategories.SHARED, List.of()));
        all.addAll(categoryAttributes.getOrDefault(category, List.of()));
        return all;
    }
}
