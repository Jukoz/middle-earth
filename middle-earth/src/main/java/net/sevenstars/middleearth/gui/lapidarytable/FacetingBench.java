package net.sevenstars.middleearth.gui.lapidarytable;

import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.block.special.lapidarytable.LapidaryTableBlockEntity;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.items.gems.CutGemItem;
import net.sevenstars.middleearth.item.items.gems.GemCut;
import net.sevenstars.middleearth.recipe.CraftQuality;
import net.sevenstars.middleearth.recipe.lapidary.Faceting;
import net.sevenstars.middleearth.recipe.lapidary.LapidaryEyewear;
import net.sevenstars.middleearth.recipe.lapidary.LapidaryTools;
import net.sevenstars.middleearth.recipe.lapidary.StudyGrade;
import net.sevenstars.middleearth.registries.content.gems.GemTypeRegistry;
import net.sevenstars.middleearth.resources.datas.gems.GemType;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The Faceting half of the Lapidary Table screen. Each facet is a timed run: the player holds to push a
 * marker up the bar and releases to let it fall, keeping it inside a drifting zone. The share of time
 * in the zone is sent to the server as the facet's score, and the gem sprite morphs pixel by pixel
 * from the old cut to the new one as the cut progresses.
 */
@Environment(EnvType.CLIENT)
final class FacetingBench {
    static final int LENS_X = 85;
    static final int LENS_Y = 104;
    static final int LENS_R = 19;
    static final int SLOT_X0 = 74;
    static final int SLOT_X1 = 95;
    static final int SLOT_Y0 = 22;
    static final int SLOT_Y1 = 120;

    private static final long READY_MILLIS = 1000;
    private static final double GRIND_SPEED = 0.5;
    private static final double RESPONSE = 8.0;
    private static final int BAR_HALF = 50;
    private static final int LAP_X = 84;
    private static final int RIM_X0 = 78;
    private static final int RIM_X1 = 91;
    private static final int RIM_Y0 = 23;
    private static final int RIM_Y1 = 119;
    private static final int GEM_X = 85;
    private static final int GEM_Y = 71;
    private static final int PIPS_Y = 131;
    private static final int BAR_Y = 140;
    private static final int SPOUT_X = 90;
    private static final int SPOUT_Y = 34;
    private static final int VESSEL_TOP = 4;
    private static final int VESSEL_BOTTOM = 13;
    private static final float VESSEL_SCALE = 0.8F;
    private static final float VESSEL_CENTRE_Y_MASTERWORK = 7.5F;
    private static final float VESSEL_CENTRE_Y_RELIC = 9F;

    private enum Phase {
        IDLE,
        READY,
        RUNNING,
        SENT
    }

    private final LapidaryScreen screen;
    private final LapidaryScreenHandler handler;
    private final LapidaryParticles particles;
    private final LapidaryGemArt art = new LapidaryGemArt();
    private final MinecraftClient client = MinecraftClient.getInstance();

    private ButtonWidget cutButton;
    private final IconButton[] cutChoices = new IconButton[GemCut.values().length];

    private Phase phase = Phase.IDLE;
    private long phaseStart;
    private int runFacet;
    private double runSeconds;
    private double inZoneSeconds;
    private double marker;
    private double markerSpeed;
    private boolean grindHeld;
    private int lastScore = -1;
    private long lastScoreShown;
    private @Nullable GemCut chosenCut;
    private boolean lastCutActive;
    private boolean showResult;
    private double lastMorph;
    private float gemAngle;
    private float sparkSpawn;
    private float waterSpawn;

    FacetingBench(LapidaryScreen screen, LapidaryParticles particles) {
        this.screen = screen;
        this.handler = screen.getScreenHandler();
        this.particles = particles;
    }

    void init(int x, int y) {
        cutButton = screen.add(ButtonWidget.builder(Text.translatable("gui.middle-earth.lapidary.faceting.cut"),
                button -> pressCut())
            .dimensions(x + LapidaryScreen.PANEL_X + 3, y + 44, 73, 18).build());
        for (GemCut cut : GemCut.values()) {
            cutChoices[cut.ordinal()] = screen.add(new IconButton(0, 0, 18,
                ResourceItemsME.cutGem(cut, GemTypeRegistry.RUBY), Text.translatable(cut.translationKey()),
                () -> chosenCut = cut));
        }
        lastCutActive = handler.isCutActive();
    }

