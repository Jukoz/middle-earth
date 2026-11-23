package net.sevenstars.middleearth.client.renderer.refinery;

import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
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
import net.minecraft.item.Items;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryCrucible;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlockEntity;
import net.sevenstars.middleearth.block.special.refinery.RefineryLayout;
import net.sevenstars.middleearth.block.special.refinery.RefineryMelt;
import net.sevenstars.middleearth.block.special.refinery.RefineryTheme;
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlockEntityRenderState;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsModel;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import org.jetbrains.annotations.Nullable;

/**
 * Draws the moving pieces of a formed refinery from its Hearth; the rest of the model is ordinary block models on the
 * part blocks. Pieces come from assets/middle-earth/refinery/{theme}.json (cubes in pixels around their pivot, with the
 * pivot's x/y/z rotation) and lit like any block entity; molten metal uses the concept render's animated molten texture, opaque and unshaded. The pour follows the concept render: the
 * lever pulls down, the pot tips, metal runs down the chute while slag nuggets roll off the spout into the basin. The
 * bellows is ME's own bellows model, pumped like a placed one.
 */
@Environment(EnvType.CLIENT)
public class RefineryRenderer implements BlockEntityRenderer<RefineryHearthBlockEntity, RefineryRenderer.State> {
    private static final Map<RefineryTheme, Optional<Model>> MODELS = new EnumMap<>(RefineryTheme.class);
    private static final int FULL_BRIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    private static final float POT_X = 28, POT_Y = 16;
    private static final Vec3d BELLOWS = new Vec3d(40, 0, 56);
    // where each loaded item lies on the pot's top (model px, with its turn in degrees): four metals, then two catalysts
    private static final float[][] PILE = {{22, 26.15F, 22, 20}, {26, 26.45F, 26, 110}, {26, 26.75F, 22, 65}, {22, 27.05F, 26, 160},
        {24, 27.4F, 24, 35}, {24.5F, 27.7F, 23.5F, 125}};
    // where quenched nuggets lie on the basin floor around the landing point (dx, dz in px, turn in degrees)
    private static final int BASIN_SHOWN = 8;
    private static final float[][] BASIN_SPOTS = {{0, 0, 10}, {2.5F, 1.5F, 80}, {-2.5F, 1, 150}, {1, -2.5F, 210},
        {-1.5F, -2, 290}, {3.5F, -1, 40}, {-3.5F, -1.5F, 120}, {0.5F, 3, 260}};
    private static final SpriteIdentifier LAVA = new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE,
        MiddleEarth.id("block/refinery/molten"));
    private static final SpriteIdentifier WATER = new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE,
        Identifier.ofVanilla("block/water_still"));

    private final BellowsModel bellows;
    private final SpriteHolder sprites;
    private final ItemModelManager items;
    private @Nullable ItemStack nugget;

    public RefineryRenderer(BlockEntityRendererFactory.Context context) {
        this.bellows = new BellowsModel(context.getLayerModelPart(EntityModelLayersME.BELLOWS));
        this.sprites = context.spriteHolder();
        this.items = context.itemModelManager();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(RefineryHearthBlockEntity hearth, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(hearth, state, tickProgress, cameraPos, crumblingOverlay);
        state.model = null;
        World world = hearth.getWorld();
        BlockState block = hearth.getCachedState();
        if (world == null || !(block.getBlock() instanceof RefineryHearthBlock) || !block.get(RefineryHearthBlock.FORMED)) {
            return;
        }
        Model model = model(block.get(RefineryHearthBlock.THEME));
        if (model == null) {
            return;
        }
        state.model = model;
        state.front = block.get(RefineryHearthBlock.FACING);
        BlockPos pos = hearth.getPos();
        float now = world.getTime() + tickProgress;

        float pumped = now - hearth.pumpAt();
        state.bellows.animationProgress = pumped >= 0 && pumped <= RefineryHearthBlockEntity.PUMP_TICKS
            ? Math.min(pumped, RefineryHearthBlockEntity.PUMP_TICKS - pumped) / RefineryHearthBlockEntity.PUMP_TICKS : 0;
        state.bellows.pumping = state.bellows.animationProgress > 0;
        state.bellows.lightmapCoordinates = light(world, pos, state.front, BELLOWS.x, 4, BELLOWS.z);

        float poured = now - hearth.pourAt();
        float tilt = RefineryHearthBlockEntity.tilt(poured);
        state.potTilt = -tilt * RefineryHearthBlockEntity.POT_TILT * MathHelper.DEGREES_PER_RADIAN;
        state.pourPull = -tilt * 90;
        state.stream = RefineryHearthBlockEntity.streaming(poured);
        state.glow = !hearth.mould().isEmpty() || (hearth.pouring() && poured >= RefineryHearthBlockEntity.STREAM_START + 8);
        // molten metal shows while a melt runs and through its last pour
        RefineryMelt melt = hearth.melt();
        state.melting = melt != null || poured >= 0 && poured < RefineryHearthBlockEntity.POUR_TICKS;

        // the mould shows what it holds, else what the melt or the load will make
        RefineryCrucible crucible = hearth.contents();
        if (!hearth.mould().isEmpty()) {
            state.ingotMould = !hearth.mould().isOf(ToolItemsME.RING);
        } else if (melt != null) {
            state.ingotMould = melt.mode != RefineryCrucible.Mode.RING;
        } else {
            state.ingotMould = !crucible.ringMould();
        }
        state.pileCount = 0;
        for (int i = 0; i < RefineryCrucible.SIZE && !state.melting; i++) {
            ItemStack stack = crucible.getStack(i);
            if (!stack.isEmpty()) {
                items.clearAndUpdate(state.pile[state.pileCount], stack, ItemDisplayContext.FIXED, world, null, i);
                state.pileSpot[state.pileCount++] = i;
            }
        }

        state.ripple = 0;
        state.nuggets.clear();
        float slagged = now - hearth.slagAt();
        for (int k = 0; k < hearth.slagCount(); k++) {
            float age = slagged - RefineryHearthBlockEntity.slagStart(k);
            float since = age - RefineryHearthBlockEntity.NUGGET_SPLASH;
            if (since >= 0 && since < 12) {
                // the surface heaves and settles after a nugget drops in
                state.ripple += 0.35F * MathHelper.sin(since * 1.3F) * (1 - since / 12);
            }
            if (age >= 0 && age < RefineryHearthBlockEntity.NUGGET_LIFE) {
                Vec3d at = RefineryHearthBlockEntity.nuggetAt(age);
                state.nuggets.add(new float[]{(float) at.x, (float) at.y, (float) at.z, k * 2.1F + age * 0.1F});
            }
        }
        if (!state.nuggets.isEmpty()) {
            items.clearAndUpdate(state.nugget, nugget(hearth.slagItem()), ItemDisplayContext.GROUND, world, null, 0);
        }

        // the basin's quenched nuggets lie on its floor, a few of each kind; those still falling are drawn above
        state.basinCount = 0;
        int landed = 0;
        for (int k = 0; k < hearth.slagCount(); k++) {
            if (slagged - RefineryHearthBlockEntity.slagStart(k) < RefineryHearthBlockEntity.NUGGET_LIFE) {
                landed--;
            }
        }
        for (ItemStack stack : hearth.basin()) {
            if (stack.isEmpty()) {
                continue;
            }
            int show = Math.min(3, stack.getCount() + (ItemStack.areItemsEqual(stack, hearth.slagItem()) ? landed : 0));
            for (int i = 0; i < show && state.basinCount < BASIN_SHOWN; i++) {
                items.clearAndUpdate(state.basin[state.basinCount], stack, ItemDisplayContext.GROUND, world, null, state.basinCount);
                state.basinCount++;
            }
        }
        state.basinLight = light(world, pos, state.front, 24, 8, -8);

        state.waterTint = 0xFF000000 | BiomeColors.getWaterColor(world, BlockPos.ofFloored(
            RefineryLayout.toWorld(pos, state.front, 24, 8, -8)));
        state.light.clear();
        for (Map.Entry<String, List<Piece>> group : model.groups.entrySet()) {
            Piece first = group.getValue().getFirst();
            state.light.put(group.getKey(), light(world, pos, state.front, first.ox, first.oy, first.oz));
        }
    }

    private static int light(World world, BlockPos hearth, Direction front, double x, double y, double z) {
        return WorldRenderer.getLightmapCoordinates(world, BlockPos.ofFloored(RefineryLayout.toWorld(hearth, front, x, y, z)));
    }

    // the falling nugget glows hot until it reaches the water
    private ItemStack nugget(ItemStack slag) {
        ItemStack kind = slag.isEmpty() ? new ItemStack(Items.IRON_NUGGET) : slag;
        if (nugget == null || !ItemStack.areItemsEqual(nugget, kind)) {
            nugget = kind.copyWithCount(1);
            nugget.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(100));
        }
        return nugget;
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        Model model = state.model;
        if (model == null) {
            return;
        }
        matrices.push();
        matrices.translate(0.5F, 0.0F, 0.5F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.front.getPositiveHorizontalDegrees()));
        matrices.translate(-1.5F, 0.0F, -1.5F);
        renderBellows(state, matrices, queue);
        matrices.scale(1 / 16F, 1 / 16F, 1 / 16F);
        drawWater(state, model, matrices, queue);
        draw(state, model, "pour_lever", matrices, queue, p -> p.rx, p -> p.ry, p -> p.rz + state.pourPull, false, false);
        draw(state, model, "crucible", matrices, queue, p -> p.rx, p -> p.ry, p -> p.rz, false, true);
        drawPile(state, matrices, queue);
        draw(state, model, state.ingotMould ? "mould_ingot" : "mould_ring", matrices, queue, p -> p.rx, p -> p.ry, p -> p.rz, false, false);
        if (state.stream) {
            draw(state, model, "pour_stream", matrices, queue, p -> p.rx, p -> p.ry, p -> p.rz, true, true);
        }
        if (state.glow) {
            draw(state, model, state.ingotMould ? "glow_ingot" : "glow_ring", matrices, queue, p -> p.rx, p -> p.ry, p -> p.rz, true, false);
        }
        for (float[] n : state.nuggets) {
            matrices.push();
            matrices.translate(n[0], n[1], n[2]);
            matrices.scale(16, 16, 16);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation(n[3]));
            state.nugget.render(matrices, queue, FULL_BRIGHT, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
        Vec3d floor = RefineryHearthBlockEntity.nuggetAt(RefineryHearthBlockEntity.NUGGET_LIFE);
        for (int i = 0; i < state.basinCount; i++) {
            float[] spot = BASIN_SPOTS[i];
            matrices.push();
            matrices.translate(floor.x + spot[0], floor.y, floor.z + spot[1]);
            matrices.scale(16, 16, 16);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spot[2]));
            state.basin[i].render(matrices, queue, state.basinLight, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
        matrices.pop();
    }

    // the loaded items lie flat on the pot's top, as a campfire shows its food
    private void drawPile(State state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        int light = state.light.getOrDefault("crucible", FULL_BRIGHT);
        for (int k = 0; k < state.pileCount; k++) {
            float[] at = PILE[state.pileSpot[k]];
            matrices.push();
            matrices.translate(at[0], at[1], at[2]);
            matrices.scale(16, 16, 16);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(at[3]));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            matrices.scale(0.375F, 0.375F, 0.375F);
            state.pile[k].render(matrices, queue, light, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
    }

    // as the ME bellows renderer draws a placed bellows, turned so the nozzle blows into the hearth
    private void renderBellows(State state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        int step = (int) Math.max(0, Math.min(2, state.bellows.animationProgress * 7.5F));
        SpriteIdentifier spriteId = new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, MiddleEarth.id("model/bellows/bellows_" + step));
        Sprite sprite = sprites.getSprite(spriteId);
        RenderLayer layer = spriteId.getRenderLayer(RenderLayers::entityCutout);
        matrices.push();
        matrices.translate(BELLOWS.x / 16, 1.5, BELLOWS.z / 16);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-Direction.NORTH.getPositiveHorizontalDegrees()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        queue.submitModel(bellows, state.bellows, matrices, layer, state.bellows.lightmapCoordinates, OverlayTexture.DEFAULT_UV,
            -1, sprite, 0, null);
        matrices.pop();
    }

    // the basin's surface, as a water cauldron shows it: animated still water, see-through and tinted by the biome
    private void drawWater(State state, Model model, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        List<Piece> pieces = model.groups.get("water");
        if (pieces == null) {
            return;
        }
        int light = state.light.getOrDefault("water", FULL_BRIGHT);
        Sprite water = sprites.getSprite(WATER);
        for (Piece piece : pieces) {
            matrices.push();
            matrices.translate(piece.ox, piece.oy + state.ripple, piece.oz);
            queue.submitCustom(matrices, RenderLayers.entityTranslucent(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE), (entry, buffer) -> {
                for (float[] quad : piece.quads) {
                    if (quad[1] > 0.5F) {
                        emit(buffer, entry, quad, light, water, state.waterTint);
                    }
                }
            });
            matrices.pop();
        }
    }

    private interface Angle {
        float of(Piece piece);
    }

    private static boolean onPot(Piece piece) {
        return piece.ox == POT_X && piece.oy == POT_Y && piece.oz == 24;
    }

    private void draw(State state, Model model, String group, MatrixStack matrices, OrderedRenderCommandQueue queue,
                      Angle x, Angle y, Angle z, boolean bright, boolean tips) {
        List<Piece> pieces = model.groups.get(group);
        if (pieces == null) {
            return;
        }
        int lit = bright ? FULL_BRIGHT : state.light.getOrDefault(group, FULL_BRIGHT);
        RenderLayer own = RenderLayers.entityCutoutNoCull(model.texture);
        // molten metal is drawn as the render draws it: opaque and unshaded, in its own colours (the beacon beam's layer)
        RenderLayer atlas = RenderLayers.beaconBeam(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, false);
        Sprite lava = sprites.getSprite(LAVA);
        for (Piece piece : pieces) {
            if (piece.molten && group.equals("crucible") && !state.melting) {
                continue;
            }
            int light = piece.molten ? FULL_BRIGHT : lit;
            matrices.push();
            if (tips && (group.equals("crucible") || onPot(piece))) {
                // the pot and the metal at its lip tip together about the pot's foot on the mouth side
                matrices.translate(POT_X, POT_Y, 24);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(state.potTilt));
                matrices.translate(-POT_X, -POT_Y, -24);
            }
            matrices.translate(piece.ox, piece.oy, piece.oz);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(z.of(piece)));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(y.of(piece)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(x.of(piece)));
            queue.submitCustom(matrices, piece.molten ? atlas : own, (entry, buffer) -> {
                for (float[] quad : piece.quads) {
                    emit(buffer, entry, quad, light, piece.molten ? lava : null, 0xFFFFFFFF);
                }
            });
            matrices.pop();
        }
    }

    // quad layout: nx, ny, nz, then x, y, z, u, v for each of the 4 corners. Molten and water quads are retextured with
    // their animated sprite, one sprite texel per model pixel from the quad's first corner.
    private static void emit(VertexConsumer buffer, MatrixStack.Entry entry, float[] q, int light, @Nullable Sprite lava, int color) {
        float wide = 0, high = 0;
        if (lava != null) {
            wide = Math.min(1, edge(q, 0, 1) / 16);
            high = Math.min(1, edge(q, 1, 2) / 16);
        }
        // the generated corners run clockwise seen from outside; emit them reversed so culling layers keep the outer face
        for (int i = 3; i >= 0; i--) {
            int o = 3 + i * 5;
            float u = q[o + 3], v = q[o + 4];
            if (lava != null) {
                u = lava.getFrameU(i == 1 || i == 2 ? wide : 0);
                v = lava.getFrameV(i >= 2 ? high : 0);
            }
            buffer.vertex(entry, q[o], q[o + 1], q[o + 2]).color(color).texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, q[0], q[1], q[2]);
        }
    }

    private static float edge(float[] q, int a, int b) {
        int i = 3 + a * 5, j = 3 + b * 5;
        float dx = q[j] - q[i], dy = q[j + 1] - q[i + 1], dz = q[j + 2] - q[i + 2];
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 96;
    }

    private static @Nullable Model model(RefineryTheme theme) {
        return MODELS.computeIfAbsent(theme, RefineryRenderer::load).orElse(null);
    }

    private static Optional<Model> load(RefineryTheme theme) {
        Identifier data = MiddleEarth.id("refinery/" + theme.asString() + ".json");
        Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(data);
        if (resource.isEmpty()) {
            MiddleEarth.LOGGER.logWarn("Missing refinery model " + data);
            return Optional.empty();
        }
        Map<String, List<Piece>> groups = new HashMap<>();
        try (Reader reader = resource.get().getReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> group : root.getAsJsonObject("groups").entrySet()) {
                List<Piece> pieces = new ArrayList<>();
                for (JsonElement element : group.getValue().getAsJsonArray()) {
                    pieces.add(piece(element.getAsJsonObject()));
                }
                groups.put(group.getKey(), List.copyOf(pieces));
            }
        } catch (Exception e) {
            MiddleEarth.LOGGER.logError("Could not read refinery model " + data, e);
            return Optional.empty();
        }
        Identifier texture = MiddleEarth.id("textures/block/refinery/" + theme.asString() + ".png");
        return Optional.of(new Model(texture, Map.copyOf(groups)));
    }

    private static Piece piece(JsonObject json) {
        JsonArray origin = json.getAsJsonArray("origin");
        JsonArray rot = json.getAsJsonArray("rot");
        List<float[]> quads = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("quads")) {
            JsonObject quad = element.getAsJsonObject();
            JsonArray n = quad.getAsJsonArray("n");
            JsonArray v = quad.getAsJsonArray("v");
            float[] q = new float[23];
            for (int i = 0; i < 3; i++) {
                q[i] = n.get(i).getAsFloat();
            }
            for (int i = 0; i < 20; i++) {
                q[3 + i] = v.get(i).getAsFloat();
            }
            quads.add(q);
        }
        return new Piece(origin.get(0).getAsFloat(), origin.get(1).getAsFloat(), origin.get(2).getAsFloat(),
            rot.get(0).getAsFloat(), rot.get(1).getAsFloat(), rot.get(2).getAsFloat(),
            json.has("molten") && json.get("molten").getAsBoolean(), List.copyOf(quads));
    }

    private record Piece(float ox, float oy, float oz, float rx, float ry, float rz, boolean molten, List<float[]> quads) {
    }

    private record Model(Identifier texture, Map<String, List<Piece>> groups) {
    }

    public static class State extends BlockEntityRenderState {
        @Nullable Model model;
        Direction front = Direction.SOUTH;
        float pourPull, potTilt;
        int waterTint = 0xFF3F76E4;
        float ripple;
        boolean stream, glow, melting, ingotMould;
        int pileCount;
        final int[] pileSpot = new int[RefineryCrucible.SIZE];
        final ItemRenderState[] pile = new ItemRenderState[RefineryCrucible.SIZE];

        State() {
            for (int i = 0; i < pile.length; i++) {
                pile[i] = new ItemRenderState();
            }
        }
        final Map<String, Integer> light = new HashMap<>();
        final BellowsBlockEntityRenderState bellows = new BellowsBlockEntityRenderState();
        final ItemRenderState nugget = new ItemRenderState();
        final ItemRenderState[] basin = new ItemRenderState[BASIN_SHOWN];
        int basinCount, basinLight;

        {
            for (int i = 0; i < basin.length; i++) {
                basin[i] = new ItemRenderState();
            }
        }
        final List<float[]> nuggets = new ArrayList<>();
    }
}
