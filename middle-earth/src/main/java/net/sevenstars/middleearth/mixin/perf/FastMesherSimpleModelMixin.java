package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.model.BlockModelPart;
import net.minecraft.client.render.model.SimpleBlockStateModel;
import net.sevenstars.middleearth.client.render.FastMesher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

// the fast mesher's cached plan for a single-variant model
@Mixin(SimpleBlockStateModel.class)
public abstract class FastMesherSimpleModelMixin implements FastMesher.SimpleModel {
    @Shadow @Final private BlockModelPart part;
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
    public BlockModelPart middleearth$part() {
        return part;
    }
}
