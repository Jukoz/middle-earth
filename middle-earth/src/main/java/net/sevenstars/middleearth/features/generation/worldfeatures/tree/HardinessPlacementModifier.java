package net.sevenstars.middleearth.features.generation.worldfeatures.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.feature.FeaturePlacementContext;
import net.minecraft.world.gen.placementmodifier.AbstractConditionalPlacementModifier;
import net.minecraft.world.gen.placementmodifier.PlacementModifierType;
import net.sevenstars.middleearth.common.weather.Climate;

// a tree only grows where the climate's mean temperature at that spot and height is at least its hardiness, so
// tender trees stay in the warm lowlands and thin out up the slopes the way the snow line comes down
public final class HardinessPlacementModifier extends AbstractConditionalPlacementModifier {
    public static final MapCodec<HardinessPlacementModifier> CODEC =
        Codec.FLOAT.fieldOf("min_mean_c").xmap(HardinessPlacementModifier::new, m -> m.minMean);
    public static final PlacementModifierType<HardinessPlacementModifier> TYPE = () -> CODEC;

    private final float minMean;

    public HardinessPlacementModifier(float minMean) {
        this.minMean = minMean;
    }

    @Override
    protected boolean shouldPlace(FeaturePlacementContext context, Random random, BlockPos pos) {
        return Climate.mean(pos.getX(), pos.getY(), pos.getZ()) >= minMean;
    }

    @Override
    public PlacementModifierType<?> getType() {
        return TYPE;
    }
}
