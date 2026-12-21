package net.sevenstars.middleearth.particles.custom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.*;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// A mist sprite: large and translucent, so what it costs is overdraw and sorting, never its own logic. Biome mist comes
// as a few banks laid around the camera by MistField; the particle type spawned by blocks (mistweed) is held to a small
// share of its own. Neither collides with blocks, and the canopy check runs once a second.
public class BiomeFogParticle extends BillboardParticle {
    private static final int MAX_LOOSE = 48;
    // the live sprites themselves rather than counters: the particle manager can drop a sprite without killing it
    // (its per-sheet cap), so a sprite not ticked for a couple of seconds is taken as gone
    private static final List<BiomeFogParticle> LOOSE = new ArrayList<>();
    private static final List<BiomeFogParticle> BANKS = new ArrayList<>();
    private static int clock;
    private int lastTicked;
    // a new world clears every particle without marking it dead, so the counts start over with it
    private static ClientWorld countedWorld;
    @Nullable
    private static SpriteProvider sprites;

    private final BlockPos spawnPos;
    private final boolean bank;

    BiomeFogParticle(ClientWorld clientWorld, double d, double e, double f, double velocityX, double velocityY, double velocityZ, Sprite sprite, boolean bank) {
        super(clientWorld, d, e, f, 0.0, 0.0, 0.0, sprite);
        this.bank = bank;
        this.scale(bank ? 26.0F : 16.0F);
        this.setAlpha(0.0F);

        this.spawnPos = BlockPos.ofFloored(d, e, f);
        this.collidesWithWorld = false;
        recount(clientWorld);
        this.lastTicked = clock;
        (bank ? BANKS : LOOSE).add(this);

        this.velocityX = velocityX + (double)(this.random.nextFloat() / 750.0F);
        this.velocityY = velocityY;
        this.velocityZ = velocityZ;
    }

    private static void recount(ClientWorld world) {
        if (world != countedWorld) {
            countedWorld = world;
            LOOSE.clear();
            BANKS.clear();
        }
    }

    private static int live(List<BiomeFogParticle> list) {
        list.removeIf(p -> !p.isAlive() || clock - p.lastTicked > 40);
        return list.size();
    }

    // called once a client tick by MistField
    public static int banksAlive(ClientWorld world) {
        clock++;
        recount(world);
        return live(BANKS);
    }

    // a bank laid by MistField; nothing until the particle's sprites are loaded
    public static void addBank(ClientWorld world, double x, double y, double z, int maxAge) {
        if (sprites == null) return;
        BiomeFogParticle p = new BiomeFogParticle(world, x, y, z, 0, 0, 0, sprites.getSprite(world.random), true);
        p.setMaxAge(maxAge);
        MinecraftClient.getInstance().particleManager.addParticle(p);
    }

    @Override
    protected RenderType getRenderType() {
        return RenderType.PARTICLE_ATLAS_TRANSLUCENT;
    }

    @Override
    protected int getBrightness(float tint) {
        return (int)(255.0F * getFadeAmount(this.getLifetimeProgress((float)this.age + tint), 0.1F, 0.3F));
    }

    public void tick() {
        this.lastTicked = clock;
        if (this.age % 20 == 0) {
            if (this.spawnPos.getY() > world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, this.spawnPos.getX(), this.spawnPos.getZ()) + 1) {
                this.markDead();
                return;
            }
            // a bank the player has walked away from fades out early, so the field moves with them
            if (bank && this.maxAge - this.age > 60 && MistField.tooFar(this.x, this.z)) {
                this.maxAge = this.age + 60;
            }
        }

        this.lastX = this.x;
        this.lastY = this.y;
        this.lastZ = this.z;

        if (this.alpha < 0.15F){
            this.setAlpha(getFadeAmount(this.getLifetimeProgress((float)this.age), 0.3F, 0.5F));
        }

        if (this.age++ < this.maxAge) {
            this.velocityX -= 0.00005F;
            this.velocityY += this.random.nextFloat() / 5000.0F * (float)(this.random.nextBoolean() ? 1 : -1);
            this.velocityZ += this.random.nextFloat() / 5000.0F * (float)(this.random.nextBoolean() ? 1 : -1);
            this.move(this.velocityX, this.velocityY, this.velocityZ);
        } else {
            this.markDead();
        }
    }

    private float getLifetimeProgress(float age) {
        return MathHelper.clamp(age / this.maxAge, 0.0F, 1.0F);
    }

    private static float getFadeAmount(float lifetimeProgress, float fadeIn, float fadeOut) {
        if (lifetimeProgress >= 1.0F - fadeIn) {
            return (1.0F - lifetimeProgress) / fadeIn;
        } else {
            return lifetimeProgress <= fadeOut ? lifetimeProgress / fadeOut : 1.0F;
        }
    }

    @Environment(EnvType.CLIENT)
    public static class Factory implements ParticleFactory<SimpleParticleType> {
        private final SpriteProvider spriteProvider;

        public Factory(SpriteProvider spriteProvider) {
            this.spriteProvider = spriteProvider;
            sprites = spriteProvider;
        }

        public Particle createParticle(SimpleParticleType simpleParticleType, ClientWorld clientWorld, double d, double e, double f, double g, double h, double i, Random random) {
            recount(clientWorld);
            if (live(LOOSE) >= MAX_LOOSE * net.sevenstars.middleearth.client.settings.MeOptions.regionEffects()) return null;
            BiomeFogParticle biomeFogParticle = new BiomeFogParticle(clientWorld, d, e, f, g, h, i, this.spriteProvider.getSprite(random), false);
            biomeFogParticle.setMaxAge(clientWorld.random.nextBetween(300, 400));
            return biomeFogParticle;
        }
    }
}
