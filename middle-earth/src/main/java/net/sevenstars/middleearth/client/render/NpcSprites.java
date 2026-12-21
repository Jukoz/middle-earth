package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.ProjectionMatrix2;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.renderer.NpcEntityRenderState;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Baked NPC sprites. Each distinct outfit (skin, clothes, hair, armour, held items) is drawn once,
 * offscreen, from 8 facings in 3 walk frames, into one shared sheet. A far NPC is then a single camera-facing card
 * showing the picture for its facing and step, lit by its own light level, so capes, crests and hair look as they
 * should while costing one quad; every card uses the same sheet, so a crowd batches into one draw.
 * <p>
 * Baking happens at the start of a frame, before the world is drawn (the command queue is empty then), one outfit a
 * frame. Outfits not seen for a while give their place up to new ones (least recently used). Until an outfit is baked
 * the NPC draws as usual.
 */
@Environment(EnvType.CLIENT)
public final class NpcSprites {
    public static final Identifier ATLAS_ID = Identifier.of("middle-earth", "me_npc_sprites");
    private static final int CELL_W = 24, CELL_H = 48, DIRS = 8, FRAMES = 3;
    private static final int SLOT_W = CELL_W * DIRS, SLOT_H = CELL_H * FRAMES;
    private static final int COLS = 10, ROWS = 28;
    private static final int ATLAS_W = SLOT_W * COLS, ATLAS_H = SLOT_H * ROWS;
    private static final int MIPS = 4;
    // pixels per block in a sprite; 48 px cells hold 2.25 blocks so hats and crests fit
    private static final float PPB = CELL_H / 2.25f;
    private static final float FOOT = 2f;
    // set false if cards turn the wrong way (facing mirrored)
    private static final boolean CLOCKWISE = true;

    private static final Long2IntLinkedOpenHashMap SLOTS = new Long2IntLinkedOpenHashMap();
    private static final Long2IntLinkedOpenHashMap PENDING = new Long2IntLinkedOpenHashMap();
    private static final boolean[] USED = new boolean[COLS * ROWS];

    private static GpuTexture atlas, scratch, scratchDepth;
    private static GpuTextureView scratchView, scratchDepthView;
    private static ProjectionMatrix2 projection;
    private static boolean failed;
    private static boolean baking;
    private static int baked;

    private NpcSprites() {
    }

    public static boolean enabled() {
        return !failed && MeOptions.NPC_SPRITES.getValue();
    }

    public static boolean baking() {
        return baking;
    }

    public static int bakedCount() {
        return SLOTS.size();
    }

    public static int bakesTotal() {
        return baked;
    }

    public static void request(long key, int entityId) {
        if (PENDING.size() < 64 && !PENDING.containsKey(key)) PENDING.put(key, entityId);
    }

    /** True and drawn when this outfit is baked; false means draw the NPC as usual (a bake has been asked for). */
    public static boolean draw(NpcEntityRenderState state, long key, int entityId, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        if (!enabled() || camera.pos == null) return false;
        if (!SLOTS.containsKey(key)) {
            request(key, entityId);
            return false;
        }
        int slot = SLOTS.getAndMoveToLast(key);
        double vx = camera.pos.x - state.x, vz = camera.pos.z - state.z;
        float toCamera = (float) Math.toDegrees(Math.atan2(-vx, vz));
        float rel = MathHelper.wrapDegrees(state.bodyYaw - toCamera);
        int dir = Math.floorMod(Math.round((CLOCKWISE ? rel : -rel) / 45f), DIRS);
        int frame = state.limbSwingAmplitude < 0.15f ? 0 : (MathHelper.cos(state.limbSwingAnimationProgress * 0.6662f) >= 0 ? 1 : 2);

        int sx = (slot % COLS) * SLOT_W + dir * CELL_W, sy = (slot / COLS) * SLOT_H + frame * CELL_H;
        float u0 = sx / (float) ATLAS_W, u1 = (sx + CELL_W) / (float) ATLAS_W;
        // rendered images sit upright in GL rows: the top of a picture is its highest row
        float vTop = (sy + CELL_H) / (float) ATLAS_H, vBottom = sy / (float) ATLAS_H;
        float scale = state.baseScale;
        float w = CELL_W / PPB * scale, h = CELL_H / PPB * scale, y0 = -FOOT / PPB * scale;
        int light = state.light;

        matrices.push();
        matrices.multiply(new Quaternionf().rotateY((float) Math.atan2(vx, vz)));
        RenderLayer layer = RenderLayers.entityCutoutNoCull(ATLAS_ID);
        queue.submitCustom(matrices, layer, (entry, vc) -> {
            vc.vertex(entry, -w / 2, y0, 0).color(-1).texture(u0, vBottom).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
            vc.vertex(entry, w / 2, y0, 0).color(-1).texture(u1, vBottom).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
            vc.vertex(entry, w / 2, y0 + h, 0).color(-1).texture(u1, vTop).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
            vc.vertex(entry, -w / 2, y0 + h, 0).color(-1).texture(u0, vTop).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
        });
        matrices.pop();
        return true;
    }

