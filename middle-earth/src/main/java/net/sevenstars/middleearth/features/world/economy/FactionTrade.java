package net.sevenstars.middleearth.features.world.economy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

import java.util.List;

/** One faction_trade data file: the goods a faction sells cheap and the goods it pays dear for, as item ids or #tags. */
public record FactionTrade(Identifier faction, List<String> cheap, List<String> dear) {
    public static final Codec<FactionTrade> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("faction").forGetter(FactionTrade::faction),
            Codec.STRING.listOf().optionalFieldOf("cheap", List.of()).forGetter(FactionTrade::cheap),
            Codec.STRING.listOf().optionalFieldOf("dear", List.of()).forGetter(FactionTrade::dear)
    ).apply(i, FactionTrade::new));
}
