package net.sevenstars.middleearth.features.cooking.brew;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;

import java.util.Optional;

/**
 * A keg's brew, carried on the keg item when it is picked up so nothing is lost. Aging is kept as the game time it
 * started, so a keg sitting in a chest keeps getting older. {@code grapes} is the region a regional wine's grapes share.
 */
public record KegContents(Identifier brew, int servings, int fermented, long agingSince, Optional<String> name, Optional<String> artisan,
                          Optional<String> origin, Optional<String> grapes) {
    public static final Codec<KegContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Identifier.CODEC.fieldOf("brew").forGetter(KegContents::brew),
        Codec.INT.fieldOf("servings").forGetter(KegContents::servings),
        Codec.INT.optionalFieldOf("fermented", 0).forGetter(KegContents::fermented),
        Codec.LONG.optionalFieldOf("aging_since", -1L).forGetter(KegContents::agingSince),
        Codec.STRING.optionalFieldOf("name").forGetter(KegContents::name),
        Codec.STRING.optionalFieldOf("artisan").forGetter(KegContents::artisan),
        Codec.STRING.optionalFieldOf("origin").forGetter(KegContents::origin),
        Codec.STRING.optionalFieldOf("grapes").forGetter(KegContents::grapes)
    ).apply(instance, KegContents::new));
    public static final PacketCodec<RegistryByteBuf, KegContents> PACKET_CODEC = PacketCodecs.registryCodec(CODEC);

    public static final int DAY = 24000;

    public boolean aging() {
        return agingSince >= 0;
    }

    public int ageDays(long now) {
        return aging() ? (int) Math.max(0, (now - agingSince) / DAY) : 0;
    }

    public BrewContents drink(long now) {
        return new BrewContents(brew, ageDays(now), name, artisan, origin, Optional.empty(), grapes);
    }
}
