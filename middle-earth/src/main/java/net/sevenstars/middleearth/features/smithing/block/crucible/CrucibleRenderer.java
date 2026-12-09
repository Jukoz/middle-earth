package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.block.BlockState;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.SpriteHolder;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.block.castingbench.CastingBenchRenderer;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the crucible's moving parts, in the model frame (pixels from the hearth block's corner, front to the south):
 * the lid on the crank-wound chain, the pot resting in the hearth (lifted with the lid to pour), the crank and its
 * drive chain, the load lying in the pot, the molten metal (its surface levelled in the tipped pot, the stream, the front filling the funnel and running
 * out its spout and along the runner, the mould filling cell by cell, the tail draining after) and the glow of a lit hearth.
 * Everything is worked out from the synced phase and its tick, so nothing is sent while the crucible moves.
 */
@Environment(EnvType.CLIENT)
public class CrucibleRenderer implements BlockEntityRenderer<CrucibleBlockEntity, CrucibleRenderer.State> {
    private static final float POTY = CrucibleSection.POTY, LIFT = CrucibleSection.LIFT, PIVY = CrucibleSection.PIVY, END = CrucibleSection.END,
        TOP = CrucibleSection.TOP, CRANK_Y = CrucibleSection.CRANK_Y, LID = CrucibleSection.LID;
    private static final float POT_FULL = 36;
    private static final int FULL_BRIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    private static final SpriteIdentifier MOLTEN = block(MiddleEarth.id("block/foundry_molten"));
    private static final SpriteIdentifier STREAM = block(MiddleEarth.id("block/crucible_pour_stream"));
    private static final SpriteIdentifier CHAIN = block(Identifier.ofVanilla("block/iron_chain"));
    private static final SpriteIdentifier ELVEN_CHAIN = block(MiddleEarth.id("block/elven_foundry_chain"));
    private static final SpriteIdentifier DWARVEN_CHAIN = block(MiddleEarth.id("block/dwarven_foundry_chain"));
    private static final SpriteIdentifier ORCISH_CHAIN = block(MiddleEarth.id("block/crude_chain"));
    private static final Map<CrucibleMould, Cells> CELLS = new EnumMap<>(CrucibleMould.class);
    // each Foundry's live glow texture, dropped once its block entity is gone
    private static final Map<CrucibleBlockEntity, FoundryGlow> GLOWS = new IdentityHashMap<>();
    // the funnel's flow columns: its bowl, the drain and spout (x 22..26), the fall off the lip; then the bench's
    // runner from under the spout's lip
    private static final int GROOVE = 6, SPOUT = 2;

    static {
        put(CrucibleMould.NUGGET, 5, "57586867565977785a558887545b989789866b64535ca8a7858a6c63b8b78b84c7c8b9b69b94838cb5ba939cbbb4c4cbb3bcc3cc",
            "5556595a77788586898aa7a8b5b6b9ba");
        put(CrucibleMould.INGOT, 5, "575868675659777866698887797698978986a8a79996a6a9", "");
        put(CrucibleMould.ROD, 2, "28273738484757586867777888879897a8a7b8b7c7c8d8d7", "");
        put(CrucibleMould.ARMOR_PLATE, 4, "484757584946686756594a45777866695a554b44888779766a65545b989789867a756b645ca7a899968a85747b636cb7b8a6a99a958b84737cc7c8b9b6a5aa9b94838cc9c6b5baaba4939ccac5bbb4a3acc4cbbc", "");
        put(CrucibleMould.LARGE_ROD, 2, "28273738484739365758494668675659777866698887797698978986a8a79996b8b7a6a9c7c8b9b6d8d7c9c6", "");
    }

    private final BlockRenderManager blocks;
    private final SpriteHolder sprites;
    private final ItemModelManager items;

    public CrucibleRenderer(BlockEntityRendererFactory.Context context) {
        this.blocks = context.renderManager();
        this.sprites = context.spriteHolder();
        this.items = context.itemModelManager();
    }

