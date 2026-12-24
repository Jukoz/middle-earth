package net.sevenstars.middleearth.mixin.client;

import net.minecraft.block.BlockState;
import net.minecraft.block.TintedParticleLeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.ParticleUtil;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.sevenstars.middleearth.client.lod.LeafParticleColours;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Leaves coloured in their own texture have no tint, and the falling leaf sprite is grey: it takes the texture's colour
@Mixin(TintedParticleLeavesBlock.class)
public abstract class LeafParticleTintMixin {
    @Inject(method = "spawnLeafParticle(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/math/random/Random;)V", at = @At("HEAD"), cancellable = true)
    private void middleearth$ownColour(World world, BlockPos pos, Random random, CallbackInfo ci) {
        BlockState state = world.getBlockState(pos);
        if (MinecraftClient.getInstance().getBlockColors().getColor(state, world, pos, 0) != -1) return;
        int rgb = LeafParticleColours.of(state.getBlock());
        if (rgb == 0) return;
        ParticleUtil.spawnParticle(world, pos, random, TintedParticleEffect.create(ParticleTypes.TINTED_LEAVES, rgb));
        ci.cancel();
    }
}
