package net.sevenstars.middleearth.features.world.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

import java.util.List;
import java.util.Optional;

/** A war-map region: Heartland never flips, Frontier can, Wild belongs to nobody. Areas are block boxes. */
public record Region(Optional<Identifier> faction, Kind kind, List<Area> areas) {
    public static final Codec<Region> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf("faction").forGetter(Region::faction),
            Kind.CODEC.fieldOf("kind").forGetter(Region::kind),
            Area.CODEC.listOf().fieldOf("areas").forGetter(Region::areas)
    ).apply(instance, Region::new));

    public boolean contains(int x, int z) {
        for (Area area : areas)
            if (area.contains(x, z))
                return true;
        return false;
    }

    public enum Kind implements StringIdentifiable {
        HEARTLAND, FRONTIER, WILD;

        public static final Codec<Kind> CODEC = StringIdentifiable.createCodec(Kind::values);

        @Override
        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Area(int minX, int minZ, int maxX, int maxZ) {
        public static final Codec<Area> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("min_x").forGetter(Area::minX),
                Codec.INT.fieldOf("min_z").forGetter(Area::minZ),
                Codec.INT.fieldOf("max_x").forGetter(Area::maxX),
                Codec.INT.fieldOf("max_z").forGetter(Area::maxZ)
        ).apply(instance, Area::new));

        public boolean contains(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }

        public boolean overlaps(Area other) {
            return minX <= other.maxX && maxX >= other.minX && minZ <= other.maxZ && maxZ >= other.minZ;
        }
    }
}