    boolean isBusy() {
        return handler.isCutActive() || phase != Phase.IDLE;
    }

    void release() {
        grindHeld = false;
    }

    void updateButtons(boolean faceting) {
        cutButton.visible = faceting;
        int tier = Faceting.nextTier(handler.getCutGem());
        boolean choosing = faceting && !handler.isCutActive() && tier > 0;
        List<GemCut> cuts = choosing ? Faceting.cutsOfTier(tier) : List.of();
        if (chosenCut != null && !cuts.contains(chosenCut)) {
            chosenCut = null;
        }
        RegistryKey<GemType> type = cutGemType();
        int rowX = screen.left() + LapidaryScreen.PANEL_X + 40 - cuts.size() * 18 / 2;
        for (IconButton button : cutChoices) {
            button.visible = false;
        }
        for (int i = 0; i < cuts.size(); i++) {
            GemCut cut = cuts.get(i);
            IconButton button = cutChoices[cut.ordinal()];
            button.visible = true;
            button.active = cut != chosenCut;
            button.setX(rowX + i * 18 - (cuts.size() % 2 == 0 && i < cuts.size() / 2 ? 1 : 0));
            button.setY(screen.top() + 66);
            if (type != null) {
                button.setIcon(ResourceItemsME.cutGem(cut, type));
            }
        }
    }

    private @Nullable RegistryKey<GemType> cutGemType() {
        return handler.getCutGem().get(DataComponentTypesME.GEM_TYPE);
    }

    private @Nullable StudyGrade cutGrade() {
        return handler.getCutGem().get(DataComponentTypesME.STUDY_GRADE);
    }

    private double eyewearEase() {
        return client.player != null ? LapidaryEyewear.ease(client.player) : 0;
    }

    private Faceting.Zone zone(int facet, double seconds) {
        return Faceting.zone(handler.getCut(), facet, cutGrade(), eyewearEase(), seconds);
    }

    private void pressCut() {
        if (!handler.isCutActive()) {
            if (chosenCut != null) {
                screen.click(LapidaryScreenHandler.START_CUT + chosenCut.ordinal());
            }
        } else if (phase == Phase.IDLE && !handler.isFacetRunning()) {
            phase = Phase.READY;
            phaseStart = Util.getMeasuringTimeMs();
            runFacet = handler.getFacet();
            marker = 0.5;
            markerSpeed = 0;
            runSeconds = 0;
            inZoneSeconds = 0;
        }
    }

    void tick() {
        boolean active = handler.isCutActive();
        if (lastCutActive && !active) {
            for (int i = 0; i < 16; i++) {
                particles.radial(GEM_X - LapidaryScreen.BOARD_X, GEM_Y - LapidaryScreen.BOARD_Y, 15, 25,
                    0.4F + particles.random.nextFloat() * 0.3F, 2, 1, 0xFFFFFFFF);
            }
            showResult = true;
            phase = Phase.IDLE;
            chosenCut = null;
        }
        lastCutActive = active;
        if (handler.getCutGem().isEmpty()) {
            showResult = false;
        }
        if (phase == Phase.SENT && (handler.getFacet() != runFacet || !active
            || Util.getMeasuringTimeMs() - phaseStart > 3000)) {
            phase = Phase.IDLE;
        }
        if (active) {
            cutButton.setMessage(Text.translatable("gui.middle-earth.lapidary.faceting.grind"));
            cutButton.active = phase == Phase.IDLE && !handler.isFacetRunning();
        } else {
            cutButton.setMessage(Text.translatable("gui.middle-earth.lapidary.faceting.cut"));
            cutButton.active = chosenCut != null && handler.hasWater() && client.player != null
                && LapidaryTableBlockEntity.canPay(client.player, chosenCut);
        }
    }

    void frame(float seconds) {
        updateFacet(seconds);
        updateGrinding(seconds);
    }

