package net.sevenstars.middleearth.features.smithing.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.client.renderer.handheld.TongsPieceModelRenderer;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AbstractShapingAnvilBlock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlockEntity;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilEntityRenderer;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.item.items.rings.SetDownPieceEntity;
import net.sevenstars.middleearth.client.renderer.handheld.SetDownPieceRenderer;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Heat rising off hot metal, by tooltip band: Warm and Hot nothing, Very Hot wisps of smoke, Searing Hot the odd orange
 * spark, Blazing Hot steady yellow sparks (3 to 5 a second by 100), pale yellow past 100. The same rates and colours
 * drive the pixel particles inside an item's inventory square (HeatItemModel) and the pixel-sized world particles
 * spawned here, client side, from hot pieces lying about, on anvils, in item frames and in hand. Each one starts on a
 * random pixel of the piece, where it is drawn, and always rises straight up.
 */
@Environment(EnvType.CLIENT)
public final class HeatParticles {
    public static final float SMOKE_MAX = 0.35F, SPARK_MAX = 5F;
    public static final int SMOKE_COLOR = 0x96928C;
    private static final int SEARING = 0xFF8C1E, BLAZING = 0xFFD23C, WHITE_HOT = 0xFFF0A0;
    private static final double RANGE = 48;
    private static final int SCAN_EVERY = 4, ANVIL_SCAN_EVERY = 20;
    private static final List<Source> SOURCES = new ArrayList<>();
    private static final List<ShapingAnvilBlockEntity> ANVILS = new ArrayList<>();
    private static int ticks;
    @Nullable
    private static ClientWorld lastWorld;
    // one item pixel, in blocks, as each place draws the item: on an anvil (0.75), set down / dropped / framed (0.5),
    // in hand (tongs' first person 0.5, third person 0.6)
    private static final float PX = 1F / 16, ON_ANVIL = 0.75F * PX, LAID = 0.5F * PX, OWN_HAND = 0.5F * PX, HELD = 0.6F * PX;

    private HeatParticles() {}

    public static float smokeRate(int heat) {
        return heat >= 40 && heat < 60 ? SMOKE_MAX : 0F;
    }

    public static float sparkRate(int heat) {
        return heat < 60 ? 0F : heat < 80 ? 1F : MathHelper.lerp(MathHelper.clamp((heat - 80) / 20F, 0F, 1F), 3F, SPARK_MAX);
    }

    /** Spark colour by band: orange when Searing Hot, yellow when Blazing Hot, pale yellow past 100. */
    public static int sparkColor(int heat) {
        return heat < 80 ? SEARING : heat < 100 ? BLAZING : WHITE_HOT;
    }

    public static void register() {
        ClientTickEvents.END_WORLD_TICK.register(HeatParticles::tick);
    }

