package net.sevenstars.middleearth.client.renderer.refinery;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.random.Random;
import org.jspecify.annotations.Nullable;

/**
 * A pixel-sized blob of molten metal flicked off the pot's lip while it pours, as in the concept render: it hops up,
 * falls, glows at full brightness and leaves no smoke. Velocity comes from the spawn call.
 */
@Environment(EnvType.CLIENT)
public class MoltenSparkParticle extends BillboardParticle {
    MoltenSparkParticle(ClientWorld world, double x, double y, double z, double vx, double vy, double vz, SpriteProvider sprites) {
        super(world, x, y, z, vx, vy, vz, sprites.getFirst());
        this.velocityX = vx;
        this.velocityY = vy;
        this.velocityZ = vz;
        this.gravityStrength = 0.16F;
        this.velocityMultiplier = 0.98F;
        this.scale = 0.035F;
        this.maxAge = 14;
    }

    @Override
    public BillboardParticle.RenderType getRenderType() {
        return RenderType.PARTICLE_ATLAS_OPAQUE;
    }

    @Override
    public int getBrightness(float tint) {
        return 0xF000F0;
    }

    @Environment(EnvType.CLIENT)
    public static class Factory implements ParticleFactory<SimpleParticleType> {
        private final SpriteProvider sprites;

        public Factory(SpriteProvider sprites) {
            this.sprites = sprites;
        }

        @Override
        public @Nullable Particle createParticle(SimpleParticleType type, ClientWorld world, double x, double y, double z,
                                                 double vx, double vy, double vz, Random random) {
            return new MoltenSparkParticle(world, x, y, z, vx, vy, vz, sprites);
        }
    }
}
