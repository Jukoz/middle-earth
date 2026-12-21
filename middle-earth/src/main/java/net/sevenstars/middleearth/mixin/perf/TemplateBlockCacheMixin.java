package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.Block;
import net.minecraft.structure.StructureTemplate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// a template's per-block lookup fills lazily; with structures placed on several threads it must be a concurrent map
@Mixin(StructureTemplate.PalettedBlockInfoList.class)
public abstract class TemplateBlockCacheMixin {
    @Shadow @Final @Mutable private Map<Block, List<StructureTemplate.StructureBlockInfo>> blockToInfos;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void middleearth$concurrentCache(CallbackInfo ci) {
        blockToInfos = new ConcurrentHashMap<>();
    }
}
