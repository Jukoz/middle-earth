package net.sevenstars.middleearth.features.npcs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;

// A ring round the site, or anywhere under cover at an underground one
public record Refuge(Vec3d centre, double radius, boolean underground) {
    private static final TagKey<Structure> UNDERGROUND = TagKey.of(RegistryKeys.STRUCTURE, MiddleEarth.id("underground"));
    // In blocks, past the structure's box
    private static final int PADDING = 6;
    private static final int MINIMUM_RADIUS = 10;
    private static final int MAXIMUM_RADIUS = 40;

    public static final Codec<Refuge> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Vec3d.CODEC.fieldOf("centre").forGetter(Refuge::centre),
            Codec.DOUBLE.fieldOf("radius").forGetter(Refuge::radius),
            Codec.BOOL.fieldOf("underground").forGetter(Refuge::underground)
    ).apply(instance, Refuge::new));

    public static Refuge of(StructureStart start, Registry<Structure> structures) {
        BlockBox box = start.getBoundingBox();
        int radius = MathHelper.clamp(Math.max(box.getBlockCountX(), box.getBlockCountZ()) / 2 + PADDING, MINIMUM_RADIUS, MAXIMUM_RADIUS);
        return new Refuge(Vec3d.ofBottomCenter(box.getCenter()), radius, structures.getEntry(start.getStructure()).isIn(UNDERGROUND));
    }

    public boolean holds(NpcEntity npc) {
        return underground ? covered(npc.getEntityWorld(), npc.getBlockPos()) : within(npc);
    }

    // Inside the ring, whether or not it is underground
    public boolean within(NpcEntity npc) {
        return within(npc.getEntityPos());
    }

    public boolean within(Vec3d pos) {
        double x = pos.x - centre.x, z = pos.z - centre.z;
        return x * x + z * z <= radius * radius;
    }

    // Underground a hop may not leave cover; a ring may be left, and come back to
    public boolean keeps(NpcEntity npc, BlockPos spot) {
        return !underground || !holds(npc) || covered(npc.getEntityWorld(), spot);
    }

    private static boolean covered(World world, BlockPos pos) {
        return !world.isSkyVisible(pos);
    }
}
