package net.sevenstars.middleearth.features.generation.worldfeatures.chain;

import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PillarBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

public class ChainFeature extends Feature<ChainFeatureConfig> {

    public ChainFeature(Codec<ChainFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<ChainFeatureConfig> context) {
        BlockPos blockPos = context.getOrigin();
        StructureWorldAccess structureWorldAccess = context.getWorld();
        Random random = context.getRandom();
        ChainFeatureConfig config = context.getConfig();
        int maxDistance = config.maxLength;
        Direction direction = config.direction;

        // a block of the chain already standing at its top (placed by the structure, so turned with it) sets the whole
        // chain's state: a talan's rope ladder hangs against its floor whichever way the talan faces
        BlockState placed = structureWorldAccess.getBlockState(blockPos);
        boolean own = placed.isOf(config.chainBlock.getBlock());
        BlockState startBlock = own ? placed : config.startBlock, chainBlock = own ? placed : config.chainBlock, endBlock = own ? placed : config.endBlock;
        this.setBlockState(structureWorldAccess, blockPos, startBlock);
        for(int i = 1; i <= maxDistance; i++) {
            BlockState mutableBlockState = structureWorldAccess.getBlockState(blockPos.mutableCopy().offset(direction, i));
            // runs on through leaves, plants and litter, stopping only at the ground or something solid
            if(mutableBlockState.isOf(Blocks.AIR) || mutableBlockState.isIn(BlockTags.REPLACEABLE_BY_TREES) || mutableBlockState.isReplaceable()) {
                this.setBlockState(structureWorldAccess, blockPos.mutableCopy().offset(direction, i), chainBlock);
            } else {
                this.setBlockState(structureWorldAccess, blockPos.mutableCopy().offset(direction, Math.max(0, i - 1)), endBlock);
                break;
            }
        }
        return true;
    }
}
