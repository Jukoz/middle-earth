package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.LeavesBlock;
import net.minecraft.world.tick.OrderedTick;
import net.minecraft.world.tick.SimpleTickScheduler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every leaf placed during generation queued a tick to recount its distance from a log: millions per explored region,
 * held in memory and saved with each chunk. Unfinished chunks no longer keep them; a leaf left with a stale distance
 * recounts it before it would decay (LeafDecayRecheckMixin), and fixing one leaf wakes its neighbours through the
 * normal tick path. -Dmiddleearth.genLeafTicks=true keeps them.
 */
@Mixin(SimpleTickScheduler.class)
public abstract class GenLeafTickMixin {
    @Inject(method = "scheduleTick(Lnet/minecraft/world/tick/OrderedTick;)V", at = @At("HEAD"), cancellable = true)
    private void middleearth$dropGenLeafTick(OrderedTick<?> tick, CallbackInfo ci) {
        if (tick.type() instanceof LeavesBlock) ci.cancel();
    }
}
