package net.sevenstars.middleearth.features.npcs.initializer;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.types.NpcType;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import org.jetbrains.annotations.Nullable;

public class NpcEntityBuilder {
    NpcEntity entity;
    World world;

    public NpcEntityBuilder(World world, NpcType npcType, @Nullable BlockPos pos){
        this.world = world;
        this.entity = new NpcEntity(npcType.getEntityType(), this.world);
        this.entity.prepareNpcIdentifier(npcType.getId());
        if(pos != null)
            this.entity.setPosition(pos.toCenterPos());
    }

    public NpcEntity build(){
        this.entity.tryToInitializeData();
        return this.entity;
    }

    public NpcEntity forceBuild() {
        this.entity.tryToInitializeData();
        return this.entity;
    }

}