    /** Eases the marker toward the held/released speed and banks the time spent inside the zone. */
    private void updateFacet(float seconds) {
        long now = Util.getMeasuringTimeMs();
        if (phase == Phase.READY && now - phaseStart >= READY_MILLIS) {
            phase = Phase.RUNNING;
            phaseStart = now;
            screen.click(LapidaryScreenHandler.FACET_BEGIN);
        }
        if (phase != Phase.RUNNING) {
            return;
        }
        double dt = Math.min(seconds, Faceting.FACET_SECONDS - runSeconds);
        double target = grindHeld ? GRIND_SPEED : -GRIND_SPEED;
        markerSpeed += (target - markerSpeed) * (1 - Math.exp(-RESPONSE * dt));
        marker += markerSpeed * dt;
        if (marker <= 0 || marker >= 1) {
            marker = MathHelper.clamp(marker, 0, 1);
            markerSpeed = 0;
        }
        runSeconds += dt;
        if (zone(runFacet, runSeconds).contains(marker)) {
            inZoneSeconds += dt;
        }
        if (runSeconds >= Faceting.FACET_SECONDS) {
            lastScore = (int) Math.round(100 * inZoneSeconds / runSeconds);
            lastScoreShown = now;
            phase = Phase.SENT;
            phaseStart = now;
            grindHeld = false;
            screen.click(LapidaryScreenHandler.FACET_RESULT + MathHelper.clamp(lastScore, 0, 100));
        }
    }

    private void updateGrinding(float seconds) {
        if (!handler.isCutActive()) {
            return;
        }
        int facets = Faceting.facets(handler.getCut().tier());
        int facet = phase == Phase.IDLE ? handler.getFacet() : runFacet;
        float target = facet * 360.0F / facets;
        gemAngle += (target - gemAngle) * (1 - (float) Math.exp(-6 * seconds));
        if (phase != Phase.RUNNING) {
            return;
        }
        boolean inZone = zone(runFacet, runSeconds).contains(marker);
        if (handler.getPumpTier() > 0) {
            pumpWater(seconds);
        }
        sparkSpawn += seconds * (inZone ? 40 : 10);
        int[][] palette = art.palette(art.art(handler.getCutGem()));
        while (sparkSpawn >= 1) {
            sparkSpawn -= 1;
            float px = GEM_X - LapidaryScreen.BOARD_X + particles.random.nextFloat() * 6 - 3;
            float py = GEM_Y - LapidaryScreen.BOARD_Y - 5;
            float vx = (particles.random.nextFloat() * 2 - 1) * 18;
            float vy = -20 - particles.random.nextFloat() * 45;
            float life = 0.3F + particles.random.nextFloat() * 0.35F;
            if (particles.random.nextFloat() < 0.35F) {
                particles.spawn(px, py, vx, vy, life, 1, 1, 0xC0BFD8EA);
                continue;
            }
            boolean sparkle = inZone && particles.random.nextBoolean();
            int[] colors = sparkle ? palette[0] : palette[1];
            int color = 0xFF000000 | colors[particles.random.nextInt(colors.length)];
            if (sparkle && particles.random.nextInt(4) == 0) {
                particles.spawn(px, py, vx, vy, life * 0.8F, 4, 1, color).sprite = LapidaryParticles.GLINT;
            } else {
                particles.spawn(px, py, vx, vy, life, sparkle ? 2 : 1, 1, color);
            }
        }
    }

    private void pumpWater(float seconds) {
        waterSpawn += seconds * 45;
        while (waterSpawn >= 1) {
            waterSpawn -= 1;
            LapidaryParticles.Particle p = particles.spawn(SPOUT_X - LapidaryScreen.BOARD_X,
                SPOUT_Y - LapidaryScreen.BOARD_Y + particles.random.nextFloat() * 2 - 1,
                -40 - particles.random.nextFloat() * 25, particles.random.nextFloat() * 4 - 2,
                0.25F + particles.random.nextFloat() * 0.2F, particles.random.nextInt(3) == 0 ? 2 : 1, 1,
                particles.random.nextBoolean() ? 0xD08CC4EC : 0xC0D6ECFA);
            p.gravity = -120;
            p.inSlot = true;
        }
    }

    void drawBackground(DrawContext context, int x, int y) {
        drawUpgrades(context, x, y);
        if (handler.getSlot(3).getStack().isEmpty()) {
            if (handler.getPumpTier() > 0) {
                drawWaterMeter(context, x, y);
            } else {
                context.drawItem(new ItemStack(Items.WATER_BUCKET), x + LapidaryScreenHandler.FACET_WATER_X,
                    y + LapidaryScreenHandler.GEM_SLOT_Y);
                context.fill(x + LapidaryScreenHandler.FACET_WATER_X, y + LapidaryScreenHandler.GEM_SLOT_Y,
                    x + LapidaryScreenHandler.FACET_WATER_X + 16, y + LapidaryScreenHandler.GEM_SLOT_Y + 16,
                    0xAA8B8B8B);
            }
        }
        drawBoard(context, x, y);
    }

