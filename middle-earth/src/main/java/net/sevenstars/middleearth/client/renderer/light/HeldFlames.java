package net.sevenstars.middleearth.client.renderer.light;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Util;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.light.HeldLight;
import net.sevenstars.middleearth.light.HeldLights;
import net.sevenstars.middleearth.resources.datas.held_lights.HeldLightData;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Flame and smoke at the wicks of torches and candles carried in the off hand or worn. Flames are short-lived and
 * put back on their wick every frame, so they never trail behind a moving holder. */
@Environment(EnvType.CLIENT)
public final class HeldFlames {
    private static final float RAISED_ROT = 16;

    private record Kind(Vector3f grip, float thirdScale, Vector3f firstTranslate, float firstScale, List<Vector3f> flames,
                        ParticleEffect particle, float turn, int tint, boolean small) {
        static @Nullable Kind of(@Nullable HeldLightData data) {
            if (data == null || data.flames().isEmpty()) {
                return null;
            }
            HeldLightData.Flames flames = data.flames().get();
            HeldLightData.Display display = data.display();
            ParticleEffect particle = Registries.PARTICLE_TYPE.get(flames.particle()) instanceof SimpleParticleType simple
                ? simple : ParticleTypes.SMALL_FLAME;
            return new Kind(new Vector3f(data.grip()), display.thirdScale(), new Vector3f(0, display.firstY(), 0),
                display.firstScale(), flames.points(), particle, display.turn(), flames.tint().orElse(-1), flames.small());
        }

        Vector3f flame(Vector3f at, boolean firstPerson) {
            if (firstPerson) {
                Vector3f point = new Vector3f(at).sub(8, 8, 8).mul(firstScale);
                new Quaternionf().rotationY(turn * MathHelper.RADIANS_PER_DEGREE).transform(point);
                return point.add(firstTranslate).div(16);
            }
            Vector3f point = new Vector3f(at).sub(grip).mul(thirdScale);
            new Quaternionf().rotationXYZ(RAISED_ROT * MathHelper.RADIANS_PER_DEGREE, turn * MathHelper.RADIANS_PER_DEGREE, 0).transform(point);
            return point.div(16);
        }
    }

    private static final long FRESH_MS = 200;
    private static final int LIFE = 5, LIFE_SPREAD = 3;
    private static final double RISE = 0.025, JITTER = 0.004;
    private static final float CANDLE_PARTICLE_SCALE = 0.75F;
    private static final Random RANDOM = Random.create();
    private static final Object FIRST_PERSON = new Object();

    private static final List<Vector3f> firstPerson = new ArrayList<>();
    private static long firstPersonNoted;
    private static final Map<ItemStack, Seen> THIRD_PERSON = new WeakHashMap<>();
    private static final Map<ItemStack, Seen> WORN = new WeakHashMap<>();
    private static final List<Flame> FLAMES = new ArrayList<>();
    // live flames per owner and wick, kept in step with FLAMES so kindle needn't scan it
    private static final Map<Object, int[]> LIVE = new IdentityHashMap<>();
    private static ClientWorld flamesWorld;
    // Kind per data entry; the entries are fixed until the next join, so it is cleared then
    private static final Map<HeldLightData, Kind> KINDS = new IdentityHashMap<>();
    private static final Kind NO_KIND = new Kind(new Vector3f(), 0, new Vector3f(), 0, List.of(), ParticleTypes.SMALL_FLAME, 0, -1, false);
    private static final double WORN_RANGE = 48;
    private static long wornNoted = Long.MIN_VALUE / 2;

    public static boolean hasWornFlames(ItemStack stack) {
        HeldLightData data = HeldLights.wornData(true, stack);
        return data != null && data.flames().isPresent();
    }

    /** Wick offsets from the holder's render position, as last drawn. */
    private record Seen(List<Vec3d> offsets, long time) {
    }

    /** A live flame and the wick it is kept on. */
    private record Flame(Particle particle, Object owner, @Nullable Map<ItemStack, Seen> source, @Nullable Entity holder,
                         int wick, Vec3d jitter, double rise, long born, int lifeMs) {
    }

