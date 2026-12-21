package net.sevenstars.middleearth.block.special.skull;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.block.special.remains.RemainsBlockEntity;

public class OldSkullBlockEntity extends RemainsBlockEntity {
    public OldSkullBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistryME.OLD_SKULL, pos, state);
    }
}
