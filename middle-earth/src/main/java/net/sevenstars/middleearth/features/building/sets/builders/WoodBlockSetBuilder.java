package net.sevenstars.middleearth.features.building.sets.builders;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.TintedParticleLeavesBlock;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.features.building.sets.BlockRecordTypes;
import net.sevenstars.middleearth.features.building.sets.WoodBlockTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class WoodBlockSetBuilder {
    public boolean vanilla = false;
    public final List<WoodBlockTypes> existingList;

    public BlockRecordTypes.WoodSet logBlocks;
    public BlockRecordTypes.WoodSet strippedLogBlocks;

    public BlockRecordTypes.MushroomStemSet mushroomStemBlocks;

    public BlockRecordTypes.PlanksSet planksBlocks;

    public BlockRecordTypes.WoodRedstoneBlocks redstoneBlocks;

    public BlockRecordTypes.WoodFurnitureBlocks furnitureBlocks;

    public BlockRecordTypes.RegularSet roofingBlocks;
    public BlockRecordTypes.RegularSet shinglesBlocks;

    public Block leaves;
    public Function<AbstractBlock.Settings, Block> leavesFactory = settings -> new TintedParticleLeavesBlock(0.01F, settings);
    public boolean grayscaleLeaves = false;
    public Block sapling;

    public String setName;
    public float hardness;
    public float blastResistance;
    public MapColor mapColor;
    public MapColor leavesMapColor = MapColor.DARK_GREEN;
    public NoteBlockInstrument instrument;
    public BlockSoundGroup soundGroup;

    public WoodBlockSetBuilder(String name, float hardness, float blastResistance,
                               MapColor mapColor, NoteBlockInstrument instrument, BlockSoundGroup soundGroup, Block sapling){
        this.setName = name;
        this.hardness = hardness;
        this.blastResistance = blastResistance;
        this.mapColor = mapColor;
        this.instrument = instrument;
        this.soundGroup = soundGroup;
        this.sapling = sapling;

        this.existingList = new ArrayList<>();
    }

    public WoodBlockSetBuilder addToSet(WoodBlockTypes type) {
        this.existingList.add(type);
        return this;
    }

    public WoodBlockSetBuilder vanilla(boolean vanilla) {
        this.vanilla = vanilla;
        return this;
    }

    public WoodBlockSetBuilder grayscaleLeaves() {
        this.grayscaleLeaves = true;
        return this;
    }

    public WoodBlockSetBuilder leavesFactory(Function<AbstractBlock.Settings, Block> leavesFactory) {
        this.leavesFactory = leavesFactory;
        return this;
    }

    public WoodBlockSetBuilder leavesColor(MapColor leavesMapColor) {
        this.leavesMapColor = leavesMapColor;
        return this;
    }
}
