package net.sevenstars.middleearth.client.clouds;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Lightning in the clouds, client side only (vanilla bolts and their fires are left as they are). Storm cells are the
 * shader's own (same hash, same 2520-block cells in the wind's frame, same 1250 s life), so a flash lands in a tower
 * that is really there. Most flashes stay in the cloud and light it from within; about one in five reaches the ground.
 * Sandstorms flash rarely and dry, Mount Doom's plume rarely with short violet bolts. Thunder follows each flash after
 * the time sound takes to cross the real distance (the world is about 20 m a block across, 6.8 m up), quieter and
 * lower the further it rolls, unheard past 20 km.
 */
@Environment(EnvType.CLIENT)
public final class MeLightning {
    private static final float STORM = 2520f;
    private static final double SOUND_SPEED = 343.0;
    private static final double AUDIBLE_M = 20000.0;
    private static final int MAX = 4;

    private record Flash(float x, float y, float z, float groundY, int kind, float seed, float reach, double start, double length, int pulses) {
    }

    private record Thunder(double at, float volume, float pitch, double dx, double dy, double dz, boolean crack) {
    }

    private static final List<Flash> FLASHES = new ArrayList<>();
    private static final List<Thunder> THUNDER = new ArrayList<>();
    private static final java.util.Random RNG = new java.util.Random();
    private static double lastSeconds = -1;
    private static long lastUpdateNs;
    private static ClientWorld lastWorld;
    private static boolean soft;
    private static float doomX = Float.NaN, doomZ;
    private static int skyVersion = -1;

    private MeLightning() {
    }

    // the shader's pcg3d hash, bit for bit
    private static int pcg3(int x, int y, int z) {
        x = x * 1664525 + 1013904223;
        y = y * 1664525 + 1013904223;
        z = z * 1664525 + 1013904223;
        x += y * z;
        y += z * x;
        z += x * y;
        x ^= x >>> 16;
        y ^= y >>> 16;
        z ^= z >>> 16;
        x += y * z;
        y += z * x;
        z += x * y;
        return x ^ y ^ z;
    }

    private static float u01(int mx, int mz, int salt) {
        return (pcg3(mx, mz, salt) >>> 8) / 16777216f;
    }

    /**
     * Called once a frame before the clouds are drawn: spawns flashes in the storm cells around, plays thunder that has
     * arrived and writes the live flashes into {@code out} (8 vec4s, the shader's Flash array).
     */
    public static void update(ClientWorld world, Vec3d camera, double seconds, float windX, float windZ, float rain, float thunder, float[] out) {
        if (world != lastWorld) {
            clear();
            lastWorld = world;
            doomX = Float.NaN;
        }
        if (SkyProfiles.version() != skyVersion) {
            skyVersion = SkyProfiles.version();
            doomX = Float.NaN;
        }
        lastUpdateNs = System.nanoTime();
        double dt = lastSeconds < 0 ? 0 : Math.max(0, Math.min(0.5, seconds - lastSeconds));
        lastSeconds = seconds;
        float clock = (float) (seconds % 100000.0);
        int setting = net.sevenstars.middleearth.client.settings.MeOptions.lightning();
        if (setting == 0) {
            lastUpdateNs = 0;
            FLASHES.clear();
            java.util.Arrays.fill(out, 0);
            return;
        }
        soft = setting == 1;
        if (dt > 0 && (thunder > 0.05 || rain > 0.05)) spawn(world, camera, clock, seconds, windX, windZ, rain, thunder, dt);
        if (dt > 0) ashPlume(world, camera, seconds, dt);
        playArrived(seconds);
        java.util.Arrays.fill(out, 0);
        int n = 0;
        for (Iterator<Flash> it = FLASHES.iterator(); it.hasNext(); ) {
            Flash f = it.next();
            double age = seconds - f.start;
            if (age > f.length || age < 0) {
                it.remove();
                continue;
            }
            if (n >= MAX) continue;
            // a few strokes down the same channel, each a bright return then a quick fade
            double pulseLen = f.length / f.pulses;
            double inPulse = (age % pulseLen) / pulseLen;
            float bright = (float) (Math.exp(-inPulse * 6.0) * (1.0 - 0.25 * Math.floor(age / pulseLen)));
            int o = n * 8;
            out[o] = f.x;
            out[o + 1] = f.y;
            out[o + 2] = f.z;
            out[o + 3] = Math.max(0f, bright);
            out[o + 4] = f.groundY;
            out[o + 5] = f.kind;
            // soft lightning lights the clouds but draws no channels
            out[o + 6] = soft ? -1 : f.seed;
            out[o + 7] = f.reach;
            n++;
        }
    }

