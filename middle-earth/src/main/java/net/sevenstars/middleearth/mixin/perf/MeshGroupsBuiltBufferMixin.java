package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.util.BufferAllocator;
import net.sevenstars.middleearth.client.render.CompactTerrain;
import net.sevenstars.middleearth.client.render.MeshGroups;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

// carries a region-relative mesh's facing groups from the builder thread to its upload, and lets a packed mesh shrink
@Mixin(BuiltBuffer.class)
public abstract class MeshGroupsBuiltBufferMixin implements MeshGroups.Holder, CompactTerrain.Shrink {
    @Shadow @Final private BufferAllocator.CloseableBuffer buffer;
    @Unique private MeshGroups middleearth$groups;

    @Override
    public MeshGroups middleearth$groups() {
        return middleearth$groups;
    }

    @Override
    public void middleearth$setGroups(MeshGroups groups) {
        middleearth$groups = groups;
    }

    @Override
    public void middleearth$shrink(int bytes) {
        ((CompactTerrain.Resizable) buffer).middleearth$resize(bytes);
    }
}
