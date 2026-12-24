package net.sevenstars.middleearth.client.renderer.refinery;

import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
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
import net.minecraft.client.render.command.RenderCommandQueue;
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
import net.sevenstars.middleearth.block.special.refinery.RefineryCrucible;
import net.sevenstars.middleearth.block.special.refinery.RefineryFuelbox;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlockEntity;
import net.sevenstars.middleearth.block.special.refinery.RefineryLayout;
import net.sevenstars.middleearth.block.special.refinery.RefineryMelt;
import net.sevenstars.middleearth.block.special.refinery.RefineryPartBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryTheme;
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlockEntityRenderState;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsModel;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleRenderer;
import net.sevenstars.middleearth.features.smithing.block.crucible.FoundryGlow;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import org.jetbrains.annotations.Nullable;

/**
 * Draws the moving pieces of a formed refinery from its Hearth; the rest is ordinary block models on the part blocks.
 * Pieces come from assets/middle-earth/refinery/{theme}.json: the Foundry's pot and
 * lid on their lift chains, the pull chain's grip, the hearth's glow tiles and the pour's molten metal. As the
 * Foundry's crank, a pull at a loaded pot drops the lid on and sinks both into the coals; a pull during a melt lifts
 * the lid off, raises the pot, tips it to pour down the funnel into the mould, then settles it back. The bellows is
 * ME's own bellows model, pumped like a placed one.
 */
