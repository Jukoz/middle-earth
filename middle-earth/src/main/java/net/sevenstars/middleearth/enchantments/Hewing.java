package net.sevenstars.middleearth.enchantments;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class Hewing {
    // The break event does not say which face was hit
    private static final Map<PlayerEntity, MinedFace> MINED_FACES = new WeakHashMap<>();

    private record MinedFace(BlockPos pos, Direction face) {
    }

    public static ActionResult onAttackBlock(PlayerEntity player, World world, Hand hand, BlockPos pos, Direction face) {
        if (!world.isClient()) {
            MINED_FACES.put(player, new MinedFace(pos.toImmutable(), face));
        }
        return ActionResult.PASS;
    }

    public static List<BlockPos> findBlocks(PlayerEntity player, ItemStack stack, BlockPos mined) {
        int level = EnchantmentsME.getLevel(player.getEntityWorld(), EnchantmentsME.HEWING, stack);
        Direction facing = player.getHorizontalFacing();
        Direction face = minedFace(player, mined);
        if (face.getAxis().isVertical()) {
            return BlockArea.of(mined, facing, facing.rotateYClockwise(), level);
        }
        return BlockArea.of(mined, Direction.UP, face.rotateYClockwise(), level);
    }

    private static Direction minedFace(PlayerEntity player, BlockPos mined) {
        MinedFace minedFace = MINED_FACES.get(player);
        if (minedFace != null && minedFace.pos().equals(mined)) {
            return minedFace.face();
        }
        // Broken without an attack on it, by another mod say: go by the camera
        return player.getFacing().getOpposite();
    }
}
