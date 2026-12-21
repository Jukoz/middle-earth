package net.sevenstars.middleearth.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.Direction;
import net.minecraft.world.biome.Biome;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.sevenstars.middleearth.features.generation.biomes.BiomeAmbianceME;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticlesMode;

import java.util.Optional;

@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    // biome particles (ash, snow, motes) that may start in one tick: vanilla rolls ~1,300 blocks a tick, so a dense
    // biome would otherwise add up to ~130 a tick and hold thousands alive; halved on decreased particles, none on minimal
    @Unique
    private static final int AMBIENT_PER_TICK = 64;
    @Unique
    private int me$ambientLeft;

    @Inject(method = "doRandomBlockDisplayTicks", at = @At("HEAD"))
    private void resetAmbientBudget(int centerX, int centerY, int centerZ, CallbackInfo ci) {
        ParticlesMode mode = MinecraftClient.getInstance().options.getParticles().getValue();
        me$ambientLeft = Math.round((mode == ParticlesMode.MINIMAL ? 0 : mode == ParticlesMode.DECREASED ? AMBIENT_PER_TICK / 2 : AMBIENT_PER_TICK)
                * net.sevenstars.middleearth.client.settings.MeOptions.ambientParticles());
    }

    // rolled for each biome particle at a random block near the player
    @ModifyExpressionValue(method = "randomBlockDisplayTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/AmbientParticle;shouldAddParticle(Lnet/minecraft/util/math/random/Random;)Z"))
    private boolean keepParticlesUnderCover(boolean shouldAdd, @Local(argsOnly = true) BlockPos.Mutable pos) {
        if(!shouldAdd || me$ambientLeft <= 0)
            return false;
        boolean add = me$decide(pos);
        if(add)
            me$ambientLeft--;
        return add;
    }

    @Unique
    private boolean me$decide(BlockPos.Mutable pos) {
        ClientWorld world = (ClientWorld) (Object) this;
        Optional<RegistryKey<Biome>> key = world.getBiome(pos).getKey();
        if(key.isPresent() && BiomeAmbianceME.fallsFromCeiling(key.get())) {
            pos.move(Direction.UP);
            BlockState above = world.getBlockState(pos);
            boolean roofed = !above.isAir() && above.getFluidState().isEmpty() && above.isFullCube(world, pos);
            pos.move(Direction.DOWN);
            return roofed;
        }
        BiomeAmbianceME ambiance = key.map(BiomeAmbianceME::of).orElse(null);
        // high-ground snow falls only from weather: none under a clear sky, thickening with the rain or storm
        if(ambiance != null && ambiance.getParticles() != null && ambiance.getParticles().particle() == net.minecraft.particle.ParticleTypes.SNOWFLAKE
                && world.random.nextFloat() >= Math.max(world.getRainGradient(1f), world.getThunderGradient(1f)))
            return false;
        // Orodruin's heat keeps the lower crater clear of falling ash
        if(ambiance != null && ambiance.getParticles() != null && (ambiance.getParticles().particle() == net.minecraft.particle.ParticleTypes.WHITE_ASH
                || ambiance.getParticles().particle() == net.minecraft.particle.ParticleTypes.ASH)
                && world.random.nextFloat() < net.sevenstars.middleearth.client.clouds.AshFall.craterClear(pos.getX(), pos.getY(), pos.getZ()))
            return false;
        // biome mist is laid as a few banks by MistField, never rolled block by block
        if(ambiance != null && ambiance.getParticles() != null && ambiance.getParticles().particle() == ParticleTypeRegistryME.BIOME_FOG_PARTICLE)
            return false;
        if(ambiance == null || ambiance.getParticles() == null || !ambiance.getParticles().underCover())
            return true;
        return pos.getY() < world.getTopY(Heightmap.Type.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }
}
