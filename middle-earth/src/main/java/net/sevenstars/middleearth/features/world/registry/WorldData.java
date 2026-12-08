package net.sevenstars.middleearth.features.world.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.world.event.WorldEventType;

import java.util.List;
import java.util.Optional;

/** Minimal data formats, holding only what the checker cross-references; later stages add their fields. */
public final class WorldData {
    private WorldData() {}

    public record SettlementType(Identifier faction) {
        public static final Codec<SettlementType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("faction").forGetter(SettlementType::faction)
        ).apply(instance, SettlementType::new));
    }

    public record Deed(WorldEventType event) {
        public static final Codec<Deed> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                WorldEventType.CODEC.fieldOf("event").forGetter(Deed::event)
        ).apply(instance, Deed::new));
    }

    public record QuestStep(WorldEventType event, Optional<Identifier> npcType) {
        public static final Codec<QuestStep> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                WorldEventType.CODEC.fieldOf("event").forGetter(QuestStep::event),
                Identifier.CODEC.optionalFieldOf("npc_type").forGetter(QuestStep::npcType)
        ).apply(instance, QuestStep::new));
    }

    public record Quest(Optional<Identifier> giver, List<QuestStep> steps) {
        public static final Codec<Quest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.optionalFieldOf("giver").forGetter(Quest::giver),
                QuestStep.CODEC.listOf().fieldOf("steps").forGetter(Quest::steps)
        ).apply(instance, Quest::new));
    }

    public record Dialogue(List<Identifier> npcTypes) {
        public static final Codec<Dialogue> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.listOf().fieldOf("npc_types").forGetter(Dialogue::npcTypes)
        ).apply(instance, Dialogue::new));
    }

    public record EncounterGroup(Identifier npcType, int count) {
        public static final Codec<EncounterGroup> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("npc_type").forGetter(EncounterGroup::npcType),
                Codec.INT.fieldOf("count").forGetter(EncounterGroup::count)
        ).apply(instance, EncounterGroup::new));
    }

    public record Encounter(Identifier faction, List<List<EncounterGroup>> waves) {
        public static final Codec<Encounter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("faction").forGetter(Encounter::faction),
                EncounterGroup.CODEC.listOf().listOf().fieldOf("waves").forGetter(Encounter::waves)
        ).apply(instance, Encounter::new));
    }
}
