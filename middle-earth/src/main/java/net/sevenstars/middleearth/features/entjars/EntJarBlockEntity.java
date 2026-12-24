package net.sevenstars.middleearth.features.entjars;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;

/** The world time a full jar of water began to turn, kept so it goes on brewing while nobody is near. */
public class EntJarBlockEntity extends BlockEntity {
    private long since = -1;

    public EntJarBlockEntity(BlockPos pos, BlockState state) {
        super(EntJars.ENT_JAR_ENTITY, pos, state);
    }

    long since() {
        return since;
    }

    void setSince(long since) {
        this.since = since;
        markDirty();
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putLong("since", since);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        since = view.getLong("since", -1L);
    }
}