    private static SpriteIdentifier block(Identifier id) {
        return new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, id);
    }

    private record Cells(int first, int[][] order, boolean[][] drain) {}

    /** A 16 px square of a sprite, sampled by fraction across it. */
    private record Tex(Sprite sprite, float x, float y, float w, float h) {
        static Tex of(Sprite sprite) {
            return new Tex(sprite, 0, 0, 1, 1);
        }

        float u(float f) {
            return sprite.getFrameU(x + f * w);
        }

        float v(float f) {
            return sprite.getFrameV(y + f * h);
        }
    }

    private static void put(CrucibleMould mould, int first, String order, String drain) {
        int[][] cells = new int[order.length() / 2][];
        for (int i = 0; i < cells.length; i++) cells[i] = new int[]{hex(order, 2 * i), hex(order, 2 * i + 1)};
        boolean[][] drains = new boolean[16][16];
        for (int i = 0; i < drain.length(); i += 2) drains[hex(drain, i)][hex(drain, i + 1)] = true;
        CELLS.put(mould, new Cells(first, cells, drains));
    }

    private static int hex(String s, int i) {
        return Character.digit(s.charAt(i), 16);
    }

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        float lift, potLift, tilt, metal;
        boolean pot = true;
        int hoistLight;
        SmithingStyle style = SmithingStyle.STANDARD;
        CrucibleMould mould = CrucibleMould.INGOT;
        boolean cast;
        int nuggets = 9;
        // the pour's flow, in ticks since the stream began; below 0 when there is none
        float flow = -1;
        float stream;
        // molten cells: the funnel's (bit k for flow column k), the bench's by z * 16 + x from its corner
        long flueHot;
        final boolean[] benchHot = new boolean[256];
        @Nullable FoundryGlow glow;
        final List<ItemRenderState> load = new ArrayList<>(CrucibleBlockEntity.INPUTS);
        final int[] loadCount = new int[CrucibleBlockEntity.INPUTS];
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(CrucibleBlockEntity crucible, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(crucible, state, tickProgress, cameraPos, crumblingOverlay);
        World world = crucible.getWorld();
        BlockState block = crucible.getCachedState();
        if (world == null || !(block.getBlock() instanceof CrucibleBlock)) return;
        state.facing = block.get(CrucibleBlock.FACING);
        state.style = ((CrucibleBlock) block.getBlock()).style;
        state.hoistLight = WorldRenderer.getLightmapCoordinates(world, crucible.getPos().up());
        state.mould = crucible.mould();
        state.cast = !crucible.cast().isEmpty();
        int n = crucible.cast().getCount();
        if (crucible.phase() == CrucibleBlockEntity.Phase.POURING) n = Math.max(n, crucible.pourAmount() / 16);
        state.nuggets = n <= 0 ? 9 : Math.min(9, n);
        state.pot = crucible.hasPot();

        float t = crucible.phaseTick() + (crucible.busy() ? tickProgress : 0);
        state.flow = -1;
        state.metal = volume(crucible.storage());
        if (crucible.phase() == CrucibleBlockEntity.Phase.POURING) {
            float from = volume(crucible.pourFrom()), to = volume(crucible.pourFrom() - crucible.pourAmount());
            float poured = MathHelper.clamp((t - CrucibleBlockEntity.POUR_AT) / CrucibleBlockEntity.STREAM, 0, 1);
            state.metal = MathHelper.lerp(poured, from, to);
            if (t >= CrucibleBlockEntity.POUR_AT) state.flow = t - CrucibleBlockEntity.POUR_AT;
        }
        state.lift = crucible.lidUp(t);
        state.potLift = crucible.potUp(t);
        state.tilt = END * crucible.tip(t);
        state.stream = state.flow >= 0 && state.flow < CrucibleBlockEntity.STREAM ? 1 : 0;
        hotCells(state);

        // the glow, as the concept draws it for this heat and this moment of the pour
        GLOWS.entrySet().removeIf(e -> {
            boolean gone = e.getKey().isRemoved() || e.getKey().getWorld() != MinecraftClient.getInstance().world;
            if (gone) e.getValue().close();
            return gone;
        });
        boolean pouring = crucible.phase() == CrucibleBlockEntity.Phase.POURING;
        float streamHeat = state.flow < 0 ? 0 : state.flow < CrucibleBlockEntity.STREAM ? 1
            : (float) Math.exp(-(state.flow - CrucibleBlockEntity.STREAM) * 0.64F / 3);
        if (crucible.heat() <= 0 && state.flueHot == 0 && !state.cast && state.flow < 0) state.glow = null;
        else {
            state.glow = GLOWS.computeIfAbsent(crucible, c -> new FoundryGlow(state.style));
            state.glow.update(new FoundryGlow.Params(crucible.heat(), state.potLift, state.lift, crucible.tip(t), state.metal / POT_FULL,
                pouring ? frame(t) : 0, streamHeat, state.flueHot, state.benchHot.clone()));
        }

        List<ItemStack> load = crucible.inputs();
        while (state.load.size() < load.size()) state.load.add(new ItemRenderState());
        for (int i = 0; i < state.load.size(); i++) {
            if (i < load.size()) {
                items.clearAndUpdate(state.load.get(i), load.get(i), ItemDisplayContext.FIXED, world, null, i);
                state.loadCount[i] = load.get(i).getCount();
            } else {
                state.load.get(i).clear();
            }
        }
    }

    /** The pour's tick to the concept's frame (72 a pour): raised by 14, tipped from 16, back level by 60. */
    private static float frame(float t) {
        float[] at = {0, CrucibleBlockEntity.MOVE, CrucibleBlockEntity.TIP_AT, CrucibleBlockEntity.UNTIP_AT, CrucibleBlockEntity.BACK_AT,
            CrucibleBlockEntity.BACK_AT + CrucibleBlockEntity.MOVE};
        float[] f = {0, 14, 16, 52, 60, 72};
        for (int i = 1; i < at.length; i++) {
            if (t < at[i]) return f[i - 1] + (f[i] - f[i - 1]) * (t - at[i - 1]) / (at[i] - at[i - 1]);
        }
        return 72;
    }

    // the front runs a column a tick down the groove and runner, the shape fills in the order the metal reaches it
    // until the stream ends, then the tail drains the groove and runner (and a nugget mould's gates) a column a tick
    private static void hotCells(State state) {
        state.flueHot = 0;
        Arrays.fill(state.benchHot, false);
        Cells cells = CELLS.get(state.mould);
        int[][] order = state.mould == CrucibleMould.NUGGET && state.nuggets < 9 ? nuggetOrder(state.nuggets) : cells.order;
        int travel = GROOVE + cells.first - SPOUT;
        float flow = state.flow, stream = CrucibleBlockEntity.STREAM;
        boolean pouring = flow >= 0;
        int front = pouring ? (int) flow + 1 : 0, tail = pouring && flow >= stream ? (int) (flow - stream) + 1 : 0;
        int filled = state.cast ? order.length
            : pouring ? Math.round(order.length * MathHelper.clamp((flow - travel) / (stream - travel), 0, 1)) : 0;
        if (pouring) {
            for (int k = tail; k < Math.min(front, GROOVE); k++) state.flueHot |= 1L << k;
            for (int j = SPOUT + Math.max(0, tail - GROOVE); j < Math.min(SPOUT + front - GROOVE, cells.first); j++) {
                state.benchHot[7 * 16 + j] = state.benchHot[8 * 16 + j] = true;
            }
        }
        for (int i = 0; i < filled; i++) {
            int u = order[i][0], v = order[i][1];
            boolean drained = cells.drain[u][v] && (!pouring || tail >= travel + u - cells.first + (v == 7 || v == 8 ? 0 : 2));
            if (!drained) state.benchHot[v * 16 + u] = true;
        }
    }

    // the nugget mould's cells for fewer than nine nuggets: its gates, and the first n cavities the metal reaches
    private static final int[][][] NUGGET_ORDERS = new int[9][][];

    private static int[][] nuggetOrder(int n) {
        if (NUGGET_ORDERS[n] != null) return NUGGET_ORDERS[n];
        Cells cells = CELLS.get(CrucibleMould.NUGGET);
        java.util.List<Integer> reached = new java.util.ArrayList<>();
        java.util.List<int[]> keep = new java.util.ArrayList<>();
        for (int[] c : cells.order) {
            if (!cells.drain[c[0]][c[1]]) {
                int cavity = (c[0] - 5) / 3 + 3 * ((c[1] - 3) / 4);
                if (!reached.contains(cavity)) reached.add(cavity);
                if (reached.indexOf(cavity) >= n) continue;
            }
            keep.add(c);
        }
        return NUGGET_ORDERS[n] = keep.toArray(new int[0][]);
    }

    // pixels of metal (cross-section area) the pot shows for an amount: a little shows any metal, full at 16 ingots
    private static float volume(int amount) {
        return amount <= 0 ? 0 : 6 + (POT_FULL - 6) * Math.min(1F, amount / (16F * 144));
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        matrices.push();
        matrices.translate(0.5, 0, 0.5);
        matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(CrucibleBlock.yRotation(state.facing)));
        matrices.translate(-0.5, 0, -0.5);
        matrices.scale(1 / 16F, 1 / 16F, 1 / 16F);

        float d = LIFT * state.lift, dp = LIFT * state.potLift, y0 = POTY + dp;
        RenderLayer cutout = RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
        RenderLayer molten = RenderLayers.beaconBeam(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, false);
        // the glow is laid over the stone unlit, as light of its own: full strength in the dark
        // (in a later batch: it writes no depth, so the pot and lid drawn after it would cover it)
        @Nullable RenderLayer glow = state.glow == null ? null : RenderLayers.beaconBeam(state.glow.id, true);
        Tex metal = Tex.of(sprites.getSprite(MOLTEN));
        // the Elven chain is slim silver on 2 px planes, the Orcish crude iron on 5 px, the Dwarven bronze and the
        // standard vanilla iron on 3 px
        Sprite chain = sprites.getSprite(switch (state.style) {
            case ELVEN -> ELVEN_CHAIN;
            case DWARVEN -> DWARVEN_CHAIN;
            case ORCISH -> ORCISH_CHAIN;
            default -> CHAIN;
        });
        float cw = state.style == SmithingStyle.ELVEN ? 2 : state.style == SmithingStyle.ORCISH ? 5 : 3;

        // the pot on its pins (it tips about them), with the load inside
        matrices.push();
        matrices.translate(0, dp, 0);
        pivot(matrices, 8, POTY + PIVY, 8, state.tilt);
        if (state.pot) piece(matrices, queue, CruciblePieceBlock.Piece.POT, state.style, state.hoistLight);
        if (state.metal == 0 && state.pot) drawLoad(state, matrices, queue);
        if (state.stream > 0) {
            queue.submitCustom(matrices, molten, (entry, buffer) -> box(buffer, entry, metal, 11, POTY + 12, 7, 13.3F, POTY + 12.3F, 9, FULL_BRIGHT));
        }
        if (glow != null && state.pot) queue.getBatchingQueue(1).submitCustom(matrices, glow, (entry, buffer) -> potGlow(buffer, entry));
        matrices.pop();

        matrices.push();
        matrices.translate(0, d, 0);
        piece(matrices, queue, CruciblePieceBlock.Piece.LID, state.style, state.hoistLight);
        if (glow != null) queue.getBatchingQueue(1).submitCustom(matrices, glow, (entry, buffer) -> lidGlow(buffer, entry));
        matrices.pop();

        if (state.metal > 0) drawSurface(state, matrices, queue, molten, metal, y0);
        if (state.stream > 0) drawStream(state, matrices, queue, molten, metal, y0);
        drawFlow(state, matrices, queue, molten, metal);

        // the lift chain from the lid's truss up to the drum, its links travelling with the lid
        float bottom = LID + 9 + d, top = TOP + 2 - (d < LIFT / 2 ? 2 : 3);
        queue.submitCustom(matrices, cutout, (entry, buffer) -> {
            chain(buffer, entry, chain, cw, 8, 8, bottom, top, bottom, state.hoistLight);
            drum(buffer, entry, chain, cw, d, state.hoistLight);
        });

        // crank, gears and the drive chain between them: three turns over the full lift
        float turn = -d / LIFT * 1080;
        matrices.push();
        matrices.translate(0, CRANK_Y - 8, 0);
        pivot(matrices, 8, 8, 17.5F, turn);
        gear(matrices, queue, state);
        piece(matrices, queue, CruciblePieceBlock.Piece.CRANK, state.style, state.hoistLight);
        matrices.pop();
        matrices.push();
        matrices.translate(0, TOP + 2 - 8, 0);
        pivot(matrices, 8, 8, 17.5F, turn);
        gear(matrices, queue, state);
        matrices.pop();
        float slide = turn / 360 * 22;
        queue.submitCustom(matrices, cutout, (entry, buffer) -> {
            chain(buffer, entry, chain, cw, 4, 17.5F, CRANK_Y, TOP + 2, CRANK_Y + slide, state.hoistLight);
            chain(buffer, entry, chain, cw, 12, 17.5F, CRANK_Y, TOP + 2, CRANK_Y - slide, state.hoistLight);
        });

        if (glow != null) {
            queue.getBatchingQueue(1).submitCustom(matrices, glow, (entry, buffer) -> hearthGlow(buffer, entry));
            // the funnel's rim and the spout's walls warm beside the metal
            queue.getBatchingQueue(1).submitCustom(matrices, glow, (entry, buffer) -> {
                top(buffer, entry, FoundryGlow.FLUE, 16, 4, 24, 12, 16.015F, 0, 4, 8, 12);
                top(buffer, entry, FoundryGlow.FLUE, 24, 6, 26, 10, 13.015F, 8, 6, 10, 10);
            });
        }
        matrices.pop();
    }

    // --- the glow, each face showing its tile of the Foundry's glow texture as the concept maps it ---

    private static void hearthGlow(VertexConsumer buffer, MatrixStack.Entry entry) {
        top(buffer, entry, FoundryGlow.COAL, 2, 2, 14, 14, 3.01F, 2, 2, 14, 14);
        alongZ(buffer, entry, FoundryGlow.WALL, 2.01F, 2, 14, 3, 16, 14, 0, 2, 13);
        alongZ(buffer, entry, FoundryGlow.WALL, 13.99F, 2, 14, 3, 16, 2, 0, 14, 13);
        alongX(buffer, entry, FoundryGlow.WALL, 2.01F, 2, 14, 3, 16, 2, 0, 14, 13);
        alongX(buffer, entry, FoundryGlow.WALL, 13.99F, 2, 14, 3, 16, 14, 0, 2, 13);
        top(buffer, entry, FoundryGlow.RIM, 0, 0, 2, 16, 16.01F, 0, 0, 2, 16);
        top(buffer, entry, FoundryGlow.RIM, 14, 0, 16, 16, 16.01F, 14, 0, 16, 16);
        top(buffer, entry, FoundryGlow.RIM, 2, 0, 14, 2, 16.01F, 2, 0, 14, 2);
        top(buffer, entry, FoundryGlow.RIM, 2, 14, 14, 16, 16.01F, 2, 14, 14, 16);
        // the outer walls' top row, and the fire behind the door's slots
        alongZ(buffer, entry, FoundryGlow.OUTER, -0.01F, 0, 16, 15, 16, 0, 0, 16, 1);
        alongZ(buffer, entry, FoundryGlow.OUTER, 16.01F, 0, 16, 15, 16, 0, 0, 16, 1);
        alongX(buffer, entry, FoundryGlow.OUTER, -0.01F, 0, 16, 15, 16, 0, 0, 16, 1);
        alongX(buffer, entry, FoundryGlow.OUTER, 16.01F, 0, 16, 15, 16, 0, 0, 16, 1);
        alongX(buffer, entry, FoundryGlow.DOOR, 16.01F, 2, 14, 1, 12, 2, 4, 14, 15);
        top(buffer, entry, FoundryGlow.BENCH, 24, 0, 40, 16, 11.015F, 0, 0, 16, 16);
    }

    private static void lidGlow(VertexConsumer buffer, MatrixStack.Entry entry) {
        top(buffer, entry, FoundryGlow.LID_BOT, 1, 2, 15, 14, LID - 0.01F, 1, 14, 15, 2);
        float y0 = LID, y1 = LID + 3;
        alongX(buffer, entry, FoundryGlow.LID_N, 1.99F, 1, 15, y0, y1, 15, 13, 1, 16);
        alongX(buffer, entry, FoundryGlow.LID_S, 14.01F, 1, 15, y0, y1, 1, 13, 15, 16);
        alongZ(buffer, entry, FoundryGlow.LID_E, 15.01F, 2, 14, y0, y1, 14, 13, 2, 16);
        alongZ(buffer, entry, FoundryGlow.LID_W, 0.99F, 2, 14, y0, y1, 2, 13, 14, 16);
    }

    // every pot face, its glow stretched over it as the concept does: across the whole tile, rows by height
    private static void potGlow(VertexConsumer buffer, MatrixStack.Entry entry) {
        potFaces(buffer, entry, POTY);
    }

    /** The pot's glow faces with its foot at {@code potY} px, each showing its FoundryGlow tile; the Refinery draws its pot with these too. */
    public static void potFaces(VertexConsumer buffer, MatrixStack.Entry entry, float potY) {
        potFaces(buffer, entry, potY, false);
    }

    /** As potFaces; aligned puts one glow texel on each pot pixel across the sides, for a pot seen up close out of the Foundry. */
    public static void potFaces(VertexConsumer buffer, MatrixStack.Entry entry, float potY, boolean aligned) {
        for (float[] f : FoundryGlowTables.POT_FACES) {
            float x0 = f[1], y0 = f[2] + potY, z0 = f[3], x1 = f[4], y1 = f[5] + potY, z1 = f[6];
            float vt = 16 - f[5], vb = 16 - f[2], o = 0.01F;
            switch ((int) f[0]) {
                case 0 -> top(buffer, entry, FoundryGlow.POT_DOWN, x0, z0, x1, z1, y0 - o, 0, 16, 16, 15);
                case 1 -> top(buffer, entry, FoundryGlow.POT_UP, x0, z0, x1, z1, y1 + o, x0, z0, x1, z1);
                case 2 -> alongX(buffer, entry, FoundryGlow.POT_N, z0 - o, x0, x1, y0, y1, aligned ? 16 - x0 : 16, vt, aligned ? 16 - x1 : 0, vb);
                case 3 -> alongX(buffer, entry, FoundryGlow.POT_S, z1 + o, x0, x1, y0, y1, aligned ? x0 : 0, vt, aligned ? x1 : 16, vb);
                case 4 -> alongZ(buffer, entry, FoundryGlow.POT_W, x0 - o, z0, z1, y0, y1, aligned ? z0 : 0, vt, aligned ? z1 : 16, vb);
                default -> alongZ(buffer, entry, FoundryGlow.POT_E, x1 + o, z0, z1, y0, y1, aligned ? 16 - z0 : 16, vt, aligned ? 16 - z1 : 0, vb);
            }
        }
    }

    // a level face over x0..x1, z0..z1 with the tile's texel (ua, va) at its (x0, z0) corner and (ub, vb) at (x1, z1)
    private static void top(VertexConsumer buffer, MatrixStack.Entry entry, int tile, float x0, float z0, float x1, float z1, float y,
                            float ua, float va, float ub, float vb) {
        glowQuad(buffer, entry, tile, x0, y, z0, ua, va, x1, y, z0, ub, va, x1, y, z1, ub, vb, x0, y, z1, ua, vb);
    }

    // an upright face at z across x0..x1: texel u ua at x0 and ub at x1, v vt at its top and vb at its foot
    private static void alongX(VertexConsumer buffer, MatrixStack.Entry entry, int tile, float z, float x0, float x1, float y0, float y1,
                               float ua, float vt, float ub, float vb) {
        glowQuad(buffer, entry, tile, x0, y1, z, ua, vt, x1, y1, z, ub, vt, x1, y0, z, ub, vb, x0, y0, z, ua, vb);
    }

    // an upright face at x across z0..z1: texel u ua at z0 and ub at z1, v vt at its top and vb at its foot
    private static void alongZ(VertexConsumer buffer, MatrixStack.Entry entry, int tile, float x, float z0, float z1, float y0, float y1,
                               float ua, float vt, float ub, float vb) {
        glowQuad(buffer, entry, tile, x, y1, z0, ua, vt, x, y1, z1, ub, vt, x, y0, z1, ub, vb, x, y0, z0, ua, vb);
    }

    // drawn from both sides, so no face needs its winding right
    private static void glowQuad(VertexConsumer buffer, MatrixStack.Entry entry, int tile, float... p) {
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                int k = (side == 0 ? i : 3 - i) * 5;
                vertex(buffer, entry, p[k], p[k + 1], p[k + 2], FoundryGlow.u(tile, p[k + 3]), FoundryGlow.v(tile, p[k + 4]), FULL_BRIGHT,
                    0xFFFFFFFF, 0, 1, 0);
            }
        }
    }

    /** A gear, a hair proud of the axle face its back sits on so the two don't z-fight as it turns. */
    private void gear(MatrixStack matrices, OrderedRenderCommandQueue queue, State state) {
        matrices.push();
        matrices.translate(0, 0, 0.03F);
        piece(matrices, queue, CruciblePieceBlock.Piece.GEAR, state.style, state.hoistLight);
        matrices.pop();
    }

    private void piece(MatrixStack matrices, OrderedRenderCommandQueue queue, CruciblePieceBlock.Piece piece, SmithingStyle style,
                       int light) {
        BlockState state = SmithingBlocks.FOUNDRY_PIECE.getDefaultState().with(CruciblePieceBlock.PIECE, piece)
            .with(CruciblePieceBlock.STYLE, style);
        matrices.push();
        matrices.scale(16, 16, 16);
        // not entityCutout: that buffer is fixed and drawn at the end of the frame, over the glow submitted after it
        queue.submitBlockStateModel(matrices, RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE), blocks.getModel(state),
            1F, 1F, 1F, light, OverlayTexture.DEFAULT_UV, 0);
        matrices.pop();
    }

    private static void pivot(MatrixStack matrices, float x, float y, float z, float degrees) {
        matrices.translate(x, y, z);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
        matrices.translate(-x, -y, -z);
    }

    /**
     * The load piled flat in the pot's middle at a campfire's item size: each slot a layer, and one more per 16 items
     * up to four, the first slot at the bottom. Each layer is turned and nudged up to half a pixel off centre, so a full
     * pot (16 layers half a pixel apart) fills it to about the rim.
     */
    private void drawLoad(State state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        int layer = 0;
        for (int i = 0; i < state.load.size(); i++) {
            ItemRenderState item = state.load.get(i);
            if (item.isEmpty()) continue;
            for (int k = Math.min(4, 1 + state.loadCount[i] / 16); k > 0; k--, layer++) {
                matrices.push();
                matrices.translate(8 + ((layer * 37) % 11 / 10F - 0.5F), POTY + 4.3F + layer * 0.5F, 8 + ((layer * 53) % 7 / 6F - 0.5F));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(layer * 137.5F));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
                matrices.scale(6, 6, 6);
                item.render(matrices, queue, state.hoistLight, OverlayTexture.DEFAULT_UV, 0);
                matrices.pop();
            }
        }
    }

    // the pot's inner section (x 5..11, y 4..12 above its foot) turned about its pins; the metal's surface is level
    private void drawSurface(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, RenderLayer layer, Tex sprite, float y0) {
        float a = state.tilt * MathHelper.RADIANS_PER_DEGREE, cx = 8, cy = y0 + PIVY;
        float[][] inner = {{5, 4}, {11, 4}, {11, 12}, {5, 12}};
        for (float[] p : inner) {
            float x = p[0] - cx, y = p[1] + y0 - cy;
            p[0] = cx + x * MathHelper.cos(a) - y * MathHelper.sin(a);
            p[1] = cy + x * MathHelper.sin(a) + y * MathHelper.cos(a);
        }
        float rim = Math.min(inner[2][1], inner[3][1]);
        float lo = Float.MAX_VALUE;
        for (float[] p : inner) lo = Math.min(lo, p[1]);
        // the level holding the metal: what is above the rim has poured out
        float v = Math.min(state.metal, area(clip(inner, rim)));
        float hi = rim;
        for (int k = 0; k < 24; k++) {
            float m = (lo + hi) / 2;
            if (area(clip(inner, m)) < v) lo = m;
            else hi = m;
        }
        float level = lo;
        float x0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE;
        for (float[] p : clip(inner, level)) {
            if (Math.abs(p[1] - level) < 1e-3F) {
                x0 = Math.min(x0, p[0]);
                x1 = Math.max(x1, p[0]);
            }
        }
        if (x1 <= x0) return;
        float l = x0, r = x1;
        queue.submitCustom(matrices, layer, (entry, buffer) -> flat(buffer, entry, sprite, l, level, 5, r, 11, true, FULL_BRIGHT, 0xFFFFFFFF));
    }

    private static List<float[]> clip(float[][] poly, float level) {
        List<float[]> out = new ArrayList<>(6);
        for (int i = 0; i < poly.length; i++) {
            float[] p = poly[i], q = poly[(i + 1) % poly.length];
            if (p[1] <= level) out.add(p);
            if ((p[1] <= level) != (q[1] <= level)) {
                float t = (level - p[1]) / (q[1] - p[1]);
                out.add(new float[]{p[0] + t * (q[0] - p[0]), level});
            }
        }
        return out;
    }

    private static float area(List<float[]> poly) {
        float sum = 0;
        for (int i = 0; i < poly.size(); i++) {
            float[] p = poly.get(i), q = poly.get((i + 1) % poly.size());
            sum += p[0] * q[1] - q[0] * p[1];
        }
        return Math.abs(sum) / 2;
    }

    /**
     * The metal as the tongs pour draws it: a short tongue over the lip, one straight fall into the funnel's bowl (plumb
     * once the lip is over it) and a splash where it lands.
     */
    private void drawStream(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, RenderLayer layer, Tex sprite, float y0) {
        float a = state.tilt * MathHelper.RADIANS_PER_DEGREE, x = 13 - 8, y = 12 - PIVY;
        float lipX = 8 + x * MathHelper.cos(a) - y * MathHelper.sin(a), lipY = y0 + PIVY + x * MathHelper.sin(a) + y * MathHelper.cos(a);
        float land = 16.02F, footX = Math.max(17.5F, lipX);
        if (lipY - land < 0.3F) return;
        Sprite stream = sprites.getSprite(STREAM);
        float[] s = {lipX, lipY, 8, footX, land, 8, 1, 0, 1};
        float time = Math.max(0, state.flow);
        queue.submitCustom(matrices, layer, (entry, buffer) -> CastingBenchRenderer.stream(buffer, entry, stream, s, time));
    }

    // a quad drawn from both sides
    private static void both(VertexConsumer buffer, MatrixStack.Entry entry, float[][] q) {
        both(buffer, entry, q, 0xFFFFFFFF, 0xFFFFFFFF);
    }

    // a quad drawn from both sides, its first two corners coloured ca and its last two cb
    private static void both(VertexConsumer buffer, MatrixStack.Entry entry, float[][] q, int ca, int cb) {
        for (int i = 0; i < 4; i++) vertex(buffer, entry, q[i][0], q[i][1], q[i][2], q[i][3], q[i][4], FULL_BRIGHT, i < 2 ? ca : cb, 0, 1, 0);
        for (int i = 3; i >= 0; i--) vertex(buffer, entry, q[i][0], q[i][1], q[i][2], q[i][3], q[i][4], FULL_BRIGHT, i < 2 ? ca : cb, 0, 1, 0);
    }

    // the molten cells: the funnel's pool, down its drain and spout, off the lip, then along the runner and into the shape
    private void drawFlow(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, RenderLayer layer, Tex sprite) {
        long flue = state.flueHot;
        boolean[] bench = state.benchHot.clone();
        if (flue != 0) {
            queue.submitCustom(matrices, layer, (entry, buffer) -> {
                // the pool lies flat in the painted bowl, a strip a row; the tunnel shows only at its exit hole
                if ((flue & 1) != 0) {
                    for (int z = 5; z < 11; z++) {
                        int w = z == 5 || z == 10 ? 2 : 3;
                        flat(buffer, entry, sprite, 20 - w, 16.02F, z, 20 + w, z + 1, true, FULL_BRIGHT, 0xFFFFFFFF);
                    }
                }
                if ((flue & 0b110) != 0) box(buffer, entry, sprite, 24, 13, 7, 24.02F, 15, 9, FULL_BRIGHT);
                for (int k = 3; k < GROOVE - 1; k++) {
                    if ((flue >> k & 1) != 0) flat(buffer, entry, sprite, 21 + k, 13.02F, 7, 22 + k, 9, true, FULL_BRIGHT, 0xFFFFFFFF);
                }
                if ((flue >> GROOVE - 1 & 1) != 0) box(buffer, entry, sprite, 26, 11.02F, 7, 27, 13.02F, 9, FULL_BRIGHT);
            });
        }
        queue.submitCustom(matrices, layer, (entry, buffer) -> {
            for (int i = 0; i < bench.length; i++) {
                if (bench[i]) flat(buffer, entry, sprite, 24 + i % 16, 11.02F, i / 16, 25 + i % 16, i / 16 + 1, true, FULL_BRIGHT, 0xFFFFFFFF);
            }
        });
    }

    // --- quads; molten and glow faces take one sprite texel per model pixel, by position ---

    private static void flat(VertexConsumer buffer, MatrixStack.Entry entry, Tex sprite, float x0, float y, float z0, float x1, float z1,
                             boolean upward, int light, int color) {
        float u0 = sprite.u(frac(x0)), u1 = sprite.u(frac(x0) + Math.min(1, (x1 - x0) / 16));
        float v0 = sprite.v(frac(z0)), v1 = sprite.v(frac(z0) + Math.min(1, (z1 - z0) / 16));
        float ny = upward ? 1 : -1;
        if (upward) {
            vertex(buffer, entry, x0, y, z0, u0, v0, light, color, 0, ny, 0);
            vertex(buffer, entry, x0, y, z1, u0, v1, light, color, 0, ny, 0);
            vertex(buffer, entry, x1, y, z1, u1, v1, light, color, 0, ny, 0);
            vertex(buffer, entry, x1, y, z0, u1, v0, light, color, 0, ny, 0);
        } else {
            vertex(buffer, entry, x0, y, z0, u0, v0, light, color, 0, ny, 0);
            vertex(buffer, entry, x1, y, z0, u1, v0, light, color, 0, ny, 0);
            vertex(buffer, entry, x1, y, z1, u1, v1, light, color, 0, ny, 0);
            vertex(buffer, entry, x0, y, z1, u0, v1, light, color, 0, ny, 0);
        }
    }

    // an upright face from (x0, y0, z0) to (x1, y1, z1), drawn from both sides
    private static void wall(VertexConsumer buffer, MatrixStack.Entry entry, Tex sprite, float x0, float y0, float z0, float x1, float y1,
                             float z1, float nx, float ny, float nz, int color) {
        float u0 = sprite.u(0), u1 = sprite.u(Math.min(1, (float) Math.hypot(x1 - x0, z1 - z0) / 16));
        float v0 = sprite.v(1 - (y1 - y0) / 16), v1 = sprite.v(1);
        vertex(buffer, entry, x0, y0, z0, u0, v1, FULL_BRIGHT, color, nx, ny, nz);
        vertex(buffer, entry, x1, y0, z1, u1, v1, FULL_BRIGHT, color, nx, ny, nz);
        vertex(buffer, entry, x1, y1, z1, u1, v0, FULL_BRIGHT, color, nx, ny, nz);
        vertex(buffer, entry, x0, y1, z0, u0, v0, FULL_BRIGHT, color, nx, ny, nz);
        vertex(buffer, entry, x0, y1, z0, u0, v0, FULL_BRIGHT, color, -nx, -ny, -nz);
        vertex(buffer, entry, x1, y1, z1, u1, v0, FULL_BRIGHT, color, -nx, -ny, -nz);
        vertex(buffer, entry, x1, y0, z1, u1, v1, FULL_BRIGHT, color, -nx, -ny, -nz);
        vertex(buffer, entry, x0, y0, z0, u0, v1, FULL_BRIGHT, color, -nx, -ny, -nz);
    }

    private static void box(VertexConsumer buffer, MatrixStack.Entry entry, Tex sprite, float x0, float y0, float z0, float x1, float y1,
                            float z1, int light) {
        flat(buffer, entry, sprite, x0, y1, z0, x1, z1, true, light, 0xFFFFFFFF);
        flat(buffer, entry, sprite, x0, y0, z0, x1, z1, false, light, 0xFFFFFFFF);
        wall(buffer, entry, sprite, x0, y0, z1, x1, y1, z1, 0, 0, 1, 0xFFFFFFFF);
        wall(buffer, entry, sprite, x1, y0, z0, x0, y1, z0, 0, 0, -1, 0xFFFFFFFF);
        wall(buffer, entry, sprite, x1, y0, z1, x1, y1, z0, 1, 0, 0, 0xFFFFFFFF);
        wall(buffer, entry, sprite, x0, y0, z0, x0, y1, z1, -1, 0, 0, 0xFFFFFFFF);
    }

    private static float frac(float px) {
        return (px % 16 + 16) % 16 / 16;
    }

    /**
     * A chain hanging from y0 to y1 as the vanilla chain block draws it: two cw px planes crossed at 45 degrees, its
     * links placed from {@code anchor} so they move with whatever it is fixed to. Wraps the texture in 16 px lengths.
     */
    private static void chain(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, float cw, float x, float z, float y0, float y1,
                              float anchor, int light) {
        float c = cw / 2 * MathHelper.SQUARE_ROOT_OF_TWO / 2;
        float y = y0;
        while (y < y1 - 1e-4F) {
            float into = ((y - anchor) % 16 + 16) % 16;
            if (16 - into < 0.01F) into = 0; // a link edge a hair away: rounding would stall y here
            float h = Math.min(y1 - y, 16 - into);
            float vb = 1 - into / 16, vt = vb - h / 16;
            float yt = y + h;
            for (int plane = 0; plane < 2; plane++) {
                float dx = c, dz = plane == 0 ? -c : c;
                float uA = sprite.getFrameU(plane * cw / 16F), uB = sprite.getFrameU((plane * cw + cw) / 16F);
                float nx = -dz, nz = dx;
                vertex(buffer, entry, x - dx, y, z - dz, uA, sprite.getFrameV(vb), light, 0xFFFFFFFF, nx, 0, nz);
                vertex(buffer, entry, x + dx, y, z + dz, uB, sprite.getFrameV(vb), light, 0xFFFFFFFF, nx, 0, nz);
                vertex(buffer, entry, x + dx, yt, z + dz, uB, sprite.getFrameV(vt), light, 0xFFFFFFFF, nx, 0, nz);
                vertex(buffer, entry, x - dx, yt, z - dz, uA, sprite.getFrameV(vt), light, 0xFFFFFFFF, nx, 0, nz);
            }
            y = yt;
        }
    }

    /**
     * The chain wound on the drum: a band round the core that widens from the middle out and thickens a pixel half way
     * up, its links running round with the crank. Each cw px band shows both link planes, the edge-on one 0.2 px out (any
     * closer and they flicker), over a solid core in the links' metal, shaded, so the far side doesn't show through.
     */
    private static void drum(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, float cw, float d, int light) {
        float r = d < LIFT / 2 ? 2 : 3, cy = TOP + 2;
        int wd = 3 + Math.round(3 * d / LIFT);
        float z0 = 8 - wd / 2, turn = d / LIFT * 48;
        // the four sides in turn round the drum: start corner, direction along the circumference, outward normal
        float[][] sides = {{8 - r, cy + r, 1, 0, 0, 1}, {8 + r, cy + r, 0, -1, 1, 0}, {8 + r, cy - r, -1, 0, 0, -1}, {8 - r, cy - r, 0, 1, -1, 0}};
        for (int k = 0; k < 4; k++) {
            float[] f = sides[k];
            for (float z = z0; z < z0 + wd - 1e-4F; z += cw) {
                float w = Math.min(cw, z0 + wd - z);
                for (int plane = 0; plane < 2; plane++) {
                    float out = plane * 0.2F, s = 0;
                    while (s < 2 * r - 1e-4F) {
                        float into = ((k * 2 * r + s + turn) % 16 + 16) % 16;
                        if (16 - into < 0.01F) into = 0;
                        float h = Math.min(2 * r - s, 16 - into);
                        float xa = f[0] + f[2] * s + f[4] * out, ya = f[1] + f[3] * s + f[5] * out;
                        float xb = xa + f[2] * h, yb = ya + f[3] * h;
                        float ua = sprite.getFrameU(plane * cw / 16F), ub = sprite.getFrameU((plane * cw + w) / 16F);
                        float va = sprite.getFrameV(into / 16), vb = sprite.getFrameV((into + h) / 16);
                        vertex(buffer, entry, xa, ya, z, ua, va, light, 0xFFFFFFFF, f[4], f[5], 0);
                        vertex(buffer, entry, xa, ya, z + w, ub, va, light, 0xFFFFFFFF, f[4], f[5], 0);
                        vertex(buffer, entry, xb, yb, z + w, ub, vb, light, 0xFFFFFFFF, f[4], f[5], 0);
                        vertex(buffer, entry, xb, yb, z, ua, vb, light, 0xFFFFFFFF, f[4], f[5], 0);
                        s += h;
                    }
                }
            }
        }
        // the core: one opaque texel of the links (every chain sheet has one at 1,1), shaded as the inner turns
        float rc = r - 0.3F, cu = sprite.getFrameU(1.5F / 16), cv = sprite.getFrameV(1.5F / 16);
        int shade = 0xFF5A5A5A;
        for (float[] f : sides) {
            float xa = 8 + (f[0] - 8) / r * rc, ya = cy + (f[1] - cy) / r * rc;
            float xb = xa + f[2] * 2 * rc, yb = ya + f[3] * 2 * rc;
            vertex(buffer, entry, xa, ya, z0, cu, cv, light, shade, f[4], f[5], 0);
            vertex(buffer, entry, xa, ya, z0 + wd, cu, cv, light, shade, f[4], f[5], 0);
            vertex(buffer, entry, xb, yb, z0 + wd, cu, cv, light, shade, f[4], f[5], 0);
            vertex(buffer, entry, xb, yb, z0, cu, cv, light, shade, f[4], f[5], 0);
        }
        // the ends: links in cross-section round the core
        float into = (turn % 16 + 16) % 16, h = Math.min(2 * r, 16 - into);
        float u1 = sprite.getFrameU(2 * r / 16), va = sprite.getFrameV(into / 16), vb = sprite.getFrameV((into + h) / 16);
        for (float z : new float[]{z0, z0 + wd}) {
            float nz = z == z0 ? -1 : 1;
            vertex(buffer, entry, 8 - r, cy - r, z, sprite.getMinU(), vb, light, 0xFFFFFFFF, 0, 0, nz);
            vertex(buffer, entry, 8 + r, cy - r, z, u1, vb, light, 0xFFFFFFFF, 0, 0, nz);
            vertex(buffer, entry, 8 + r, cy + r, z, u1, va, light, 0xFFFFFFFF, 0, 0, nz);
            vertex(buffer, entry, 8 - r, cy + r, z, sprite.getMinU(), va, light, 0xFFFFFFFF, 0, 0, nz);
        }
    }

    private static void vertex(VertexConsumer buffer, MatrixStack.Entry entry, float x, float y, float z, float u, float v, int light,
                               int color, float nx, float ny, float nz) {
        buffer.vertex(entry, x, y, z).color(color).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 96;
    }
}
