package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ForgingScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.ForgingSlotsManager;
import net.sevenstars.middleearth.config.ServerConfigME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AnvilScreenHandler.class)
public abstract class AnvilScreenHandlerMixin extends ForgingScreenHandler {
    public AnvilScreenHandlerMixin(ScreenHandlerType<?> type, int syncId, PlayerInventory playerInventory, ScreenHandlerContext context, ForgingSlotsManager forgingSlotsManager) {
        super(type, syncId, playerInventory, context, forgingSlotsManager);
    }

    // Only blocks raising a level past the cap, so items already above it can still be renamed, repaired and enchanted
    @WrapOperation(method = "updateResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/inventory/CraftingResultInventory;setStack(ILnet/minecraft/item/ItemStack;)V"))
    private void interceptAnvilOutput(CraftingResultInventory outputInventory, int slot, ItemStack stack, Operation<Void> original) {
        if (!stack.isEmpty()) {
            var previousEnchants = EnchantmentHelper.getEnchantments(this.input.getStack(0));
            var enchants = EnchantmentHelper.getEnchantments(stack);
            for (var entry : enchants.getEnchantmentEntries()) {
                var enchant = entry.getKey();
                if (entry.getIntValue() <= previousEnchants.getLevel(enchant)) continue;
                if ((enchant.matchesKey(Enchantments.SHARPNESS) && entry.getIntValue() > ServerConfigME.SHARPNESS_MAX_LEVEL)
                        || (enchant.matchesKey(Enchantments.POWER) && entry.getIntValue() > ServerConfigME.POWER_MAX_LEVEL)) {
                    original.call(outputInventory, slot, ItemStack.EMPTY);
                    return;
                }
            }
        }
        original.call(outputInventory, slot, stack);
    }
}
