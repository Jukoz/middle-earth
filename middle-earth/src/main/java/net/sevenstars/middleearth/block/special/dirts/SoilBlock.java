package net.sevenstars.middleearth.block.special.dirts;

import net.minecraft.block.Block;

public interface SoilBlock {
    // What FarmlandBlockMixin turns the block back into, dirt in vanilla
    Block getSoil();
}