    /**
     * Hot pieces are found every few ticks (anvils less often still) and kept in a short list that emits every tick,
     * so the rates stay smooth while the entity and chunk scans run rarely.
     */
    private static void tick(ClientWorld world) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            forget();
            return;
        }
        if (client.isPaused()) return;
        if (world != lastWorld) {
            forget();
            lastWorld = world;
        }
        if (ticks % ANVIL_SCAN_EVERY == 0) findAnvils(world, client);
        if (ticks % SCAN_EVERY == 0) findSources(world, client);
        ticks++;
        Random random = world.random;
        for (Source source : SOURCES) {
            if (!source.gone().getAsBoolean()) emit(world, random, source.stack().get(), source.where(), source.pixel());
        }
    }

    private static void forget() {
        SOURCES.clear();
        ANVILS.clear();
        lastWorld = null;
        ticks = 0;
    }

    private static boolean carrier(Entity entity) {
        return entity instanceof SetDownPieceEntity || entity instanceof ItemEntity || entity instanceof ItemFrameEntity || entity instanceof PlayerEntity;
    }

    private static void findSources(ClientWorld world, MinecraftClient client) {
        SOURCES.clear();
        Vec3d eye = client.player.getEyePos();
        for (Entity entity : world.getOtherEntities(null, Box.of(eye, RANGE * 2, RANGE * 2, RANGE * 2), HeatParticles::carrier)) {
            if (entity.squaredDistanceTo(eye) > RANGE * RANGE) continue;
            if (entity instanceof SetDownPieceEntity piece) {
                add(piece::isRemoved, piece::getPiece, r -> setDownAt(client, piece, r), LAID);
            } else if (entity instanceof ItemEntity item) {
                add(item::isRemoved, item::getStack, r -> item.getEntityPos().add(spread(r, 0.2), 0.15 + r.nextDouble() * 0.2, spread(r, 0.2)), LAID);
            } else if (entity instanceof ItemFrameEntity frame) {
                add(frame::isRemoved, frame::getHeldItemStack, r -> inFrame(frame, r), LAID);
            } else if (entity instanceof PlayerEntity player && !TongsPose.gripping(player)) {
                boolean mine = player == client.player && client.options.getPerspective().isFirstPerson();
                for (Hand hand : Hand.values()) {
                    add(player::isRemoved, () -> player.getStackInHand(hand),
                        r -> handAt(client, player, hand, player.getStackInHand(hand), r), mine ? OWN_HAND : HELD);
                }
            }
        }
        for (ShapingAnvilBlockEntity anvil : ANVILS) {
            if (!anvil.isRemoved()) add(anvil::isRemoved, () -> anvil.getStack(0), r -> onAnvil(client, anvil, r), ON_ANVIL);
        }
    }

    private static void add(BooleanSupplier gone, Supplier<ItemStack> stack, Function<Random, Vec3d> where, float pixel) {
        if (heat(stack.get()) > 0) SOURCES.add(new Source(gone, stack, where, pixel));
    }

    /** Anvils within a few chunks. */
    private static void findAnvils(ClientWorld world, MinecraftClient client) {
        ANVILS.clear();
        ChunkPos centre = client.player.getChunkPos();
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                WorldChunk chunk = (WorldChunk) world.getChunkManager().getChunk(centre.x + cx, centre.z + cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ShapingAnvilBlockEntity anvil) ANVILS.add(anvil);
                }
            }
        }
    }

    private record Source(BooleanSupplier gone, Supplier<ItemStack> stack, Function<Random, Vec3d> where, float pixel) {
    }

    private static double spread(Random random, double width) {
        return (random.nextDouble() - 0.5) * width;
    }

    /** A random pixel of the stack as drawn in this context, in the space its render state draws into. */
    private static Vector3f pixel(MinecraftClient client, ItemStack stack, ItemDisplayContext context, Random random) {
        ItemRenderState state = new ItemRenderState();
        client.getItemModelManager().clearAndUpdate(state, stack, context, client.world, null, 0);
        return TongsGrip.randomPoint(state, random);
    }

    /** As SetDownPieceRenderer lays it: flat, face up, turned by the entity's yaw. */
    private static Vec3d setDownAt(MinecraftClient client, SetDownPieceEntity piece, Random random) {
        ItemRenderState state = new ItemRenderState();
        client.getItemModelManager().clearAndUpdate(state, piece.getPiece(), ItemDisplayContext.GROUND, client.world, null, 0);
        Vector3f at = SetDownPieceRenderer.laid(piece.getYaw(), state).transformPosition(TongsGrip.randomPoint(state, random));
        return piece.getEntityPos().add(at.x, at.y, at.z);
    }

    /** As ShapingAnvilEntityRenderer lays it (the bottom piece of a cold stack). */
    private static Vec3d onAnvil(MinecraftClient client, ShapingAnvilBlockEntity anvil, Random random) {
        ItemStack stack = anvil.getStack(0);
        Vector3f at = pixel(client, stack, ItemDisplayContext.FIXED, random);
        Matrix4f gripped = ShapingAnvilEntityRenderer.grippedPiece(anvil.getPos());
        if (gripped != null) {
            gripped.transformPosition(at);
        } else {
            MatrixStack matrices = new MatrixStack();
            ShapingAnvilEntityRenderer.placePiece(matrices, anvil.getCachedState().get(AbstractShapingAnvilBlock.FACING), stack.getItem() instanceof BlockItem);
            matrices.peek().getPositionMatrix().transformPosition(at);
        }
        return Vec3d.of(anvil.getPos()).add(at.x, at.y, at.z);
    }

    /** Anywhere on the frame's face, half a block across. */
    private static Vec3d inFrame(ItemFrameEntity frame, Random random) {
        Direction facing = frame.getHorizontalFacing();
        double a = spread(random, 0.4), b = spread(random, 0.4);
        Vec3d on = switch (facing.getAxis()) {
            case X -> new Vec3d(0, a, b);
            case Z -> new Vec3d(a, b, 0);
            case Y -> new Vec3d(a, 0, b);
        };
        return frame.getEntityPos().add(on);
    }

    /**
     * Where a hand's hot item shows: in your own first person on the piece as drawn on screen (vanilla's item origin,
     * the tongs pose and the display transforms, ignoring bob and swing), otherwise around the hip.
     */
    private static Vec3d handAt(MinecraftClient client, PlayerEntity player, Hand hand, ItemStack stack, Random random) {
        Arm arm = TongsPose.arm(player, hand);
        boolean right = arm == Arm.RIGHT;
        if (player == client.player && client.options.getPerspective().isFirstPerson()) {
            ItemRenderState state = new ItemRenderState();
            client.getItemModelManager().clearAndUpdate(state, stack,
                right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, client.world, player, 0);
            MatrixStack matrices = new MatrixStack();
            matrices.translate(right ? TongsPose.ITEM_X : -TongsPose.ITEM_X, TongsPose.ITEM_Y, TongsPose.ITEM_Z);
            boolean tongs = RefineryTongsItem.isTongs(stack);
            TongsPose.State pose = TongsPose.of(player, 1F);
            if (pose != null && pose.arm() == arm && tongs) TongsPose.firstPerson(matrices, pose, TongsGrip.transform(state, !right));
            Vector3f at;
            TongsPieceModelRenderer.Piece piece = tongs ? TongsPieceModelRenderer.of(stack) : null;
            if (piece != null) {
                matrices.peek().getPositionMatrix().mul(TongsGrip.transform(state, !right));
                at = piece.inTongs(TongsGrip.randomPoint(piece.state(), random));
            } else {
                at = TongsGrip.randomPoint(state, random);
            }
            matrices.peek().getPositionMatrix().transformPosition(at);
            return TongsPose.inWorld(client.gameRenderer.getCamera(), at);
        }
        float yaw = player.getYaw() * MathHelper.RADIANS_PER_DEGREE;
        Vec3d side = new Vec3d(-MathHelper.cos(yaw), 0, -MathHelper.sin(yaw)).multiply(right ? 1 : -1);
        Vec3d forward = new Vec3d(-MathHelper.sin(yaw), 0, MathHelper.cos(yaw));
        return player.getEntityPos().add(side.multiply(0.38)).add(forward.multiply(0.25)).add(spread(random, 0.15), 0.75 + spread(random, 0.1), spread(random, 0.15));
    }

    private static int heat(ItemStack stack) {
        return RefineryTongsItem.temperature(RefineryTongsItem.isTongs(stack) ? RefineryTongsItem.held(stack) : stack);
    }

    /** pixel is one pixel of the item where it is drawn, in blocks: the particles' size. */
    private static void emit(ClientWorld world, Random random, ItemStack stack, Function<Random, Vec3d> where, float pixel) {
        int heat = heat(stack);
        if (heat <= 0) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (random.nextFloat() < smokeRate(heat) / 20F) {
            Vec3d at = where.apply(random);
            client.particleManager.addParticle(ParticleTypeRegistryME.HEAT_SMOKE, at.x, at.y, at.z, pixel, 0, 0);
        }
        if (random.nextFloat() < sparkRate(heat) / 20F) {
            Vec3d at = where.apply(random);
            Particle spark = client.particleManager.addParticle(ParticleTypeRegistryME.HEAT_SPARK, at.x, at.y, at.z, pixel, 0, 0);
            if (spark instanceof BillboardParticle billboard) {
                int c = sparkColor(heat);
                billboard.setColor((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
            }
        }
    }

    /** One pixel of an item, as a particle, rising straight up and fading: sparks quick and self-lit, smoke slow. */
    public static class Pixel extends BillboardParticle {
        private final boolean spark;

        Pixel(ClientWorld world, double x, double y, double z, SpriteProvider sprites, boolean spark, float pixel) {
            super(world, x, y, z, sprites.getFirst());
            this.spark = spark;
            this.collidesWithWorld = false;
            this.gravityStrength = 0F;
            this.velocityMultiplier = spark ? 0.93F : 0.98F;
            this.velocityX = 0;
            this.velocityZ = 0;
            // rises a few of its own pixels a tick for sparks, a fraction of one for smoke
            this.velocityY = (spark ? 0.6 + random.nextDouble() * 0.5 : 0.2 + random.nextDouble() * 0.12) * pixel;
            this.maxAge = spark ? 12 + random.nextInt(14) : 28 + random.nextInt(16);
            this.scale = pixel / 2;
            if (!spark) {
                setColor((SMOKE_COLOR >> 16 & 255) / 255F, (SMOKE_COLOR >> 8 & 255) / 255F, (SMOKE_COLOR & 255) / 255F);
                setAlpha(0.5F);
            }
        }

        @Override
        public void tick() {
            super.tick();
            float left = 1F - age / (float) maxAge;
            setAlpha(spark ? left : 0.5F * left);
        }

        @Override
        protected RenderType getRenderType() {
            return RenderType.PARTICLE_ATLAS_TRANSLUCENT;
        }

        @Override
        protected int getBrightness(float tint) {
            return spark ? 0xF000F0 : super.getBrightness(tint);
        }
    }

    public record Factory(SpriteProvider sprites, boolean spark) implements ParticleFactory<SimpleParticleType> {
        @Override
        public @Nullable Particle createParticle(SimpleParticleType type, ClientWorld world, double x, double y, double z,
                                                 double vx, double vy, double vz, Random random) {
            return new Pixel(world, x, y, z, sprites, spark, vx > 0 ? (float) vx : 1F / 16);
        }
    }
}