    /** Start of a frame, before the world: bakes at most one waiting outfit. */
    public static void frame() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            if (!SLOTS.isEmpty()) clear();
            return;
        }
        if (PENDING.isEmpty() || !enabled()) return;
        long key = PENDING.firstLongKey();
        int entityId = PENDING.removeFirstInt();
        if (SLOTS.containsKey(key)) return;
        Entity entity = client.world.getEntityById(entityId);
        if (!(entity instanceof NpcEntity) || entity.isRemoved()) return;
        try {
            if (atlas == null) setup();
            int slot = freeSlot();
            bake(client, entity, slot);
            SLOTS.put(key, slot);
            USED[slot] = true;
            baked++;
        } catch (Throwable t) {
            failed = true;
            org.slf4j.LoggerFactory.getLogger("middle-earth/npc-sprites").error("NPC sprites turned off after a bake failed", t);
        }
    }

    private static int freeSlot() {
        for (int i = 0; i < USED.length; i++) if (!USED[i]) return i;
        int slot = SLOTS.removeFirstInt();
        USED[slot] = false;
        return slot;
    }

    private static void setup() {
        GpuDevice device = RenderSystem.getDevice();
        atlas = device.createTexture(() -> "ME NPC sprites", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_RENDER_ATTACHMENT,
                TextureFormat.RGBA8, ATLAS_W, ATLAS_H, 1, MIPS);
        scratch = device.createTexture(() -> "ME NPC sprite bake", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_TEXTURE_BINDING,
                TextureFormat.RGBA8, CELL_W, CELL_H, 1, 1);
        scratchDepth = device.createTexture(() -> "ME NPC sprite bake depth", GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.DEPTH32, CELL_W, CELL_H, 1, 1);
        scratchView = device.createTextureView(scratch);
        scratchDepthView = device.createTextureView(scratchDepth);
        projection = new ProjectionMatrix2("ME NPC sprites", -1000f, 1000f, true);
        device.createCommandEncoder().clearColorTexture(atlas, 0);
        GpuTextureView view = device.createTextureView(atlas);
        AbstractTexture texture = new AbstractTexture() {
            {
                glTexture = atlas;
                glTextureView = view;
                sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.NEAREST, true);
            }
        };
        MinecraftClient.getInstance().getTextureManager().registerTexture(ATLAS_ID, texture);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void bake(MinecraftClient client, Entity entity, int slot) {
        EntityRenderer renderer = client.getEntityRenderDispatcher().getRenderer(entity);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        GpuTextureView oldColor = RenderSystem.outputColorTextureOverride, oldDepth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.backupProjectionMatrix();
        baking = true;
        try {
            EntityRenderState state = renderer.getAndUpdateRenderState(entity, 1f);
            ((EntityLodHolder) state).middleearth$setLod(EntityLod.FULL);
            state.displayName = null;
            state.outlineColor = EntityRenderState.NO_OUTLINE;
            state.light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
            state.shadowRadius = 0;
            state.shadowPieces.clear();
            LivingEntityRenderState living = (LivingEntityRenderState) state;
            living.pitch = 0;
            living.relativeHeadYaw = 0;
            living.deathTime = 0;
            living.hurt = false;
            if (state instanceof NpcEntityRenderState npc) {
                npc.LOD = 0;
                npc.talk = NpcEntity.Talk.NONE;
            }
            CameraRenderState camera = new CameraRenderState();
            camera.orientation = new Quaternionf().rotateY((float) Math.PI);
            RenderSystem.setProjectionMatrix(projection.set(CELL_W, CELL_H), ProjectionType.ORTHOGRAPHIC);
            RenderSystem.outputColorTextureOverride = scratchView;
            RenderSystem.outputDepthTextureOverride = scratchDepthView;
            client.gameRenderer.getDiffuseLighting().setShaderLights(DiffuseLighting.Type.ENTITY_IN_UI);
            int baseX = (slot % COLS) * SLOT_W, baseY = (slot / COLS) * SLOT_H;
            for (int frame = 0; frame < FRAMES; frame++) {
                living.limbSwingAmplitude = frame == 0 ? 0 : 0.8f;
                living.limbSwingAnimationProgress = frame == 2 ? (float) (Math.PI / 0.6662) : 0;
                for (int dir = 0; dir < DIRS; dir++) {
                    living.bodyYaw = 180f + dir * 45f;
                    encoder.clearColorAndDepthTextures(scratch, 0, scratchDepth, 1.0);
                    MatrixStack matrices = new MatrixStack();
                    matrices.translate(CELL_W / 2f, CELL_H - FOOT, 0);
                    matrices.scale(PPB, PPB, -PPB);
                    matrices.multiply(new Quaternionf().rotateZ((float) Math.PI));
                    client.getEntityRenderDispatcher().render(state, camera, 0, 0, 0, matrices, client.gameRenderer.getEntityRenderDispatcher().getQueue());
                    client.gameRenderer.getEntityRenderDispatcher().render();
                    encoder.copyTextureToTexture(scratch, atlas, 0, baseX + dir * CELL_W, baseY + frame * CELL_H, 0, 0, CELL_W, CELL_H);
                }
            }
        } finally {
            baking = false;
            RenderSystem.outputColorTextureOverride = oldColor;
            RenderSystem.outputDepthTextureOverride = oldDepth;
            RenderSystem.restoreProjectionMatrix();
        }
        // smaller copies of the sheet so far cards don't shimmer
        GlStateManager._bindTexture(((GlTexture) atlas).getGlId());
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        GlStateManager._bindTexture(0);
    }

    private static void clear() {
        SLOTS.clear();
        PENDING.clear();
        java.util.Arrays.fill(USED, false);
    }
}