    private static void spawn(ClientWorld world, Vec3d camera, float clock, double seconds, float windX, float windZ,
                              float rain, float thunder, double dt) {
        int cx = (int) Math.floor((camera.x + windX) / STORM), cz = (int) Math.floor((camera.z + windZ) / STORM);
        for (int dz = -4; dz <= 4; dz++) {
            for (int dx = -4; dx <= 4; dx++) {
                int idx = cx + dx, idz = cz + dz;
                int mx = Math.floorMod(idx, 20), mz = Math.floorMod(idz, 20);
                float h0 = u01(mx, mz, 7);
                if (h0 >= thunder * 0.45f) continue;
                float ph = (float) ((u01(mx, mz, 11) + clock / 1250.0) % 1.0);
                float grow = smooth(0f, 0.35f, ph), decay = smooth(0.65f, 0.9f, ph);
                float active = smooth(0.25f, 0.4f, ph) * (1 - smooth(0.8f, 0.92f, ph)) * (1 - decay);
                if (active <= 0) continue;
                float centerX = (idx + 0.25f + 0.5f * u01(mx, mz, 13)) * STORM - windX;
                float centerZ = (idz + 0.25f + 0.5f * u01(mx, mz, 17)) * STORM - windZ;
                int profile = SkyProfiles.at((int) centerX, (int) centerZ);
                var p = SkyProfiles.profile(profile);
                boolean desert = p != null && p.dust() > 0.6f;
                float rate = (desert ? 0.006f : 0.12f) * active * thunder;
                if (RNG.nextDouble() >= rate * dt) continue;
                float radius = (110f + 230f * grow) * (1 - 0.3f * decay);
                double a = RNG.nextDouble() * Math.PI * 2, r = Math.sqrt(RNG.nextDouble()) * radius * 0.6;
                float x = (float) (centerX + Math.cos(a) * r), z = (float) (centerZ + Math.sin(a) * r);
                float ground = CloudWeatherMap.groundY((int) x, (int) z);
                float wb = p != null ? Math.max(0, Math.min(1, (p.base() - 200) / 300f)) : 0.4f;
                float cold = p != null ? p.cold() : 0, gloom = p != null ? p.gloom() : 0;
                float base = Math.max(170f + wb * 100f + (1f - rain) * 35f - rain * (55f + 25f * cold) - gloom * 25f, Math.min(CloudWeatherMap.floorY((int) x, (int) z) + 90f + (1f - rain) * 30f, 430f));
                float maxTop = 1500f + 600f * u01(mx, mz, 19);
                float top = base + 120f + (maxTop - base - 120f) * grow;
                if (desert) {
                    // dry lightning in a sandstorm's dust, low over the ground
                    add(world, camera, seconds, x, ground + 110f + RNG.nextFloat() * 60f, z, ground, 2, 120f);
                } else if (RNG.nextFloat() < 0.2f) {
                    add(world, camera, seconds, x, base, z, ground, 1, 260f);
                } else {
                    add(world, camera, seconds, x, base + 80f + RNG.nextFloat() * Math.max(40f, (top - base) * 0.6f), z, ground, 0, 220f);
                }
            }
        }
    }

    // Mount Doom's plume: rare violet flashes high in the ash above the cone
    private static void ashPlume(ClientWorld world, Vec3d camera, double seconds, double dt) {
        if (Float.isNaN(doomX)) findDoom();
        if (Float.isNaN(doomX) || doomX == Float.MAX_VALUE) return;
        double dist = Math.hypot(camera.x - doomX, camera.z - doomZ);
        // far more often while the mountain surges, high in the plume's spreading head
        float surge = AshFall.surge(seconds);
        if (dist > 20000 || RNG.nextDouble() >= 0.02 * (1 + 8 * surge) * dt) return;
        float ground = CloudWeatherMap.groundY((int) doomX, (int) doomZ);
        float x = doomX + (RNG.nextFloat() - 0.5f) * 400f, z = doomZ + (RNG.nextFloat() - 0.5f) * 400f;
        add(world, camera, seconds, x, 560f + RNG.nextFloat() * 300f, z, ground, 3, 160f);
    }

