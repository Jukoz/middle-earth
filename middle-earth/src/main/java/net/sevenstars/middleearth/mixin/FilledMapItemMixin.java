package net.sevenstars.middleearth.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.item.FilledMapItem;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.sevenstars.middleearth.MiddleEarth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.features.world.taurnufuin.TaurNuFuin;

@Mixin(FilledMapItem.class)
public class FilledMapItemMixin {
    @Redirect(
            method = "updateColors",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/block/BlockState;getMapColor(Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/MapColor;"
            )
    )
    private MapColor preventNullMapColor(BlockState state, BlockView world, BlockPos pos) {
        MapColor color = state.getMapColor(world, pos);
        //debug(state, world, pos);
        return color == null ? MapColor.CLEAR : color;
    }

    // Minecraft maps neither draw nor track anyone inside Taur-nu-Fuin
    @Inject(method = "inventoryTick", at = @At("HEAD"), cancellable = true)
    private void middleearth$bewilder(ItemStack stack, ServerWorld world, Entity entity, EquipmentSlot slot, CallbackInfo ci) {
        if (TaurNuFuin.bewilders(world, entity.getBlockPos())) ci.cancel();
    }

    private void debug(BlockState state, BlockView world, BlockPos pos) {
        MapColor color = state.getMapColor(world, pos);

        if (color == null) {
            MiddleEarth.LOGGER.logError("Null map color at " +  pos+ " block " + state.toString());
        }
    }
}
