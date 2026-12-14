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
import java.util.Optional;

// Links are offsets from the bed head as if it pointed north.
// No job means the class's own routine. A class replaces the nest's pool.
// The watch says which of the two shifts it keeps, for a host that can roll a shift worker that reads it
public record BedTag(RegistryKey<Place> place, String word, Optional<RegistryKey<NpcJob>> job, Optional<RegistryKey<NpcClass>> npcClass,
                     List<BlockPos> links, Optional<Watch> watch) {
    public static final Codec<BedTag> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(DynamicRegistriesME.PLACE).fieldOf("place").forGetter(BedTag::place),
            Codec.STRING.fieldOf("nest").forGetter(BedTag::word),
            RegistryKey.createCodec(DynamicRegistriesME.NPC_JOB).optionalFieldOf("job").forGetter(BedTag::job),
            RegistryKey.createCodec(DynamicRegistriesME.NPC_CLASS).optionalFieldOf("class").forGetter(BedTag::npcClass),
            BlockPos.CODEC.listOf().optionalFieldOf("links", List.of()).forGetter(BedTag::links),
            Watch.CODEC.optionalFieldOf("watch").forGetter(BedTag::watch)
    ).apply(instance, BedTag::new));

    public BedTag withPlace(RegistryKey<Place> place, String word) {
        return new BedTag(place, word, job, npcClass, links, watch);
    }

    public BedTag withJob(Optional<RegistryKey<NpcJob>> job) {
        return new BedTag(place, word, job, npcClass, links, watch);
    }

    public BedTag withClass(Optional<RegistryKey<NpcClass>> npcClass) {
        return new BedTag(place, word, job, npcClass, links, watch);
    }

    public BedTag withWatch(Optional<Watch> watch) {
        return new BedTag(place, word, job, npcClass, links, watch);
    }

    public BedTag withLinks(List<BlockPos> links) {
        return new BedTag(place, word, job, npcClass, List.copyOf(links), watch);
    }

    // The links where they are, for a bed head at this position pointing this way
    public List<BlockPos> links(BlockPos bed, Direction facing) {
        return links.stream().map(offset -> resolve(bed, facing, offset)).toList();
    }

    // Where a link offset lands for a bed whose head points this way
    public static BlockPos resolve(BlockPos bed, Direction facing, BlockPos offset) {
        return bed.add(offset.rotate(switch(facing) {
            case EAST -> BlockRotation.CLOCKWISE_90;
            case SOUTH -> BlockRotation.CLOCKWISE_180;
            case WEST -> BlockRotation.COUNTERCLOCKWISE_90;
            default -> BlockRotation.NONE;
        }));
    }

    // The link offset that resolves back to this position
    public static BlockPos offset(BlockPos bed, Direction facing, BlockPos target) {
        return target.subtract(bed).rotate(switch(facing) {
            case EAST -> BlockRotation.COUNTERCLOCKWISE_90;
            case SOUTH -> BlockRotation.CLOCKWISE_180;
            case WEST -> BlockRotation.CLOCKWISE_90;
            default -> BlockRotation.NONE;
        });
    }

    public enum Watch implements StringIdentifiable {
        FIRST("first"),
        SECOND("second");

        public static final Codec<Watch> CODEC = StringIdentifiable.<Watch>createCodec(Watch::values);
        private final String name;

        Watch(String name) {
            this.name = name;
        }

        @Override
        public String asString() {
            return name;
        }
    }
}
