package net.sevenstars.middleearth.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.Item;
import net.minecraft.util.Colors;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.sevenstars.middleearth.features.npcs.settlement.MarkerBlock;
import net.sevenstars.middleearth.world.biomes.BiomeAmbianceME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    // As long as vanilla's marker particle lives
    @Unique
    private static final int MARKER_MILLIS = 4000;

    // Shown to who holds one, as a barrier is
    @ModifyExpressionValue(method = "getBlockParticle", at = @At(value = "INVOKE", target = "Ljava/util/Set;contains(Ljava/lang/Object;)Z"))
    private boolean showMarkers(boolean shown, @Local Item held) {
        return shown || Block.getBlockFromItem(held) instanceof MarkerBlock;
    }

    // A box round the icon, gone when it is
    @Inject(method = "randomBlockDisplayTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;addParticleClient(Lnet/minecraft/particle/ParticleEffect;DDDDDD)V", ordinal = 0, shift = At.Shift.AFTER))
    private void outlineMarkers(CallbackInfo info, @Local(argsOnly = true) BlockPos.Mutable pos, @Local BlockState state) {
        if(state.getBlock() instanceof MarkerBlock)
            GizmoDrawing.box(pos.toImmutable(), DrawStyle.stroked(Colors.WHITE)).withLifespan(MARKER_MILLIS);
    }

    // Rolled for each biome particle at a random block near the player
    @ModifyExpressionValue(method = "randomBlockDisplayTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/AmbientParticle;shouldAddParticle(Lnet/minecraft/util/math/random/Random;)Z"))
    private boolean keepParticlesUnderCover(boolean shouldAdd, @Local(argsOnly = true) BlockPos.Mutable pos) {
        if(!shouldAdd)
            return false;
        ClientWorld world = (ClientWorld) (Object) this;
        BiomeAmbianceME ambiance = world.getBiome(pos).getKey().map(BiomeAmbianceME::of).orElse(null);
        if(ambiance == null || ambiance.getParticles() == null || !ambiance.getParticles().underCover())
            return true;
        return pos.getY() < world.getTopY(Heightmap.Type.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }
}
