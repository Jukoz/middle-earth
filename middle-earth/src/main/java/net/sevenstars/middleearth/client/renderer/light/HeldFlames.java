package net.sevenstars.middleearth.client.renderer.light;

import java.util.ArrayList;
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
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> HeldLights.load(handler.getRegistryManager(), true));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            HeldLights.clear(true);
            FLAMES.clear();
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
        return Kind.of(HeldLights.data(true, stack));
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
        WORN.put(stack, new Seen(offsets, Util.getMeasuringTimeMs()));
    }

    private static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.isPaused()) {
            return;
        }
        FLAMES.removeIf(flame -> !flame.particle().isAlive());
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
        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living.isInvisible() || living.isSpectator()) {
                continue;
            }
            ItemStack head = living.getEquippedStack(EquipmentSlot.HEAD);
            Kind worn = Kind.of(HeldLights.wornData(true, head));
            if (worn != null) {
                kindleAll(client, head, WORN, living, worn, now);
            }
        }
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
        int live = 0;
        for (Flame flame : FLAMES) {
            if (flame.owner() == owner && flame.wick() == wick) {
                live++;
            }
        }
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
                FLAMES.add(new Flame(particle, owner, source, holder, wick, jitter, RISE * (candle ? 0.6 : 1), now, life * 50));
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
