package net.sevenstars.middleearth.utils;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class PlayerUtil {
    private static final TagKey<Block> CLIMBING_UNALLOWED_BLOCKS = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("climbing_attribute_unallowed_blocks"));

    public static boolean isAgainstWall(PlayerEntity entity) {
        World world = entity.getEntityWorld();
        // Shrunk vertically so the floor and ceiling don't count as a wall
        Box reach = entity.getBoundingBox().expand(0.01, -0.01, 0.01);
        VoxelShape reachShape = VoxelShapes.cuboid(reach);
        ShapeContext context = ShapeContext.of(entity);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        // Starts one block lower to catch fences and walls, which are taller than a block
        for (int x = MathHelper.floor(reach.minX); x <= MathHelper.floor(reach.maxX); x++) {
            for (int y = MathHelper.floor(reach.minY) - 1; y <= MathHelper.floor(reach.maxY); y++) {
                for (int z = MathHelper.floor(reach.minZ); z <= MathHelper.floor(reach.maxZ); z++) {
                    pos.set(x, y, z);
                    BlockState state = world.getBlockState(pos);
                    if (state.isIn(CLIMBING_UNALLOWED_BLOCKS)) {
                        continue;
                    }
                    VoxelShape shape = state.getCollisionShape(world, pos, context);
                    if (!shape.isEmpty() && VoxelShapes.matchesAnywhere(shape.offset(x, y, z), reachShape, BooleanBiFunction.AND)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean isOfRace(@NotNull PlayerEntity player, @NotNull List<RaceType> types){
        RaceType type = RaceUtil.getRaceType(player);
        return type != null && types.contains(type);
    }

    public static float getTeleportDelay(PlayerEntity player) {
        return player.isInCreativeMode() ? 0 : ServerConfigME.DELAY_ON_TELEPORT_CONFIRMATION;
    }
}
