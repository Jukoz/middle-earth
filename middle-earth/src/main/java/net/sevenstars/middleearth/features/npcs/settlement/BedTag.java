package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Links are offsets from the bed head as if it pointed north
// No job means the class's own routine. A class replaces the nest's pool
// The watch is the shift it keeps, read only by a shift worker
// The route is what a guard walks between its posts, in order, its points offsets as the links are
public record BedTag(RegistryKey<Place> place, Nest nest, Optional<RegistryKey<NpcJob>> job, Optional<RegistryKey<NpcClass>> npcClass,
                     List<BlockPos> links, Optional<Watch> watch, List<BlockPos> route) {
    public static final Codec<BedTag> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(DynamicRegistriesME.PLACE).fieldOf("place").forGetter(BedTag::place),
            Nest.CODEC.fieldOf("nest").forGetter(BedTag::nest),
            RegistryKey.createCodec(DynamicRegistriesME.NPC_JOB).optionalFieldOf("job").forGetter(BedTag::job),
            RegistryKey.createCodec(DynamicRegistriesME.NPC_CLASS).optionalFieldOf("class").forGetter(BedTag::npcClass),
            BlockPos.CODEC.listOf().optionalFieldOf("links", List.of()).forGetter(BedTag::links),
            Watch.CODEC.optionalFieldOf("watch").forGetter(BedTag::watch),
            BlockPos.CODEC.listOf().optionalFieldOf("route", List.of()).forGetter(BedTag::route)
    ).apply(instance, BedTag::new));

    // The links where they are, for a bed head at this position pointing this way
    public List<BlockPos> links(BlockPos bed, Direction facing) {
        return links.stream().map(offset -> resolve(bed, facing, offset)).toList();
    }

    public List<BlockPos> route(BlockPos bed, Direction facing) {
        return route.stream().map(offset -> resolve(bed, facing, offset)).toList();
    }

    // Where a link offset lands for a bed whose head points this way
    public static BlockPos resolve(BlockPos bed, Direction facing, BlockPos offset) {
        return bed.add(offset.rotate(turn(facing)));
    }

    // From a head pointing north to this way
    private static BlockRotation turn(Direction facing) {
        return switch(facing) {
            case EAST -> BlockRotation.CLOCKWISE_90;
            case SOUTH -> BlockRotation.CLOCKWISE_180;
            case WEST -> BlockRotation.COUNTERCLOCKWISE_90;
            default -> BlockRotation.NONE;
        };
    }

    public enum Watch implements StringIdentifiable {
        FIRST,
        SECOND;

        public static final Codec<Watch> CODEC = StringIdentifiable.<Watch>createCodec(Watch::values);

        @Override
        public String asString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
