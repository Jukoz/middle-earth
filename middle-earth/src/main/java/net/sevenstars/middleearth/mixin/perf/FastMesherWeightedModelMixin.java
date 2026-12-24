package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.client.render.model.WeightedBlockStateModel;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.client.render.FastMesher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

// whether every variant of a random-variant model can take the fast mesher
@Mixin(WeightedBlockStateModel.class)
public abstract class FastMesherWeightedModelMixin implements FastMesher.WeightedModel {
    @Shadow @Final private WeightedPool<BlockStateModel> models;
    @Unique private volatile Object middleearth$fastMesh;

    @Override
    public Object middleearth$fastMesh() {
        return middleearth$fastMesh;
    }

    @Override
    public void middleearth$setFastMesh(Object value) {
        middleearth$fastMesh = value;
    }

    @Override
    public WeightedPool<BlockStateModel> middleearth$models() {
        return models;
    }
}
