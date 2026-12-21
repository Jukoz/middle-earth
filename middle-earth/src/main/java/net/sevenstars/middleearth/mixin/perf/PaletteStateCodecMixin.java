package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.PalettesFactory;
import net.sevenstars.middleearth.perf.StateNbtCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// chunk palettes save block states through a cache of their NBT (see StateNbtCache)
@Mixin(PalettesFactory.class)
public abstract class PaletteStateCodecMixin {
    @ModifyExpressionValue(method = "fromRegistryManager", at = @At(value = "FIELD", target = "Lnet/minecraft/block/BlockState;CODEC:Lcom/mojang/serialization/Codec;"))
    private static Codec<BlockState> middleearth$cachedStates(Codec<BlockState> codec) {
        return StateNbtCache.wrap(codec);
    }
}