    private HeldFlames() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(HeldFlames::tick);
        WorldRenderEvents.END_EXTRACTION.register(HeldFlames::anchor);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            KINDS.clear();
            HeldLights.load(handler.getRegistryManager(), true);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            HeldLights.clear(true);
            FLAMES.clear();
            LIVE.clear();
            KINDS.clear();
        });
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (HeldLights.of(true, stack) instanceof HeldLight light && light.toggled()) {
                lines.add(Text.translatable(HeldLights.isOn(stack) ? "tooltip.middle-earth.held_light.lit"
                    : "tooltip.middle-earth.held_light.shaded").formatted(Formatting.GRAY));
                lines.add(Text.translatable(MinecraftClient.getInstance().isShiftPressed()
                    ? "tooltip.middle-earth.held_light.hint" : "tooltip.middle-earth.held_light.hold_shift")
                    .formatted(Formatting.DARK_GRAY));
            }
        });
    }

    private static @Nullable Kind kind(ItemStack stack) {
        if (!(HeldLights.active(true, stack) instanceof HeldLight.Glow glow) || !glow.flame()) {
            return null;
        }
        return cachedKind(HeldLights.data(true, stack));
    }

    private static @Nullable Kind cachedKind(@Nullable HeldLightData data) {
        if (data == null) {
            return null;
        }
        Kind kind = KINDS.get(data);
        if (kind == null) {
            kind = Kind.of(data);
            if (kind == null) {
                kind = NO_KIND;
            }
            KINDS.put(data, kind);
        }
        return kind == NO_KIND ? null : kind;
    }

    /** Flame tips from the hand matrix through the held model's display transform. */
    public static void noteFirstPerson(ItemStack stack, boolean leftHand, Matrix4f matrix) {
        Kind kind = kind(stack);
        if (kind != null) {
            firstPerson.clear();
            for (Vector3f flame : kind.flames()) {
                firstPerson.add(LampBeams.handView(matrix, kind.flame(flame, true)));
            }
            firstPersonNoted = Util.getMeasuringTimeMs();
        }
    }

    public static void noteThirdPerson(ItemStack stack, Matrix4f matrix, double x, double y, double z) {
        Kind kind = kind(stack);
        if (kind != null) {
            Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
            List<Vec3d> offsets = new ArrayList<>();
            for (Vector3f flame : kind.flames()) {
                Vector3f at = matrix.transformPosition(kind.flame(flame, false));
                offsets.add(camera.add(at.x - x, at.y - y, at.z - z));
            }
            THIRD_PERSON.put(stack, new Seen(offsets, Util.getMeasuringTimeMs()));
        }
    }

    public static void noteWorn(ItemStack stack, Matrix4f matrix, double x, double y, double z) {
        HeldLightData data = HeldLights.wornData(true, stack);
        if (data == null || data.flames().isEmpty()) {
            return;
        }
        Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
        List<Vec3d> offsets = new ArrayList<>();
        for (Vector3f wick : data.flames().get().points()) {
            Vector3f at = matrix.transformPosition(new Vector3f(wick).div(16));
            offsets.add(camera.add(at.x - x, at.y - y, at.z - z));
        }
        wornNoted = Util.getMeasuringTimeMs();
        WORN.put(stack, new Seen(offsets, wornNoted));
    }

    private static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.isPaused()) {
            return;
        }
        // a new world drops every particle without killing it, which would leave its flames counted for good
        if (world != flamesWorld) {
            flamesWorld = world;
            FLAMES.clear();
            LIVE.clear();
        }
        Iterator<Flame> flames = FLAMES.iterator();
        while (flames.hasNext()) {
            Flame flame = flames.next();
            if (!flame.particle().isAlive()) {
                flames.remove();
                uncount(flame);
            }
        }
        if (client.options.getParticles().getValue() == ParticlesMode.MINIMAL) {
            return;
        }
        long now = Util.getMeasuringTimeMs();
        for (AbstractClientPlayerEntity player : world.getPlayers()) {
            ItemStack stack = player.getOffHandStack();
            Kind kind = kind(stack);
            if (kind == null || player.isSpectator() || player.isInvisible()) {
                continue;
            }
            if (client.getCameraEntity() == player && client.options.getPerspective().isFirstPerson()) {
                if (now - firstPersonNoted <= FRESH_MS) {
                    for (int i = 0; i < firstPerson.size(); i++) {
                        kindle(client, FIRST_PERSON, null, null, i, kind, LampBeams.handToWorld(client, firstPerson.get(i), 1.0F), now);
                    }
                }
            } else {
                kindleAll(client, stack, THIRD_PERSON, player, kind, now);
            }
        }
        // worn lights are noted as they render, so with none drawn lately there is nothing to scan for
        if (now - wornNoted > FRESH_MS) {
            return;
        }
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        for (Entity entity : world.getOtherEntities(null, Box.of(camera, WORN_RANGE * 2, WORN_RANGE * 2, WORN_RANGE * 2),
                e -> e instanceof LivingEntity)) {
            LivingEntity living = (LivingEntity) entity;
            if (living.isInvisible() || living.isSpectator()) {
                continue;
            }
            ItemStack head = living.getEquippedStack(EquipmentSlot.HEAD);
            if (head.isEmpty()) {
                continue;
            }
            Kind worn = cachedKind(HeldLights.wornData(true, head));
            if (worn != null) {
                kindleAll(client, head, WORN, living, worn, now);
            }
        }
    }

    private static int live(Object owner, int wick) {
        int[] counts = LIVE.get(owner);
        return counts == null || wick >= counts.length ? 0 : counts[wick];
    }

    private static void count(Flame flame) {
        int[] counts = LIVE.get(flame.owner());
        if (counts == null || flame.wick() >= counts.length) {
            counts = counts == null ? new int[flame.wick() + 1] : Arrays.copyOf(counts, flame.wick() + 1);
            LIVE.put(flame.owner(), counts);
        }
        counts[flame.wick()]++;
    }

    private static void uncount(Flame flame) {
        int[] counts = LIVE.get(flame.owner());
        if (counts == null || flame.wick() >= counts.length) {
            return;
        }
        if (counts[flame.wick()] > 0) {
            counts[flame.wick()]--;
        }
        for (int c : counts) {
            if (c > 0) {
                return;
            }
        }
        // drop the owner so the map never pins a stack that has gone
        LIVE.remove(flame.owner());
    }

    private static void kindleAll(MinecraftClient client, ItemStack stack, Map<ItemStack, Seen> source, Entity holder, Kind kind, long now) {
        Seen seen = source.get(stack);
        if (seen == null || now - seen.time() > FRESH_MS) {
            return;
        }
        Vec3d base = holder.getEntityPos();
        for (int i = 0; i < seen.offsets().size(); i++) {
            kindle(client, stack, source, holder, i, kind, base.add(seen.offsets().get(i)), now);
        }
    }

    /** Keeps one or two short flames on a wick; overlapping sizes and a little jitter read as flicker. */
    private static void kindle(MinecraftClient client, Object owner, @Nullable Map<ItemStack, Seen> source, @Nullable Entity holder,
                               int wick, Kind kind, Vec3d at, long now) {
        int live = live(owner, wick);
        boolean candle = kind.small();
        if (live == 0 || (live < 2 && RANDOM.nextInt(2) == 0)) {
            Particle particle = client.particleManager.addParticle(kind.particle(), at.x, at.y, at.z, 0, 0, 0);
            if (particle != null) {
                int life = LIFE + RANDOM.nextInt(LIFE_SPREAD);
                particle.setVelocity(0, 0, 0);
                particle.setMaxAge(life);
                float size = 0.9F + RANDOM.nextFloat() * 0.2F;
                if (kind.tint() >= 0 && particle instanceof BillboardParticle tinted) {
                    int rgb = kind.tint();
                    tinted.setColor(((rgb >> 16) & 0xFF) / 255F, ((rgb >> 8) & 0xFF) / 255F, (rgb & 0xFF) / 255F);
                    size *= 0.6F;
                } else if (candle) {
                    size *= CANDLE_PARTICLE_SCALE;
                }
                particle.scale(size);
                double spread = JITTER * (candle ? 0.6 : 1);
                Vec3d jitter = new Vec3d((RANDOM.nextDouble() - 0.5) * 2 * spread, 0, (RANDOM.nextDouble() - 0.5) * 2 * spread);
                Flame flame = new Flame(particle, owner, source, holder, wick, jitter, RISE * (candle ? 0.6 : 1), now, life * 50);
                FLAMES.add(flame);
                count(flame);
            }
        }
        if (RANDOM.nextInt(12) == 0) {
            Particle smoke = client.particleManager.addParticle(ParticleTypes.SMOKE, at.x, at.y + 0.05, at.z, 0, 0.01, 0);
            if (smoke != null && candle) {
                smoke.scale(CANDLE_PARTICLE_SCALE);
            }
        }
    }

    /** Before particles are drawn: puts every flame back on its wick for this frame, or puts it out. */
    private static void anchor(WorldExtractionContext context) {
        if (FLAMES.isEmpty()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        float tickProgress = context.tickCounter().getTickProgress(true);
        long now = Util.getMeasuringTimeMs();
        Iterator<Flame> flames = FLAMES.iterator();
        while (flames.hasNext()) {
            Flame flame = flames.next();
            Vec3d at = flame.particle().isAlive() ? wick(client, flame, tickProgress, now) : null;
            if (at == null) {
                flame.particle().markDead();
                flames.remove();
                uncount(flame);
                continue;
            }
            float grown = Math.min(1, (now - flame.born()) / (float) flame.lifeMs());
            at = at.add(flame.jitter()).add(0, flame.rise() * grown, 0);
            Particle particle = flame.particle();
            particle.setPos(at.x, at.y, at.z);
            particle.lastX = at.x;
            particle.lastY = at.y;
            particle.lastZ = at.z;
        }
    }

    private static @Nullable Vec3d wick(MinecraftClient client, Flame flame, float tickProgress, long now) {
        if (flame.owner() == FIRST_PERSON) {
            if (now - firstPersonNoted > FRESH_MS || flame.wick() >= firstPerson.size()
                || !client.options.getPerspective().isFirstPerson()) {
                return null;
            }
            return LampBeams.handToWorld(client, firstPerson.get(flame.wick()), tickProgress);
        }
        Seen seen = flame.source() == null ? null : flame.source().get(flame.owner());
        Entity holder = flame.holder();
        if (seen == null || holder == null || holder.isRemoved() || now - seen.time() > FRESH_MS || flame.wick() >= seen.offsets().size()) {
            return null;
        }
        return holder.getLerpedPos(tickProgress).add(seen.offsets().get(flame.wick()));
    }
}