    private void drawUpgrades(DrawContext context, int x, int y) {
        int wheel = handler.getUpgradeTier(LapidaryTools.Slot.WHEEL);
        int lenses = handler.getUpgradeTier(LapidaryTools.Slot.LENSES);
        int lamp = handler.getUpgradeTier(LapidaryTools.Slot.LAMP);
        int pump = handler.getPumpTier();
        drawPiece(context, x, y, LapidaryBoardSprites.WHEEL[wheel]);
        drawPiece(context, x, y, LapidaryBoardSprites.LENSES[lenses]);
        drawPiece(context, x, y, LapidaryBoardSprites.LENS_PATCH[lenses * 3 + wheel]);
        if (lamp > 0) {
            drawPiece(context, x, y, LapidaryBoardSprites.LAMP[lamp]);
            drawPiece(context, x, y, LapidaryBoardSprites.LAMP_PATCH[(lamp * 3 + wheel) * 3 + lenses]);
        }
        if (pump > 0) {
            drawPiece(context, x, y, LapidaryBoardSprites.PUMP[pump]);
            drawPiece(context, x, y, LapidaryBoardSprites.PUMP_PATCH[((pump * 3 + wheel) * 3 + lenses) * 3 + lamp]);
        }
    }

    private static void drawPiece(DrawContext context, int x, int y, int @Nullable [] piece) {
        if (piece != null) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, LapidaryScreen.BACKGROUND_FACETING, x + piece[4],
                y + piece[5], piece[0], piece[1], piece[2], piece[3], LapidaryBoardSprites.TEXTURE_WIDTH,
                LapidaryBoardSprites.TEXTURE_HEIGHT);
        }
    }

    private void drawWaterMeter(DrawContext context, int x, int y) {
        boolean relic = handler.getPumpTier() == 2;
        int[] vessel = LapidaryBoardSprites.VESSELS[relic ? 2 : 0];
        int[] water = LapidaryBoardSprites.VESSELS[relic ? 3 : 1];
        int sx = x + LapidaryScreenHandler.FACET_WATER_X;
        int sy = y + LapidaryScreenHandler.GEM_SLOT_Y;
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(sx + 8, sy + 8);
        context.getMatrices().scale(VESSEL_SCALE, VESSEL_SCALE);
        context.getMatrices().translate(-8, -(relic ? VESSEL_CENTRE_Y_RELIC : VESSEL_CENTRE_Y_MASTERWORK));
        context.drawTexture(RenderPipelines.GUI_TEXTURED, LapidaryScreen.BACKGROUND_FACETING, 0, 0, vessel[0],
            vessel[1], 16, 16, LapidaryBoardSprites.TEXTURE_WIDTH, LapidaryBoardSprites.TEXTURE_HEIGHT);
        int capacity = Math.max(1, handler.getWaterCapacity());
        int rows = Math.round((VESSEL_BOTTOM - VESSEL_TOP + 1) * (float) Math.min(handler.getWater(), capacity)
            / capacity);
        if (rows > 0) {
            int top = VESSEL_BOTTOM + 1 - rows;
            context.drawTexture(RenderPipelines.GUI_TEXTURED, LapidaryScreen.BACKGROUND_FACETING, 0, top, water[0],
                water[1] + top, 16, rows, LapidaryBoardSprites.TEXTURE_WIDTH, LapidaryBoardSprites.TEXTURE_HEIGHT);
        }
        context.getMatrices().popMatrix();
    }

    private void drawBoard(DrawContext context, int x, int y) {
        int cx = x + LAP_X;
        long now = Util.getMeasuringTimeMs();
        if (phase == Phase.RUNNING) {
            drawSpinningRim(context, x, y, now);
        }
        ItemStack gem = handler.getCutGem();
        RegistryKey<GemType> type = cutGemType();
        boolean active = handler.isCutActive();
        ItemStack shown = type != null && active ? ResourceItemsME.cutGem(handler.getCut(), type) : gem;
        if (!active) {
            lastMorph = 0;
            gemAngle = 0;
            if (!shown.isEmpty()) {
                context.drawItem(shown, x + GEM_X - 8, y + GEM_Y - 8);
            }
            particles.draw(context, x + LapidaryScreen.BOARD_X, y + LapidaryScreen.BOARD_Y, x, y, true);
            return;
        }
        drawGrindingGem(context, x, y, gem, shown);
        particles.draw(context, x + LapidaryScreen.BOARD_X, y + LapidaryScreen.BOARD_Y, x, y, true);
        GemCut cut = handler.getCut();
        int facets = Faceting.facets(cut.tier());
        int done = handler.getFacet();
        int pipsX = cx - (facets * 11 - 5) / 2 + 3;
        for (int i = 0; i < facets; i++) {
            boolean current = i == done && phase != Phase.IDLE;
            LapidaryDrawing.drawPip(context, pipsX + i * 11, y + PIPS_Y,
                i < done ? 0xFFC98A10 : current ? 0xFFFFF2B0 : 0, 0xFF2A1E12);
        }

        int left = cx - BAR_HALF;
        int right = cx + BAR_HALF;
        int top = y + BAR_Y;
        context.fill(left - 1, top - 1, right + 1, top + 9, 0xFF000000);
        context.fill(left, top, right, top + 8, 0xFF3A3028);
        Faceting.Zone zone = zone(phase == Phase.IDLE ? done : runFacet, phase == Phase.RUNNING ? runSeconds : 0);
        int zoneLeft = left + (int) Math.round((zone.center() - zone.halfWidth()) * BAR_HALF * 2);
        int zoneRight = left + (int) Math.round((zone.center() + zone.halfWidth()) * BAR_HALF * 2);
        boolean inZone = zone.contains(marker);
        context.fill(zoneLeft, top, zoneRight, top + 8, phase == Phase.RUNNING && inZone ? 0xFF6FCF5A : 0xFF3F8A34);
        if (phase == Phase.READY || phase == Phase.RUNNING) {
            int mx = left + (int) Math.round(marker * BAR_HALF * 2);
            context.fill(mx - 1, top - 3, mx + 1, top + 11, inZone ? 0xFFFFE070 : 0xFFFFFFFF);
        }
        if (phase == Phase.RUNNING) {
            int length = (int) Math.round((1 - runSeconds / Faceting.FACET_SECONDS) * BAR_HALF * 2);
            context.fill(left, top + 10, left + length, top + 11, 0xFFFFD27A);
        }

        Text status = null;
        if (phase == Phase.READY) {
            status = Text.translatable("gui.middle-earth.lapidary.faceting.ready");
        } else if (lastScore >= 0 && now - lastScoreShown < 1500) {
            status = Text.literal(lastScore + "%");
        }
        if (status != null) {
            context.drawCenteredTextWithShadow(screen.getTextRenderer(), status, cx, top + 14, 0xFFFFFFFF);
        }
    }

    /** Streaks scrolling down the grinding wheel's edge, faded toward its ends to read as a curved rim. */
    private static void drawSpinningRim(DrawContext context, int x, int y, long now) {
        int length = RIM_Y1 - RIM_Y0;
        int offset = (int) (length - now * 60 / 1000 % length);
        for (int k = 0; k < 18; k++) {
            int ry = (k * 37 + offset) % length;
            int rx = RIM_X0 + 1 + (k * 7) % (RIM_X1 - RIM_X0 - 2);
            double t = (ry + 0.5) / length * 2 - 1;
            int alpha = (int) (Math.sqrt(Math.max(0, 1 - t * t)) * (k % 2 == 0 ? 150 : 90));
            int color = k % 2 == 0 ? 0x161616 : 0xC8C4C0;
            context.fill(x + rx, y + RIM_Y0 + ry, x + rx + 1, y + RIM_Y0 + ry + 2, (alpha << 24) | color);
        }
    }

    private double cutProgress() {
        int facets = Faceting.facets(handler.getCut().tier());
        double current = switch (phase) {
            case RUNNING -> runSeconds / Faceting.FACET_SECONDS;
            case SENT -> 1;
            default -> 0;
        };
        return MathHelper.clamp((handler.getFacet() + current) / facets, 0, 1);
    }

    /** The cut progress at which a sprite pixel turns: edge pixels first, with hashed jitter. */
    private static double pixelTurn(int px, int py) {
        double hash = MathHelper.fractionalPart(Math.sin(px * 12.9898 + py * 78.233) * 43758.5453);
        double outside = Math.hypot(px - 7.5, py - 7.5) / 10.61;
        return 0.02 + 0.96 * (0.4 * hash + 0.6 * (1 - outside));
    }

    private void drawGrindingGem(DrawContext context, int x, int y, ItemStack from, ItemStack to) {
        int[] oldArt = art.art(from);
        int[] newArt = art.art(to);
        if (oldArt == null || newArt == null) {
            context.drawItem(cutProgress() >= 1 ? to : from, x + GEM_X - 8, y + GEM_Y - 8);
            return;
        }
        double progress = cutProgress();
        double radians = Math.toRadians(gemAngle + (phase == Phase.RUNNING ? Math.sin(runSeconds * 18) * 2.5 : 0));
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x + GEM_X, y + GEM_Y);
        context.getMatrices().rotate((float) radians);
        for (int py = 0; py < 16; py++) {
            for (int px = 0; px < 16; px++) {
                int i = py * 16 + px;
                double turn = pixelTurn(px, py);
                boolean turned = progress >= turn;
                int color = turned ? newArt[i] : oldArt[i];
                if (turned && lastMorph < turn && progress > lastMorph && (oldArt[i] >>> 24) > 16
                    && oldArt[i] != newArt[i]) {
                    float ox = px - 7.5F;
                    float oy = py - 7.5F;
                    dust(GEM_X - LapidaryScreen.BOARD_X + ox * cos - oy * sin,
                        GEM_Y - LapidaryScreen.BOARD_Y + ox * sin + oy * cos, oldArt[i]);
                }
                if ((color >>> 24) > 16) {
                    context.fill(px - 8, py - 8, px - 7, py - 7, color);
                }
            }
        }
        context.getMatrices().popMatrix();
        lastMorph = progress;
    }

    private void dust(float bx, float by, int color) {
        particles.spawn(bx, by, (particles.random.nextFloat() * 2 - 1) * 12, -15 - particles.random.nextFloat() * 30,
            0.5F + particles.random.nextFloat() * 0.4F, 1, 1, 0xFF000000 | color);
    }

    void drawPanel(DrawContext context) {
        int px = LapidaryScreen.PANEL_X + 5;
        int line = 90;
        ItemStack gem = handler.getCutGem();
        if (gem.isEmpty()) {
            screen.wrapped(context, Text.translatable("gui.middle-earth.lapidary.faceting.place_gem"), px, line,
                LapidaryScreen.INK_DIM);
            return;
        }
        if (handler.isCutActive()) {
            drawCutProgress(context, px);
            return;
        }
        if (showResult && gem.contains(DataComponentTypesME.GEM_QUALITY)) {
            CraftQuality quality = CraftQuality.of(Faceting.quality(gem));
            screen.wrapped(context, Text.translatable("gui.middle-earth.lapidary.faceting.done",
                Text.translatable(quality.translationKey())), px, line, qualityInk(quality));
            return;
        }
        int tier = Faceting.nextTier(gem);
        if (tier == 0) {
            boolean raw = !(gem.getItem() instanceof CutGemItem);
            screen.wrapped(context, Text.translatable(raw ? "gui.middle-earth.lapidary.faceting.unstudied"
                : "gui.middle-earth.lapidary.faceting.final"), px, line, LapidaryScreen.INK_BAD);
            return;
        }
        line = screen.wrapped(context, chosenCut != null ? Text.translatable(chosenCut.translationKey())
            : Text.translatable("gui.middle-earth.lapidary.faceting.choose", tier),
            px, line, chosenCut != null ? LapidaryScreen.INK : LapidaryScreen.INK_DIM);
        context.drawText(screen.getTextRenderer(), Text.translatable("gui.middle-earth.lapidary.faceting.facets",
            Faceting.facets(tier)), px, line, LapidaryScreen.INK_DIM, false);
        line += 12;
        if (chosenCut != null && client.player != null) {
            screen.drawCost(context, LapidaryTableBlockEntity.levelCost(chosenCut),
                LapidaryTableBlockEntity.canPay(client.player, chosenCut), px, line);
            line += 12;
        }
        if (!handler.hasWater()) {
            context.drawText(screen.getTextRenderer(), Text.translatable("gui.middle-earth.lapidary.faceting.water"),
                px, line, LapidaryScreen.INK_BAD, false);
            line += 12;
        }
        CraftQuality cap = CraftQuality.of(handler.getBenchCap());
        context.drawText(screen.getTextRenderer(), Text.translatable("gui.middle-earth.lapidary.faceting.cap"), px,
            line, LapidaryScreen.INK_DIM, false);
        context.drawText(screen.getTextRenderer(), Text.translatable(cap.translationKey()), px, line + 10,
            qualityInk(cap), false);
    }

    private void drawCutProgress(DrawContext context, int px) {
        GemCut cut = handler.getCut();
        int facets = Faceting.facets(cut.tier());
        int done = handler.getFacet();
        int line = screen.wrapped(context, Text.translatable(cut.translationKey()), px, 68, LapidaryScreen.INK);
        context.drawText(screen.getTextRenderer(), Text.translatable("gui.middle-earth.lapidary.faceting.facet",
            Math.min(done + 1, facets), facets), px, line, LapidaryScreen.INK, false);
        line += 10;
        if (done > 0) {
            int average = Math.round(handler.getScoreSum() / (float) done);
            CraftQuality quality = CraftQuality.of(Math.min(average, handler.getBenchCap()));
            context.drawText(screen.getTextRenderer(), Text.translatable("gui.middle-earth.lapidary.faceting.score",
                average), px, line, LapidaryScreen.INK, false);
            line += 10;
            context.drawText(screen.getTextRenderer(), Text.translatable(quality.translationKey()), px, line,
                qualityInk(quality), false);
            line += 10;
        }
        screen.wrapped(context, Text.translatable("gui.middle-earth.lapidary.faceting.hold"), px, line + 3,
            LapidaryScreen.INK_DIM);
    }

    private static int qualityInk(CraftQuality quality) {
        return switch (quality) {
            case MUNDANE -> 0xFF5E5E5E;
            case FINE -> 0xFF2F7A2F;
            case EXCEPTIONAL -> 0xFF1F6F7A;
            case MASTERWORK -> 0xFF7A2F8A;
            case RELIC -> 0xFFA86E08;
            case LEGENDARY -> 0xFFB8400F;
        };
    }

    void drawTooltips(DrawContext context, int mouseX, int mouseY) {
        if (handler.getPumpTier() > 0 && handler.getSlot(3).getStack().isEmpty() && overWaterSlot(mouseX, mouseY)) {
            context.drawTooltip(screen.getTextRenderer(), List.of(
                Text.translatable("gui.middle-earth.lapidary.faceting.basin", handler.getWater(),
                    handler.getWaterCapacity()),
                Text.translatable("gui.middle-earth.lapidary.faceting.basin.fill").formatted(Formatting.GRAY)),
                mouseX, mouseY);
        }
    }

    private boolean overWaterSlot(int mouseX, int mouseY) {
        int sx = screen.left() + LapidaryScreenHandler.FACET_WATER_X;
        int sy = screen.top() + LapidaryScreenHandler.GEM_SLOT_Y;
        return mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16;
    }

    private boolean overBoard(double mouseX, double mouseY) {
        int x = screen.left();
        int y = screen.top();
        return mouseX >= x + 4 && mouseX < x + 162 && mouseY >= y + 15 && mouseY < y + 166;
    }

    private boolean grinding() {
        return phase == Phase.READY || phase == Phase.RUNNING;
    }

    boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && grinding() && overBoard(mouseX, mouseY)) {
            grindHeld = true;
            return true;
        }
        return false;
    }

    boolean mouseReleased(int button) {
        if (button == 0 && grindHeld) {
            grindHeld = false;
            return true;
        }
        return false;
    }

    /** Space grinds; it is swallowed even when idle so it does not reach other widgets. */
    boolean keyPressed(int keyCode) {
        if (keyCode != GLFW.GLFW_KEY_SPACE) {
            return false;
        }
        if (grinding()) {
            grindHeld = true;
        }
        return true;
    }

    boolean keyReleased(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_SPACE && grindHeld) {
            grindHeld = false;
            return true;
        }
        return false;
    }
}
