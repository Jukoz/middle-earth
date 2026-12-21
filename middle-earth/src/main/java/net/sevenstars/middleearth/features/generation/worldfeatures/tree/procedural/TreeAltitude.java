package net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

/**
 * Trees grow shorter up high: full height up to "from", then shrinking evenly to "min" of it by "to" and staying
 * there above. Every procedural tree uses DEFAULT unless its growth settings carry their own curve; a biome tagged
 * middle-earth:tree_altitude/highland (mountain valleys that should still have decent trees) uses HIGHLAND,
 * whatever the species says.
 */
public record TreeAltitude(int from, int to, float min) {
    public static final Codec<TreeAltitude> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(-64, 320).fieldOf("from").forGetter(TreeAltitude::from),
            Codec.intRange(-64, 320).fieldOf("to").forGetter(TreeAltitude::to),
            Codec.floatRange(0.1f, 1f).fieldOf("min").forGetter(TreeAltitude::min)
    ).apply(instance, TreeAltitude::new));

    public static final TreeAltitude DEFAULT = new TreeAltitude(95, 180, 0.25f);
    public static final TreeAltitude HIGHLAND = new TreeAltitude(120, 210, 0.35f);
    public static final TagKey<Biome> HIGHLAND_BIOMES = TagKey.of(RegistryKeys.BIOME, Identifier.of(MiddleEarth.MOD_ID, "tree_altitude/highland"));
    // the eldest forests (Fangorn): every tree is full-grown (ForestAge), this much taller and this much thicker than
    // elsewhere, and keeps its full size higher up
    public static final TagKey<Biome> ELDER_FORESTS = TagKey.of(RegistryKeys.BIOME, Identifier.of(MiddleEarth.MOD_ID, "tree_size/elder"));
    public static final float ELDER_STATURE = 1.8f;
    public static final float ELDER_GIRTH = 1.7f;
    public static final TreeAltitude ELDER = new TreeAltitude(150, 230, 0.5f);

    public float factor(int y) {
        float t = MathHelper.clamp((y - from) / (float) Math.max(1, to - from), 0f, 1f);
        return MathHelper.lerp(t, 1f, min);
    }

    // How much of its full height a tree at this spot may reach (above 1 in an elder forest)
    public static float factor(TestableWorld world, BlockPos pos, @Nullable TreeAltitude species) {
        TreeAltitude curve = species != null ? species : DEFAULT;
        float stature = 1f;
        if (world instanceof WorldView view) {
            RegistryEntry<Biome> biome = view.getBiome(pos);
            if (biome.isIn(HIGHLAND_BIOMES)) curve = HIGHLAND;
            if (biome.isIn(ELDER_FORESTS)) {
                curve = ELDER;
                stature = ELDER_STATURE;
            }
        }
        return curve.factor(pos.getY()) * stature;
    }

    // How much thicker than usual a tree at this spot grows
    public static float girth(TestableWorld world, BlockPos pos) {
        return world instanceof WorldView view && view.getBiome(pos).isIn(ELDER_FORESTS) ? ELDER_GIRTH : 1f;
    }
}
