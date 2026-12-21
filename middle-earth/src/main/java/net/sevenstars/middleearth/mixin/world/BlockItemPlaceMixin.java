package net.sevenstars.middleearth.mixin.world;

import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.event.WorldEventSources;
import net.sevenstars.middleearth.features.world.event.WorldEventType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// World Update block place event
@Mixin(BlockItem.class)
public class BlockItemPlaceMixin {
    @Inject(method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;", at = @At("RETURN"))
    private void me$worldPlace(ItemPlacementContext context, CallbackInfoReturnable<ActionResult> cir) {
        if (cir.getReturnValue().isAccepted() && context.getPlayer() instanceof ServerPlayerEntity player) {
            BlockPos pos = context.getBlockPos();
            WorldEventSources.block(WorldEventType.BLOCK_PLACE, player, pos, context.getWorld().getBlockState(pos));
        }
    }
}