@Environment(EnvType.CLIENT)
public class RefineryRenderer implements BlockEntityRenderer<RefineryHearthBlockEntity, RefineryRenderer.State> {
    private static final Map<RefineryTheme, Optional<Model>> MODELS = new EnumMap<>(RefineryTheme.class);
    private static final int FULL_BRIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    private static final float PIN_X = 24, PIN_Y = 17, PIN_Z = 24, PIN_TOP = 18, ROOF = 40, PULL_TOP = 32, GRIP_TOP = 27;
    private static final float SUNK = -10, RAISED = 5, LID_ON = -11, STORED = -5, POT_FOOT = 13;
    private static final int RING_STEPS = 6, HALO_STEPS = 7;
    private static final int BARS = RefineryLayout.index(RefineryLayout.Kind.BARS);
    private static final Vec3d BELLOWS = new Vec3d(40, 0, 56);
    private static final float[][] PILE = {{22, 25.15F, 22, 20}, {26, 25.45F, 26, 110}, {26, 25.75F, 22, 65}, {22, 26.05F, 26, 160},
        {24, 26.4F, 24, 35}, {24.5F, 26.7F, 23.5F, 125}};
    // fire bed spots under the pot (model pixels: x, y, z, turn), filled front to back, the later ones heaped on top
    private static final float[][] COAL_BED = {{24, 3.3F, 27, 15}, {21, 3.3F, 26, 100}, {27, 3.3F, 26, 200}, {22, 3.3F, 22, 60},
        {26, 3.3F, 22, 150}, {24, 3.3F, 19.5F, 250}, {20.5F, 3.3F, 19.5F, 300}, {27.5F, 3.3F, 19.5F, 30},
        {23, 3.9F, 25, 80}, {26, 3.9F, 24, 170}, {22.5F, 3.9F, 21, 230}, {25.5F, 3.9F, 20, 320}};
    private static final int BASIN_SHOWN = 8;
    private static final float[][] BASIN_SPOTS = {{0, 0, 10}, {2.5F, 1.5F, 80}, {-2.5F, 1, 150}, {1, -2.5F, 210},
        {-1.5F, -2, 290}, {3.5F, -1, 40}, {-3.5F, -1.5F, 120}, {0.5F, 3, 260}};
    private static final SpriteIdentifier WATER = new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE,
        Identifier.ofVanilla("block/water_still"));

    /** The hearth's heat as its glow tiles show it: banked with the fire lit, sunk pot refining, raised pot pouring. */
    enum Heat {
        IDLE("idle"), DOWN("hot_down"), UP("hot_up");

        final String suffix;

        Heat(String suffix) {
            this.suffix = suffix;
        }
    }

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

    private static float ease(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** How strongly the chamber walls round the pot glow: only with the lid off and the pot hot. */
    private static float chamberGlow(RefineryHearthBlockEntity hearth, boolean melting, float poured, float now) {
        float g;
        if (poured >= 0 && poured < RefineryHearthBlockEntity.POUR_TICKS) {
            g = 0.7F * ease(poured / RefineryHearthBlockEntity.LIFT)
                + 0.3F * ease((poured - RefineryHearthBlockEntity.LIFT) / (RefineryHearthBlockEntity.TIP_END - RefineryHearthBlockEntity.LIFT));
            if (poured >= RefineryHearthBlockEntity.UNTIP_END) {
                g = 1 - 0.4F * ease((poured - RefineryHearthBlockEntity.UNTIP_END)
                    / (RefineryHearthBlockEntity.POUR_TICKS - RefineryHearthBlockEntity.UNTIP_END));
            }
        } else if (poured >= 0) {
            float since = poured - RefineryHearthBlockEntity.POUR_TICKS;
            g = 0.6F * (1 - ease(since / (melting ? RefineryHearthBlockEntity.LID_DROP : 100)));
        } else {
            return 0;
        }
        return g <= 0 ? 0 : g * flames(now);
    }

    private static float flames(float now) {
        return 0.8F + 0.1F * MathHelper.sin(now * 0.83F) + 0.06F * MathHelper.sin(now * 2.1F + 2) + 0.04F * MathHelper.sin(now * 5.3F + 5);
    }

    private static float potHeat(float stage) {
        return stage < 1 ? 0.2F + 0.4F * stage : 0.6F + 0.22F * (stage - 1);
    }

    // each Hearth's pot glow, drawn live as the Foundry draws its own
    private static final Map<RefineryHearthBlockEntity, FoundryGlow> GLOWS = new IdentityHashMap<>();
    private static final float FULL_POT = 16 * 144;
    private static final boolean[] NO_BENCH = new boolean[256];

    private static final float[][] HEAT_STOPS = {{0, 90, 15, 5}, {1, 150, 35, 10}, {1.5F, 255, 120, 25}, {2.5F, 255, 225, 140},
        {3, 255, 250, 235}};

    private static int heatColor(float stage) {
        float[] a = HEAT_STOPS[0], b = HEAT_STOPS[HEAT_STOPS.length - 1];
        for (int i = 1; i < HEAT_STOPS.length; i++) {
            if (stage <= HEAT_STOPS[i][0]) {
                a = HEAT_STOPS[i - 1];
                b = HEAT_STOPS[i];
                break;
            }
            a = b = HEAT_STOPS[i];
        }
        float t = b[0] > a[0] ? MathHelper.clamp((stage - a[0]) / (b[0] - a[0]), 0, 1) : 0;
        int rgb = 0;
        for (int c = 1; c <= 3; c++) {
            rgb = rgb << 8 | Math.round(MathHelper.lerp(t, a[c], b[c]));
        }
        return rgb;
    }

    /** With the lid on the sunk pot the melt is hidden, so its heat shows round it. */
    private static void lidOnCues(State state, float stage, float now) {
        boolean burning = stage >= 3;
        float flicker = burning ? 0.75F + 0.25F * MathHelper.sin(now * 1.9F) * MathHelper.sin(now * 0.7F + 1) : 1;
        state.seamRgb = heatColor(stage);
        state.seam = (stage < 1 ? 0.2F + 0.3F * stage : stage < 2 ? 0.6F : stage < 3 ? 0.6F + 0.25F * (stage - 2) : 1) * flicker;
        float walls = stage < 1 ? 0 : stage < 2 ? 0.15F + 0.15F * (stage - 1) : stage < 3 ? 0.3F + 0.4F * (stage - 2)
            : 0.75F + 0.25F * MathHelper.sin(now / 2.5F);
        state.chamberGlow = Math.max(state.chamberGlow, walls);
    }

    /** How far the grip hangs below rest {@code p} of the way through a pull. */
    private static float pullDrop(float p) {
        if (p < 0.3F) {
            return -3 * ease(p / 0.3F);
        }
        if (p < 0.45F) {
            return -3;
        }
        float s = (p - 0.45F) / 0.55F;
        return -3 * MathHelper.cos(s * 1.5F * MathHelper.PI) * (1 - s) * (1 - s);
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

        float pulled = now - hearth.pullAt();
        state.gripDy = pulled >= 0 && pulled < RefineryHearthBlockEntity.PULL_TICKS ? pullDrop(pulled / RefineryHearthBlockEntity.PULL_TICKS) : 0;

        RefineryMelt melt = hearth.melt();
        float poured = now - hearth.pourAt();
        state.pouring = poured >= 0 && poured < RefineryHearthBlockEntity.POUR_TICKS;
        pose(state, hearth, melt != null, poured, now);
        state.stream = RefineryHearthBlockEntity.streaming(poured);
        state.potPool = poured >= RefineryHearthBlockEntity.TIP_END && poured < RefineryHearthBlockEntity.STREAM_END;
        // metal lies in the pot until it has tipped, and again once it settles with more to cast
        state.hasPot = hearth.hasPot();
        state.potMetal = state.pouring ? poured < RefineryHearthBlockEntity.TIP_END : melt != null;

        BlockState bars = world.getBlockState(RefineryLayout.at(pos, state.front, RefineryLayout.PARTS.get(BARS)));
        boolean fire = bars.getBlock() instanceof RefineryPartBlock && bars.get(RefineryPartBlock.LIT);
        state.heat = state.pouring ? Heat.UP : melt != null ? Heat.DOWN : fire ? Heat.IDLE : null;
        state.chamberGlow = chamberGlow(hearth, melt != null, poured, now);
        state.potHeat = state.heat == null ? 0 : melt != null ? potHeat((float) melt.heatStage()) : state.pouring ? 1 : 0.35F;
        // the lid off a lit hearth, the walls catch the flames below, brighter with the heat and a bellows pump
        if (fire && state.lidDy > SUNK + LID_ON + 0.5F) {
            float stoke = pumped >= 0 && pumped <= RefineryHearthBlockEntity.PUMP_TICKS * 3 ? 0.2F * (1 - pumped / (RefineryHearthBlockEntity.PUMP_TICKS * 3)) : 0;
            state.chamberGlow = Math.max(state.chamberGlow, Math.min(1, 0.25F + 0.35F * (state.potHeat - 0.35F) + stoke) * flames(now));
        }
        potGlow(hearth, state, melt, poured);
        state.seam = 0;
        if (melt != null && !state.pouring && state.lidDy <= SUNK + LID_ON + 0.5F) {
            lidOnCues(state, (float) melt.heatStage(), now);
        }

        // the mould shows what it holds, else what the melt or the load will make
        RefineryCrucible crucible = hearth.contents();
        if (!hearth.mould().isEmpty()) {
            state.ingotMould = !hearth.mould().isOf(ToolItemsME.RING);
        } else if (melt != null) {
            state.ingotMould = melt.mode != RefineryCrucible.Mode.RING;
        } else {
            state.ingotMould = !crucible.ringMould();
        }
        // the ring's cavity fills cell by cell from where the stream lands; a held ring stays lit until taken
        float span = RefineryHearthBlockEntity.STREAM_END - RefineryHearthBlockEntity.STREAM_START - 10;
        state.fill = !hearth.mould().isEmpty() ? 1
            : state.stream ? MathHelper.clamp((poured - RefineryHearthBlockEntity.STREAM_START - 6) / span, 0, 1) : 0;
        state.ingotGlow = state.ingotMould && (!hearth.mould().isEmpty()
            || hearth.pouring() && poured >= RefineryHearthBlockEntity.STREAM_START + 8);

        state.pileCount = 0;
        for (int i = 0; i < RefineryCrucible.SIZE && melt == null && !state.pouring; i++) {
            ItemStack stack = crucible.getStack(i);
            if (!stack.isEmpty() && hearth.shown(i, world.getTime())) {
                items.clearAndUpdate(state.pile[state.pileCount], stack, ItemDisplayContext.FIXED, world, null, i);
                state.pileSpot[state.pileCount++] = i;
            }
        }

        coalBed(state, hearth, world, fire);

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
        // the ingot's glow lights itself
        state.light.put("glow_ingot", FULL_BRIGHT);
    }

    /** The Foundry's pot glow at this pot's heat, depth in the coals, tip, metal level and stream, as the Foundry feeds its own pot. */
    private static void potGlow(RefineryHearthBlockEntity hearth, State state, @Nullable RefineryMelt melt, float poured) {
        GLOWS.entrySet().removeIf(e -> {
            boolean gone = e.getKey().isRemoved() || e.getKey().getWorld() != MinecraftClient.getInstance().world;
            if (gone) e.getValue().close();
            return gone;
        });
        if (state.heat == null || !state.hasPot) {
            state.potGlow = null;
            return;
        }
        float up = MathHelper.clamp((state.potDy - SUNK) / (RAISED - SUNK), 0, 1);
        float metal = state.potMetal && melt != null ? Math.min(1, melt.storage() / FULL_POT) : 0, stream = 0;
        if (state.pouring) {
            // the level drains through the stream and the lip glows with it, cooling after as the Foundry's does
            float run = RefineryHearthBlockEntity.STREAM_END - RefineryHearthBlockEntity.STREAM_START;
            metal = (melt != null ? Math.min(1, melt.storage() / FULL_POT) : 1)
                * (1 - MathHelper.clamp((poured - RefineryHearthBlockEntity.STREAM_START) / run, 0, 1));
            stream = poured < RefineryHearthBlockEntity.STREAM_START ? 0 : poured < RefineryHearthBlockEntity.STREAM_END ? 1
                : (float) Math.exp(-(poured - RefineryHearthBlockEntity.STREAM_END) * 0.64F / 3);
        }
        state.potGlow = GLOWS.computeIfAbsent(hearth, h -> new FoundryGlow(SmithingStyle.STANDARD));
        // the Foundry's heat runs 0..1; its coal tile's colour mixes overrun past 1
        state.potGlow.update(new FoundryGlow.Params(Math.min(1, state.potHeat), up, 0, state.tip, metal, 0, stream, 0, NO_BENCH));
    }

    /** Where the pot and lid are: at rest the pot sits a quarter sunk with the lid stored under the roof. */
    private static void pose(State state, RefineryHearthBlockEntity hearth, boolean melting, float poured, float now) {
        float pot = 0, lid = STORED, tip = 0;
        if (poured >= 0 && poured < RefineryHearthBlockEntity.POUR_TICKS) {
            lid = SUNK + LID_ON + (STORED - SUNK - LID_ON) * ease(poured / RefineryHearthBlockEntity.LIFT);
            pot = SUNK + (RAISED - SUNK) * ease((poured - RefineryHearthBlockEntity.LIFT)
                / (RefineryHearthBlockEntity.RISE_END - RefineryHearthBlockEntity.LIFT));
            if (poured >= RefineryHearthBlockEntity.UNTIP_END) {
                pot = RAISED * (1 - ease((poured - RefineryHearthBlockEntity.UNTIP_END)
                    / (RefineryHearthBlockEntity.POUR_TICKS - RefineryHearthBlockEntity.UNTIP_END)));
            }
            tip = poured < RefineryHearthBlockEntity.STREAM_END
                ? ease((poured - RefineryHearthBlockEntity.RISE_END) / (RefineryHearthBlockEntity.TIP_END - RefineryHearthBlockEntity.RISE_END))
                : 1 - ease((poured - RefineryHearthBlockEntity.STREAM_END) / (RefineryHearthBlockEntity.UNTIP_END - RefineryHearthBlockEntity.STREAM_END));
        } else if (melting) {
            // after a pour that leaves more to cast the lid comes back down as at the start
            float since = now - Math.max(hearth.lowerAt(), hearth.pourAt() + RefineryHearthBlockEntity.POUR_TICKS);
            lid = STORED + (LID_ON - STORED) * ease(since / RefineryHearthBlockEntity.LID_DROP);
            float sink = ease((since - RefineryHearthBlockEntity.LID_DROP)
                / (RefineryHearthBlockEntity.SINK_END - RefineryHearthBlockEntity.LID_DROP));
            pot = SUNK * sink;
            lid += SUNK * sink;
        }
        state.potDy = pot;
        state.lidDy = lid;
        state.tip = tip;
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

        // the pot and its glow hang on the lift pins, and tip about them
        matrices.push();
        matrices.translate(PIN_X, PIN_Y + state.potDy, PIN_Z);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-90 * state.tip));
        matrices.translate(-PIN_X, -PIN_Y, -PIN_Z);
        // with the pot lifted out by Locking Crucible Tongs the pins hang empty
        if (state.hasPot) {
            draw(state, model, "pot", matrices, queue);
            FoundryGlow potGlow = state.potGlow;
            if (potGlow != null) {
                // the Foundry pot's faces, set at this pot's place in the model
                matrices.push();
                matrices.translate(16, 0, 16);
                queue.getBatchingQueue(1).submitCustom(matrices, RenderLayers.beaconBeam(potGlow.id, true),
                    (entry, buffer) -> CrucibleRenderer.potFaces(buffer, entry, POT_FOOT));
                matrices.pop();
            }
            if (state.potMetal) {
                glow(state, model, "glow_molten_pot_surface", null, matrices, queue, false);
            }
            drawPile(state, matrices, queue);
        }
        matrices.pop();

        matrices.push();
        matrices.translate(0, state.lidDy, 0);
        draw(state, model, "lid", matrices, queue);
        if (state.seam > 0.01F) {
            glow(state, model, "glow_seam", null, matrices, queue, true, state.seam, state.seamRgb);
        }
        if (state.heat != null && state.lidDy > SUNK + LID_ON + 0.5F) {
            glow(state, model, "glow_lid_bot", "lid_bot", matrices, queue, true);
        }
        matrices.pop();
        // the lift chains' links travel with the pot, hauled up into the roof as it rises
        chain(state, model, "lift_chain", PIN_TOP + state.potDy, ROOF, -state.potDy, matrices, queue);
        // the pull chain's links travel with the grip, more of it paying out from under the lip as it comes down
        chain(state, model, "pull_chain", GRIP_TOP + state.gripDy, PULL_TOP, -state.gripDy, matrices, queue);
        matrices.push();
        matrices.translate(0, state.gripDy, 0);
        draw(state, model, "pull_handle_grip", matrices, queue);
        matrices.pop();

        if (state.chamberGlow > 0.01F) {
            glow(state, model, "glow_chamber", null, matrices, queue, true, state.chamberGlow);
        }
        if (state.heat != null) {
            for (String group : model.groups.keySet()) {
                if (group.startsWith("glow_coal") || group.startsWith("glow_wall") || group.startsWith("glow_rim")) {
                    String family = group.substring(5).replaceAll("_[a-z]$", "");
                    glow(state, model, group, family + "_" + state.heat.suffix, matrices, queue, true);
                }
            }
        }

        draw(state, model, state.ingotMould ? "mould_ingot" : "mould_ring", matrices, queue);
        if (state.stream) {
            for (String group : List.of("glow_molten_bowl", "glow_molten_bowl_drain", "glow_molten_channel", "glow_molten_spout",
                "glow_molten_fall", "glow_molten_lip_fall")) {
                glow(state, model, group, null, matrices, queue, false);
            }
            glow(state, model, "glow_halo_funnel", null, matrices, queue, true);
        }
        if (state.potPool) {
            glow(state, model, "glow_molten_pot_pool", null, matrices, queue, false);
            glow(state, model, "glow_molten_pot_tongue", null, matrices, queue, false);
        }
        if (!state.ingotMould && state.fill > 0) {
            steps(model, "glow_molten_ring", state.fill * RING_STEPS, matrices, queue, false);
            steps(model, "glow_halo", state.fill * HALO_STEPS, matrices, queue, true);
        }
        if (state.ingotGlow) {
            draw(state, model, "glow_ingot", matrices, queue);
        }
        for (float[] n : state.nuggets) {
            matrices.push();
            matrices.translate(n[0], n[1], n[2]);
            matrices.scale(16, 16, 16);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation(n[3]));
            state.nugget.render(matrices, queue, FULL_BRIGHT, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
        drawCoalBed(state, matrices, queue);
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

    /**
     * The Kiln's store shown in the fire bed under the pot: one piece of its first fuel per {@link #COAL_BED} spot it
     * fills, a full Kiln of coal filling them all, so the fuel left can be read through the bars.
     */
    private void coalBed(State state, RefineryHearthBlockEntity hearth, World world, boolean fire) {
        state.coalCount = 0;
        RefineryFuelbox fuelbox = hearth.fuelbox();
        if (fuelbox == null) return;
        ItemStack shown = ItemStack.EMPTY;
        for (ItemStack stack : fuelbox.stacks()) {
            if (!stack.isEmpty() && RefineryFuelbox.isFuel(world, stack)) {
                shown = stack.copyWithCount(1);
                break;
            }
        }
        if (shown.isEmpty()) return;
        double full = RefineryFuelbox.SIZE * 64.0;
        state.coalCount = MathHelper.clamp((int) Math.ceil(fuelbox.total() / full * COAL_BED.length), 1, COAL_BED.length);
        state.coalLight = fire ? FULL_BRIGHT : state.light.getOrDefault("pot", FULL_BRIGHT);
        items.clearAndUpdate(state.coal, shown, ItemDisplayContext.FIXED, world, null, 0);
    }

    private void drawCoalBed(State state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        for (int k = 0; k < state.coalCount; k++) {
            float[] at = COAL_BED[k];
            matrices.push();
            matrices.translate(at[0], at[1], at[2]);
            matrices.scale(16, 16, 16);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(at[3]));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            matrices.scale(0.4F, 0.4F, 0.4F);
            state.coal.render(matrices, queue, state.coalLight, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
    }

    // the loaded items lie flat on the pot's top, as a campfire shows its food
    private void drawPile(State state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        int light = state.light.getOrDefault("pot", FULL_BRIGHT);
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
                        emit(buffer, entry, quad, light, water, state.waterTint, 0, 0);
                    }
                }
            });
            matrices.pop();
        }
    }

    private static void place(MatrixStack matrices, Piece piece) {
        matrices.translate(piece.ox, piece.oy, piece.oz);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(piece.rz));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(piece.ry));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(piece.rx));
    }

    private void draw(State state, Model model, String group, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        List<Piece> pieces = model.groups.get(group);
        if (pieces == null) {
            return;
        }
        int light = state.light.getOrDefault(group, FULL_BRIGHT);
        for (Piece piece : pieces) {
            RenderLayer layer = RenderLayers.entityCutoutNoCull(model.textures.getOrDefault(piece.tex, model.textures.get("atlas")));
            matrices.push();
            place(matrices, piece);
            queue.submitCustom(matrices, layer, (entry, buffer) -> {
                for (float[] quad : piece.quads) {
                    emit(buffer, entry, quad, light, null, 0xFFFFFFFF, 0, 0);
                }
            });
            matrices.pop();
        }
    }

    private void glow(State state, Model model, String group, @Nullable String tile, MatrixStack matrices,
                      OrderedRenderCommandQueue queue, boolean seeThrough) {
        glow(state, model, group, tile, matrices, queue, seeThrough, 1);
    }

    private void glow(State state, Model model, String group, @Nullable String tile, MatrixStack matrices,
                      OrderedRenderCommandQueue queue, boolean seeThrough, float alpha) {
        glow(state, model, group, tile, matrices, queue, seeThrough, alpha, 0xFFFFFF);
    }

    /** A glow group's pieces at {@code alpha}, tinted by {@code rgb}; {@code tile} swaps in another tile of the same shape. */
    private void glow(State state, Model model, String group, @Nullable String tile, MatrixStack matrices,
                      OrderedRenderCommandQueue queue, boolean seeThrough, float alpha, int rgb) {
        int color = (MathHelper.clamp(Math.round(alpha * 255), 0, 255) << 24) | rgb;
        List<Piece> pieces = model.groups.get(group);
        if (pieces == null) {
            return;
        }
        int to = tile == null ? -1 : model.tiles.indexOf(tile);
        RenderLayer layer = RenderLayers.beaconBeam(model.glow, seeThrough);
        RenderCommandQueue target = seeThrough ? queue.getBatchingQueue(1) : queue;
        for (Piece piece : pieces) {
            float du = 0, dv = 0;
            if (to >= 0 && piece.tile >= 0) {
                du = (float) (to % model.columns - piece.tile % model.columns) / model.columns;
                dv = (float) (to / model.columns - piece.tile / model.columns) / model.rows;
            }
            float fu = du, fv = dv;
            matrices.push();
            place(matrices, piece);
            target.submitCustom(matrices, layer, (entry, buffer) -> {
                for (float[] quad : piece.quads) {
                    emit(buffer, entry, quad, FULL_BRIGHT, null, color, fu, fv);
                }
            });
            matrices.pop();
        }
    }

    /** The pieces of a filling group whose step has been reached. */
    private void steps(Model model, String group, float reached, MatrixStack matrices, OrderedRenderCommandQueue queue,
                       boolean seeThrough) {
        List<Piece> pieces = model.groups.get(group);
        if (pieces == null) {
            return;
        }
        RenderLayer layer = RenderLayers.beaconBeam(model.glow, seeThrough);
        RenderCommandQueue target = seeThrough ? queue.getBatchingQueue(1) : queue;
        for (Piece piece : pieces) {
            if (piece.step > reached) {
                continue;
            }
            matrices.push();
            place(matrices, piece);
            target.submitCustom(matrices, layer, (entry, buffer) -> {
                for (float[] quad : piece.quads) {
                    emit(buffer, entry, quad, FULL_BRIGHT, null, 0xFFFFFFFF, 0, 0);
                }
            });
            matrices.pop();
        }
    }

    /** A chain's crossed planes, re-hung from {@code bottom} up to {@code top} (model px). */
    private void chain(State state, Model model, String group, float bottom, float top, float drop, MatrixStack matrices,
                       OrderedRenderCommandQueue queue) {
        List<Piece> pieces = model.groups.get(group);
        if (pieces == null || top - bottom < 0.5F) {
            return;
        }
        int light = state.light.getOrDefault(group, FULL_BRIGHT);
        // each plane is two back-to-back quads: a culling layer draws only the side facing the camera (without culling
        // both drew and z-fought into hatching)
        RenderLayer layer = RenderLayers.entityCutout(model.textures.get("chain"));
        float length = top - bottom;
        for (Piece piece : pieces) {
            matrices.push();
            matrices.translate(piece.ox, bottom, piece.oz);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(piece.ry));
            queue.submitCustom(matrices, layer, (entry, buffer) -> {
                for (float[] q : piece.quads) {
                    // corners 0 and 1 are the plane's top edge, 2 and 3 its bottom; keep x, z and u, re-cut y and v
                    // t: px down the texture from its top; cut a plane at every tile edge so v stays within one tile
                    for (float y1 = length; y1 > 0.001F; ) {
                        float t1 = length - y1 - drop;
                        float k = (float) Math.floor(t1 / 16 + 1e-4F);
                        float y0 = Math.max(0, length - drop - (k + 1) * 16);
                        float[] s = q.clone();
                        for (int c = 0; c < 4; c++) {
                            int o = 3 + c * 5;
                            s[o + 1] = c < 2 ? y1 : y0;
                            s[o + 4] = (c < 2 ? t1 : length - y0 - drop) / 16 - k;
                        }
                        emit(buffer, entry, s, light, null, 0xFFFFFFFF, 0, 0);
                        y1 = y0;
                    }
                }
            });
            matrices.pop();
        }
    }

    // quad layout: nx, ny, nz, then x, y, z, u, v for each of the 4 corners
    private static void emit(VertexConsumer buffer, MatrixStack.Entry entry, float[] q, int light, @Nullable Sprite sprite,
                             int color, float du, float dv) {
        float wide = 0, high = 0;
        if (sprite != null) {
            wide = Math.min(1, edge(q, 0, 1) / 16);
            high = Math.min(1, edge(q, 1, 2) / 16);
        }
        // the generated corners run clockwise seen from outside; emit them reversed so culling layers keep the outer face
        for (int i = 3; i >= 0; i--) {
            int o = 3 + i * 5;
            float u = q[o + 3] + du, v = q[o + 4] + dv;
            if (sprite != null) {
                u = sprite.getFrameU(i == 1 || i == 2 ? wide : 0);
                v = sprite.getFrameV(i >= 2 ? high : 0);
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
        try (Reader reader = resource.get().getReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            Map<String, Identifier> textures = new HashMap<>();
            for (Map.Entry<String, JsonElement> texture : root.getAsJsonObject("textures").entrySet()) {
                textures.put(texture.getKey(), Identifier.of(texture.getValue().getAsString()));
            }
            List<String> tiles = new ArrayList<>();
            for (JsonElement tile : root.getAsJsonArray("tiles")) {
                tiles.add(tile.getAsString());
            }
            int columns = root.get("columns").getAsInt();
            Map<String, List<Piece>> groups = new HashMap<>();
            for (Map.Entry<String, JsonElement> group : root.getAsJsonObject("groups").entrySet()) {
                List<Piece> pieces = new ArrayList<>();
                for (JsonElement element : group.getValue().getAsJsonArray()) {
                    pieces.add(piece(element.getAsJsonObject()));
                }
                groups.put(group.getKey(), List.copyOf(pieces));
            }
            return Optional.of(new Model(Map.copyOf(textures), Identifier.of(root.get("glow").getAsString()), List.copyOf(tiles),
                columns, (tiles.size() + columns - 1) / columns, Map.copyOf(groups)));
        } catch (Exception e) {
            MiddleEarth.LOGGER.logError("Could not read refinery model " + data, e);
            return Optional.empty();
        }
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
            json.has("tex") ? json.get("tex").getAsString() : "atlas", json.has("tile") ? json.get("tile").getAsInt() : -1,
            json.has("step") ? json.get("step").getAsInt() : 0, List.copyOf(quads));
    }

    private record Piece(float ox, float oy, float oz, float rx, float ry, float rz, String tex, int tile, int step,
                         List<float[]> quads) {
    }

    private record Model(Map<String, Identifier> textures, Identifier glow, List<String> tiles, int columns, int rows,
                         Map<String, List<Piece>> groups) {
    }

    public static class State extends BlockEntityRenderState {
        @Nullable Model model;
        Direction front = Direction.SOUTH;
        float potDy, lidDy, tip, gripDy, fill, chamberGlow, seam, potHeat;
        boolean hasPot = true;
        @Nullable FoundryGlow potGlow;
        int seamRgb;
        @Nullable Heat heat;
        int waterTint = 0xFF3F76E4;
        float ripple;
        boolean stream, potPool, potMetal, pouring, ingotMould, ingotGlow;
        int pileCount;
        int coalCount, coalLight;
        final ItemRenderState coal = new ItemRenderState();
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
