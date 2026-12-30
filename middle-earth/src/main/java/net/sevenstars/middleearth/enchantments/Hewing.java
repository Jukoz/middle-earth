package net.sevenstars.middleearth.enchantments;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;

public class Hewing {
    // The break event does not say which face was hit
    private static final AttachmentType<MinedFace> MINED_FACE = AttachmentRegistry.create(Identifier.of(MiddleEarth.MOD_ID, "mined_face"));

    private record MinedFace(BlockPos pos, Direction face) {
    }

    public static ActionResult onAttackBlock(PlayerEntity player, World world, Hand hand, BlockPos pos, Direction face) {
        if (!world.isClient()) {
            player.setAttached(MINED_FACE, new MinedFace(pos.toImmutable(), face));
        }
        return ActionResult.PASS;
    }

    public static List<BlockPos> findBlocks(PlayerEntity player, ItemStack stack, BlockPos mined) {
        int level = EnchantmentsME.getLevel(player.getEntityWorld(), EnchantmentsME.HEWING, stack);
        Direction facing = player.getHorizontalFacing();
        Direction face = minedFace(player, mined);
        List<BlockPos> area = face.getAxis().isVertical()
                ? BlockArea.of(mined, facing, facing.rotateYClockwise(), level)
                : BlockArea.of(mined, Direction.UP, face.rotateYClockwise(), level);
        area.remove(mined);
        return area;
    }

    private static Direction minedFace(PlayerEntity player, BlockPos mined) {
        MinedFace minedFace = player.getAttached(MINED_FACE);
        if (minedFace != null && minedFace.pos().equals(mined)) {
            return minedFace.face();
        }
        // Broken by another mod, or finished late after the next block was started
        return player.getFacing().getOpposite();
    }
}
