package net.sevenstars.middleearth.mixin.ruins;

import net.minecraft.block.entity.BrushableBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.sevenstars.middleearth.entity.ghost.HimringGhostEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.block.special.ruintraps.DisturbedBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hands a brushed-out dig spot's finds table on to the disturbed ground it turns into, so the spot can fill up again.
// The table is cleared when the find is rolled, so it is kept aside then. Brushing a spot out also rouses any Himring
// ghosts nearby
@Mixin(BrushableBlockEntity.class)
public abstract class BrushableBlockEntityMixin {
    @Shadow private RegistryKey<LootTable> lootTable;

    @Unique private RegistryKey<LootTable> me$brushedTable;

    @Inject(method = "generateItem", at = @At("HEAD"))
    private void me$keepTable(ServerWorld world, LivingEntity brusher, ItemStack brush, CallbackInfo ci) {
        if (lootTable != null) me$brushedTable = lootTable;
    }

    @Inject(method = "finishBrushing", at = @At("TAIL"))
    private void me$handOn(ServerWorld world, LivingEntity brusher, ItemStack brush, CallbackInfo ci) {
        BrushableBlockEntity self = (BrushableBlockEntity) (Object) this;
        if (brusher instanceof PlayerEntity player) HimringGhostEntity.disturb(world, self.getPos(), player);
        if (me$brushedTable == null) return;
        if (world.getBlockEntity(self.getPos()) instanceof DisturbedBlockEntity disturbed) {
            disturbed.brushedFrom(me$brushedTable.getValue(), world.getTimeOfDay());
        }
    }
}
