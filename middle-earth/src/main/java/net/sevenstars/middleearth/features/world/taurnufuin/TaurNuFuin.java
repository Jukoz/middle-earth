package net.sevenstars.middleearth.features.world.taurnufuin;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;

// Taur-nu-Fuin bewilders travellers: compasses spin, Minecraft maps stop drawing, and the Middle-earth map hides
// where you and your fellowship are while you're inside
public final class TaurNuFuin {
    private TaurNuFuin() {
    }

    public static boolean bewilders(World world, BlockPos pos) {
        return world != null && world.getBiome(pos).matchesKey(BiomeKeyRegistryME.TAUR_NU_FUIN);
    }
}
