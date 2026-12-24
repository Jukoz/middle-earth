package net.sevenstars.middleearth.client.lod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The colour a falling leaf takes when its block has no tint of its own: the average of the leaf texture, the same
 * colour the far view gives the crown. Worked out once per block and again after a resource reload.
 */
@Environment(EnvType.CLIENT)
public final class LeafParticleColours {
    private static final Map<Integer, Integer> COLOURS = new ConcurrentHashMap<>();

    private LeafParticleColours() {
    }

    public static void register() {
        ResourceLoader.get(ResourceType.CLIENT_RESOURCES).registerReloader(MiddleEarth.id("leaf_particle_colours"),
                (SynchronousResourceReloader) manager -> {
                    COLOURS.clear();
                    LodColours.clear();
                });
    }

    /** rgb of the block's own leaf texture, 0 when it couldn't be read */
    public static int of(Block block) {
        return COLOURS.computeIfAbsent(Registries.BLOCK.getRawId(block), k -> LodColours.face(block, Direction.UP) & 0xFFFFFF);
    }
}
