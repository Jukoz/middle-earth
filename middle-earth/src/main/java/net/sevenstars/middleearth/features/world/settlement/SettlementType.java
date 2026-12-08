package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Which structures make a faction's settlements or outposts, with their stage names, steward title and names.
 * Hand-made names come first; once used up, names are joined from a start and an end in name_parts.
 */
public record SettlementType(Identifier faction, Kind kind, List<Identifier> structures, List<String> stages,
                             Optional<String> steward, List<String> names, NameParts nameParts, Map<String, Integer> defaultResidents) {
    public static final int STAGES = 5;

    public static final Codec<SettlementType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("faction").forGetter(SettlementType::faction),
            Kind.CODEC.optionalFieldOf("kind", Kind.SETTLEMENT).forGetter(SettlementType::kind),
            Identifier.CODEC.listOf().fieldOf("structures").forGetter(SettlementType::structures),
            Codec.STRING.listOf().optionalFieldOf("stages", List.of()).forGetter(SettlementType::stages),
            Codec.STRING.optionalFieldOf("steward").forGetter(SettlementType::steward),
            Codec.STRING.listOf().optionalFieldOf("names", List.of()).forGetter(SettlementType::names),
            NameParts.CODEC.optionalFieldOf("name_parts", NameParts.NONE).forGetter(SettlementType::nameParts),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("default_residents", Map.of()).forGetter(SettlementType::defaultResidents)
    ).apply(instance, SettlementType::new));

    public String stageName(int stage) {
        return stage >= 0 && stage < stages.size() ? stages.get(stage) : String.valueOf(stage + 1);
    }

    public record NameParts(List<String> starts, List<String> ends) {
        public static final NameParts NONE = new NameParts(List.of(), List.of());
        public static final Codec<NameParts> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.listOf().fieldOf("starts").forGetter(NameParts::starts),
                Codec.STRING.listOf().fieldOf("ends").forGetter(NameParts::ends)
        ).apply(instance, NameParts::new));
    }

    public enum Kind implements StringIdentifiable {
        SETTLEMENT, OUTPOST;

        public static final Codec<Kind> CODEC = StringIdentifiable.createCodec(Kind::values);

        @Override
        public String asString() {
            return name().toLowerCase();
        }
    }
}
