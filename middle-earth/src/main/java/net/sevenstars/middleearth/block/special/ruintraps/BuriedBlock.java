package net.sevenstars.middleearth.block.special.ruintraps;

import net.minecraft.block.Block;
import net.minecraft.block.BrushableBlock;
import net.minecraft.sound.SoundEvent;

// Suspicious gravel or sand that brushes out into disturbed ground (which fills up again) instead of plain gravel or sand
public class BuriedBlock extends BrushableBlock {
    public BuriedBlock(Block disturbed, SoundEvent brushing, SoundEvent brushed, Settings settings) {
        super(disturbed, brushing, brushed, settings);
    }
}
