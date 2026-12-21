package net.sevenstars.middleearth.features.cooking.showpiece;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** A rack weapons stand up in: right-click with a weapon to rack it, right-click with an empty hand to take one back. */
public class WeaponRackBlock extends ShowpieceBlock implements BlockEntityProvider {
    private final float weaponScale;
    private final float[] slots;

    /** @param weaponScale racked weapons' size against a placed block; @param slots each slot's x along the rack, in core-block pixels, facing north */
    public WeaponRackBlock(Settings settings, Supplier<Showpiece> showpiece, Supplier<Block> partBlock, float weaponScale, float... slots) {
        super(settings, showpiece, partBlock);
        this.weaponScale = weaponScale;
        this.slots = slots;
    }

    public float weaponScale() {
        return weaponScale;
    }

    public float[] slots() {
        return slots;
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends net.minecraft.block.HorizontalFacingBlock> getCodec() {
        return createCodec(settings -> new WeaponRackBlock(settings, this::showpiece, partBlock(), weaponScale, slots));
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || stack.isEmpty() || !(world.getBlockEntity(pos) instanceof WeaponRackBlockEntity rack)) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        return rack.put(world, player, stack) ? ActionResult.SUCCESS : ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !(world.getBlockEntity(pos) instanceof WeaponRackBlockEntity rack)) return ActionResult.PASS;
        return rack.take(world, player, hit.getPos()) ? ActionResult.SUCCESS : ActionResult.PASS;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new WeaponRackBlockEntity(pos, state);
    }
}
