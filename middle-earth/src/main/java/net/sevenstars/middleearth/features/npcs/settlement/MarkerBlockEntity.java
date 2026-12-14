package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.npcs.NpcBlockEntities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public class MarkerBlockEntity extends BlockEntity {
    private static final Logger LOG = LoggerFactory.getLogger("MarkerBlockEntity");

    // Empty for data that has no known kind, which leaves the marker inert
    private Optional<MarkerKind> kind = Optional.empty();

    public MarkerBlockEntity(BlockPos pos, BlockState state) {
        super(NpcBlockEntities.MARKER, pos, state);
    }

    public Optional<MarkerKind> kind() {
        return kind;
    }

    public void setKind(MarkerKind kind) {
        this.kind = Optional.of(kind);
        markDirty();
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        kind = view.read("kind", MarkerKind.CODEC);
        if(kind.isEmpty())
            LOG.debug("Marker at {} has no known kind", pos.toShortString());
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        kind.ifPresent(value -> view.put("kind", MarkerKind.CODEC, value));
    }
}
