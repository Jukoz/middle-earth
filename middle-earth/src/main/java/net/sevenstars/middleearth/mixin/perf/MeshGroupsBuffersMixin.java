package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.Buffers;
import net.sevenstars.middleearth.client.render.MeshGroups;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// the facing groups of the mesh a section's buffers currently hold; null for a section-relative mesh
@Mixin(Buffers.class)
public abstract class MeshGroupsBuffersMixin implements MeshGroups.Holder {
    @Unique private volatile MeshGroups middleearth$groups;

    @Override
    public MeshGroups middleearth$groups() {
        return middleearth$groups;
    }

    @Override
    public void middleearth$setGroups(MeshGroups groups) {
        middleearth$groups = groups;
    }
}