    // the centre of the pixels whose sky has the strongest plume
    private static void findDoom() {
        doomX = Float.MAX_VALUE;
        byte[] pixels = SkyProfiles.pixels;
        if (pixels == null) return;
        double sx = 0, sz = 0;
        int n = 0;
        for (int i = 0; i < pixels.length; i++) {
            var p = SkyProfiles.profile(pixels[i]);
            if (p == null || p.plume() < 0.9f) continue;
            sx += (i % SkyProfiles.width + 0.5) * SkyProfiles.BLOCKS_PER_PIXEL;
            sz += (i / SkyProfiles.width + 0.5) * SkyProfiles.BLOCKS_PER_PIXEL;
            n++;
        }
        if (n > 0) {
            doomX = (float) (sx / n);
            doomZ = (float) (sz / n);
        }
    }

    private static void add(ClientWorld world, Vec3d camera, double seconds, float x, float y, float z, float ground, int kind, float reach) {
        if (FLASHES.size() >= 12) return;
        int pulses = 1 + RNG.nextInt(kind == 1 ? 4 : 3);
        FLASHES.add(new Flash(x, y, z, ground, kind, RNG.nextFloat(), reach, seconds, 0.12 + 0.1 * pulses + RNG.nextDouble() * 0.15, pulses));
        // a strike to the ground near by lights the whole sky for a moment
        double dx = x - camera.x, dz = z - camera.z;
        if (kind == 1 && !soft && dx * dx + dz * dz < 1500.0 * 1500.0) world.setLightningTicksLeft(2);
        double hy = (kind == 1 ? (y + ground) * 0.5 : y) - camera.y;
        thunder(seconds, dx, hy, dz, kind == 0 ? 0.6f : kind == 3 ? 0.5f : 1f);
    }

    /** Queue the thunder of a flash (or a vanilla bolt) at this offset from the camera, in blocks. */
    public static void thunder(double seconds, double dx, double dy, double dz, float loudness) {
        double metres = Math.sqrt(dx * 20 * dx * 20 + dz * 20 * dz * 20 + dy * 6.8 * dy * 6.8);
        if (metres > AUDIBLE_M) return;
        double far = metres / AUDIBLE_M;
        float volume = (float) (Math.pow(1 - far, 1.5) * loudness);
        float pitch = (float) (0.55 + 0.45 * (1 - far) + RNG.nextDouble() * 0.1);
        double len = Math.max(1e-3, Math.sqrt(dx * dx + dy * dy + dz * dz));
        THUNDER.add(new Thunder(seconds + metres / SOUND_SPEED, volume, pitch, dx / len, dy / len, dz / len, metres < 1500));
    }

    /** True while the clouds are drawing (and so playing queued thunder) this last second. */
    public static boolean active() {
        return System.nanoTime() - lastUpdateNs < 1_000_000_000L;
    }

    /** Thunder for a vanilla bolt, delayed by its distance like the rest. */
    public static void vanillaBolt(double x, double y, double z) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.gameRenderer == null) return;
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        thunder(lastSeconds < 0 ? 0 : lastSeconds, x - cam.x, y - cam.y, z - cam.z, 1f);
    }

    private static void playArrived(double seconds) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.gameRenderer == null) return;
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        for (Iterator<Thunder> it = THUNDER.iterator(); it.hasNext(); ) {
            Thunder t = it.next();
            if (t.at > seconds && t.at - seconds < 120) continue;
            it.remove();
            if (t.at < seconds - 2) continue;
            // heard from the strike's direction, a few blocks off so it keeps its side
            double x = cam.x + t.dx * 6, y = cam.y + t.dy * 6, z = cam.z + t.dz * 6;
            play(client, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, t.volume, t.pitch, x, y, z);
            if (t.crack) play(client, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, t.volume * 0.8f, 0.6f + t.pitch * 0.4f, x, y, z);
        }
    }

    private static void play(MinecraftClient client, SoundEvent event, float volume, float pitch, double x, double y, double z) {
        if (volume <= 0.01f) return;
        client.getSoundManager().play(new PositionedSoundInstance(event, SoundCategory.WEATHER, volume, pitch, Random.create(), x, y, z));
    }

    public static void clear() {
        FLASHES.clear();
        THUNDER.clear();
        lastSeconds = -1;
    }

    private static float smooth(float e0, float e1, float x) {
        float t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }
}
