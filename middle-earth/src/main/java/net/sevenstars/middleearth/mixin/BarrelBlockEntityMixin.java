package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Crates and thin barrels load as plain barrels, so the name has to come from the block
@Mixin(BarrelBlockEntity.class)
public class BarrelBlockEntityMixin {

    @ModifyReturnValue(method = "getContainerName", at = @At("RETURN"))
    private Text nameAfterBlock(Text original) {
        Identifier block = Registries.BLOCK.getId(((BarrelBlockEntity) (Object) this).getCachedState().getBlock());
        return block.getNamespace().equals(MiddleEarth.MOD_ID) ? Text.translatable(block.toTranslationKey("container")) : original;
    }
}
