package net.sevenstars.middleearth.gui.appearance;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.appearance.AppearanceClient;
import net.sevenstars.middleearth.client.appearance.HairPalettes;
import net.sevenstars.middleearth.client.appearance.HeightUnits;
import net.sevenstars.middleearth.entity.appearance.AppearanceOptions;
import net.sevenstars.middleearth.entity.appearance.AppearanceSlot;
import net.sevenstars.middleearth.entity.appearance.PlayerAppearance;
import net.sevenstars.middleearth.gui.utils.CycledSelectionButtonType;
import net.sevenstars.middleearth.gui.utils.widgets.CustomWidget;
import net.sevenstars.middleearth.gui.utils.widgets.CycledSelectionWidget;
import net.sevenstars.middleearth.network.packets.client2server.PacketSetAppearance;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * The customisation screen: the character turning in a window on the left, with height and a randomise button
 * under it, and on the right a row per choice (own skin or NPC skin, male or female, then every NPC layer), each
 * cycled with arrows through what the race's NPCs can have. Opened after onboarding and by the race kits and the
 * mirror. The look being chosen shows on the player in the world while this is open; Apply sends it to the server.
 * In onboarding, Apply also finishes onboarding: the race, faction, origin and spawn teleport are only sent then.
 * Hair colour and adornments are one palette split over two rows. The panel is sized to its rows and shrinks to
 * fit small windows and large GUI scales.
 */
@Environment(EnvType.CLIENT)
public class AppearanceScreen extends Screen {
    private static final String KEY = "screen." + MiddleEarth.MOD_ID + ".appearance";
    private static final Identifier BUTTONS = Identifier.of(MiddleEarth.MOD_ID, "textures/gui/faction_selection_buttons.png");
    private static final Identifier PREVIEW_BUTTONS = Identifier.of(MiddleEarth.MOD_ID, "textures/gui/widget/npc_preview_widget.png");
    /** The onboarding panel, drawn nine-sliced at whatever size the rows need. */
    private static final Identifier PANEL = Identifier.of(MiddleEarth.MOD_ID, "textures/gui/faction_selection.png");
    private static final int PANEL_TW = 169, PANEL_TH = 207, CORNER = 4, EDGE_U = 8, EDGE_V = 100;
    private static final int PREVIEW_X = 8, PREVIEW_Y = 18, PREVIEW_W = 96, PREVIEW_H = 140;
    private static final int COLUMN_X = 112, COLUMN_W = 190, LABEL_W = 64, ROW_Y = 18, ROW_STEP = 21, ROWS = 10;
    private static final int BUTTON_W = 52, BUTTON_H = 18, SCREEN_MARGIN = 4, UNITS_W = 20;
    private static final int TEXT_COLOR = 0xFF000000, GREYED = 0xFF7A7A7A, FILL = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, SHADE = 0xFF555555;
    private static final float FRONT = 180, SPIN = 24, STEP = 30;
    private static final Quaternionf VIEW = new Quaternionf().rotationXYZ(0.12F, 0, (float) Math.PI);
    private static final String[] PREFIXES = {"body_", "head_", "eye_", "eyebrow_", "ear_", "nose_", "scar_", "feet_", "hair_", "beard_"};

    /** Sends the onboarding choices together with the look, the teleport last. */
    @FunctionalInterface
    public interface Finish {
        void send(PlayerAppearance look);
    }

    @Nullable private static AppearanceScreen pendingReopen;

    private final Identifier raceId;
    private boolean onboarding;
    @Nullable private Finish finish;
    private boolean mandatory;
    private AppearanceOptions options;
    @Nullable private Race race;
    private PlayerAppearance look;
    @Nullable private HairPalettes palettes;
    private final List<Row> rows = new ArrayList<>();
    private ButtonWidget applyButton, cancelButton, randomButton, unitsButton, turnLeft, turnRight, turnReset;
    private HeightSlider heightSlider;
    @Nullable private float[] heightRange;
    private int x, y, panelW, panelH;
    private float scale = 1;
    private float angle = FRONT;
    private boolean spinning = true;
    private long lastFrame;

    /** Opens the screen on the client's own thread (it is asked for from the network thread). */
    public static void open(String race, boolean onboarding) {
        MinecraftClient client = MinecraftClient.getInstance();
        Identifier id = Identifier.tryParse(race);
        if (id != null) {
            client.execute(() -> client.setScreen(new AppearanceScreen(id, onboarding)));
        }
    }

    public AppearanceScreen(Identifier raceId, boolean onboarding) {
        super(Text.translatable(KEY));
        this.raceId = raceId;
        this.onboarding = onboarding;
    }

    /** The last onboarding step; none of the onboarding choices reach the server until Apply. */
    public AppearanceScreen(Identifier raceId, Finish finish, boolean mandatory) {
        this(raceId, true);
        this.finish = finish;
        this.mandatory = mandatory;
    }

    /** Brings a mandatory onboarding screen back once the pause menu its Esc opened is gone. */
    public static void tickPendingReopen(MinecraftClient client) {
        if (pendingReopen == null) {
            return;
        }
        if (client.player == null) {
            pendingReopen = null;
        } else if (client.currentScreen == null) {
            client.setScreen(pendingReopen);
            pendingReopen = null;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        if (options == null && client != null && client.world != null) {
            options = AppearanceOptions.of(client.world, raceId);
            race = RaceLookup.getRace(client.world, raceId);
            PlayerAppearance current = onboarding || client.player == null ? null : PlayerAppearance.of(client.player);
            look = current != null ? options.normalise(current) : roll(true);
            if (look == null) {
                look = new PlayerAppearance(true, false, java.util.Map.of(), 0F);
            }
            fixHeight();
            palettes = new HairPalettes(new ArrayList<>(client.world.getRegistryManager().getOrThrow(DynamicRegistriesME.HAIR_MATERIAL).getIds()));
        }
        AppearanceClient.setPreview(look);
        rows.clear();
        rows.add(new Row("skin_mode", by -> set(look.withOwnSkin(!look.ownSkin())),
            () -> Text.translatable(KEY + (look.ownSkin() ? ".own_skin" : ".npc_skin")), () -> true));
        rows.add(new Row("sex", by -> set(look.withFemale(!look.female())),
            () -> Text.translatable(KEY + (look.female() ? ".female" : ".male")),
            () -> options.hasCategory(EntityCategories.MALE) && options.hasCategory(EntityCategories.FEMALE)));
        for (AppearanceSlot slot : AppearanceSlot.values()) {
            if (slot == AppearanceSlot.HAIR_COLOUR) {
                rows.add(new Row("hair_colour", this::cycleColour, this::colourName, () -> hairColours().size() > 1));
                rows.add(new Row("adornments", this::cycleAdornment, this::adornmentName, this::adornable).keepValue());
            } else {
                rows.add(new Row(slot.key(), by -> cycle(slot, by), () -> valueName(look.get(slot)), () -> choices(slot).size() > 1));
            }
        }
        for (Row row : rows) {
            row.widget.getButtons().forEach(this::addDrawableChild);
        }

        int columns = (rows.size() + ROWS - 1) / ROWS;
        int rowsBottom = ROW_Y + Math.min(rows.size(), ROWS) * ROW_STEP;
        int previewBottom = PREVIEW_Y + PREVIEW_H + 4 + 33 + 18;
        int footOffset = Math.max(rowsBottom, previewBottom) + 4;
        panelW = COLUMN_X + columns * COLUMN_W + 4;
        panelH = footOffset + BUTTON_H + 8;
        scale = Math.min(1F, Math.min((width - 2F * SCREEN_MARGIN) / panelW, (height - 2F * SCREEN_MARGIN) / panelH));
        x = Math.round((width / scale - panelW) / 2F);
        y = Math.round((height / scale - panelH) / 2F);

        int footY = y + footOffset;
        applyButton = addDrawableChild(ButtonWidget.builder(Text.translatable(KEY + ".apply"), b -> apply())
            .dimensions(x + panelW - 8 - BUTTON_W, footY, BUTTON_W, BUTTON_H).build());
        cancelButton = addDrawableChild(ButtonWidget.builder(Text.translatable(KEY + ".cancel"), b -> close())
            .dimensions(x + panelW - 16 - BUTTON_W * 2, footY, BUTTON_W, BUTTON_H).build());
        cancelButton.visible = !onboarding;

        int turnY = y + PREVIEW_Y + PREVIEW_H + 4;
        int centre = x + PREVIEW_X + PREVIEW_W / 2;
        turnLeft = addDrawableChild(ButtonWidget.builder(Text.translatable(KEY + ".turn_left"), b -> turn(STEP))
            .dimensions(centre - 5 - 14, turnY, 14, 9).build());
        turnReset = addDrawableChild(ButtonWidget.builder(Text.translatable(KEY + ".turn_reset"), b -> {
            angle = FRONT;
            spinning = true;
        }).dimensions(centre - 3, turnY + 2, 6, 6).build());
        turnRight = addDrawableChild(ButtonWidget.builder(Text.translatable(KEY + ".turn_right"), b -> turn(-STEP))
            .dimensions(centre + 5, turnY, 14, 9).build());

        heightSlider = addDrawableChild(new HeightSlider(x + PREVIEW_X, turnY + 13, PREVIEW_W - UNITS_W - 2, 16));
        unitsButton = addDrawableChild(ButtonWidget.builder(unitsLabel(), b -> {
            HeightUnits.toggle();
            b.setMessage(unitsLabel());
            heightSlider.sync();
        }).dimensions(x + PREVIEW_X + PREVIEW_W - UNITS_W, turnY + 13, UNITS_W, 16).build());
        randomButton = addDrawableChild(ButtonWidget.builder(Text.translatable(KEY + ".randomise"), b -> {
            PlayerAppearance rolled = roll(look.ownSkin());
            if (rolled != null) {
                set(rolled);
            }
        }).dimensions(x + PREVIEW_X, turnY + 33, PREVIEW_W, 18).build());
    }

    @Nullable
    private PlayerAppearance roll(boolean ownSkin) {
        if (race == null || options == null) {
            return null;
        }
        EntityCategories category = look == null ? EntityCategories.MALE : look.category();
        return options.randomise(race, category, ownSkin, Random.create());
    }

    private List<Identifier> choices(AppearanceSlot slot) {
        return options.choices(look.category(), slot, look.ownSkin());
    }

    private void cycle(AppearanceSlot slot, int by) {
        List<Identifier> list = choices(slot);
        if (list.size() < 2) {
            return;
        }
        int at = Math.max(0, list.indexOf(look.get(slot)));
        set(look.with(slot, list.get(Math.floorMod(at + by, list.size()))));
    }

    /** The hair colours on offer, darkest first; null first when hair colour can be left off. */
    private List<String> hairColours() {
        List<String> out = new ArrayList<>();
        boolean none = false;
        for (Identifier id : choices(AppearanceSlot.HAIR_COLOUR)) {
            if (id == null) {
                none = true;
            } else if (!out.contains(AppearanceOptions.hairColour(id))) {
                out.add(AppearanceOptions.hairColour(id));
            }
        }
        if (palettes != null) {
            HairPalettes known = palettes;
            out.sort(Comparator.comparingDouble((String c) -> known.brightness(c)).thenComparing(c -> c));
        }
        if (none) {
            out.add(0, null);
        }
        return out;
    }

    private List<Identifier> withColour(String colour) {
        List<Identifier> out = new ArrayList<>();
        for (Identifier id : choices(AppearanceSlot.HAIR_COLOUR)) {
            if (id != null && AppearanceOptions.hairColour(id).equals(colour)) {
                out.add(id);
            }
        }
        return out;
    }

    /** A new colour keeps the adornment chosen, where that colour comes with it. */
    private void cycleColour(int by) {
        List<String> colours = hairColours();
        if (colours.size() < 2) {
            return;
        }
        Identifier current = look.get(AppearanceSlot.HAIR_COLOUR);
        int at = Math.max(0, colours.indexOf(current == null ? null : AppearanceOptions.hairColour(current)));
        String next = colours.get(Math.floorMod(at + by, colours.size()));
        if (next == null) {
            set(look.with(AppearanceSlot.HAIR_COLOUR, null));
            return;
        }
        List<Identifier> same = withColour(next);
        String adornment = current == null ? "" : AppearanceOptions.hairAdornment(current);
        Identifier pick = same.stream().filter(id -> AppearanceOptions.hairAdornment(id).equals(adornment)).findFirst().orElse(same.get(0));
        set(look.with(AppearanceSlot.HAIR_COLOUR, pick));
    }

    private void cycleAdornment(int by) {
        Identifier current = look.get(AppearanceSlot.HAIR_COLOUR);
        if (current == null) {
            return;
        }
        List<Identifier> same = withColour(AppearanceOptions.hairColour(current));
        if (same.size() < 2) {
            return;
        }
        int at = Math.max(0, same.indexOf(current));
        set(look.with(AppearanceSlot.HAIR_COLOUR, same.get(Math.floorMod(at + by, same.size()))));
    }

    /** Adornments can be changed only while the chosen hair or beard style has any to show. */
    private boolean adornable() {
        Identifier current = look.get(AppearanceSlot.HAIR_COLOUR);
        if (current == null || withColour(AppearanceOptions.hairColour(current)).size() < 2) {
            return false;
        }
        return palettes == null || palettes.adorned(look.get(AppearanceSlot.HAIR)) || palettes.adorned(look.get(AppearanceSlot.BEARD));
    }

    private MutableText colourName() {
        Identifier current = look.get(AppearanceSlot.HAIR_COLOUR);
        if (current == null) {
            return Text.translatable(KEY + ".none");
        }
        String colour = AppearanceOptions.hairColour(current);
        return Text.translatableWithFallback(KEY + ".hair_colour." + colour, words(colour));
    }

    private MutableText adornmentName() {
        Identifier current = look.get(AppearanceSlot.HAIR_COLOUR);
        String adornment = current == null ? "" : AppearanceOptions.hairAdornment(current);
        if (adornment.isEmpty()) {
            return Text.literal("-");
        }
        return Text.translatableWithFallback(KEY + ".adornment." + adornment, words(adornment));
    }

    private static String words(String path) {
        String words = path.replace('_', ' ');
        return words.isEmpty() ? path : words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
    }

    private void set(PlayerAppearance next) {
        look = options.normalise(next);
        fixHeight();
        AppearanceClient.setPreview(look);
        if (heightSlider != null) {
            heightSlider.sync();
        }
    }

    /** Keeps the height inside the category's range, starting from its middle; 0 for races of one fixed height. */
    private void fixHeight() {
        heightRange = race == null ? null : AppearanceOptions.heightRange(race, look.category());
        if (heightRange == null) {
            look = look.withHeight(0);
        } else if (look.height() < heightRange[0] || look.height() > heightRange[1]) {
            look = look.withHeight((heightRange[0] + heightRange[1]) / 2);
        }
    }

    private static Text unitsLabel() {
        return HeightUnits.metric() ? Text.translatableWithFallback(KEY + ".units_cm", "cm") : Text.translatableWithFallback(KEY + ".units_ft", "ft");
    }

    private void turn(float by) {
        spinning = false;
        angle += by;
    }

    private void apply() {
        if (finish != null) {
            finish.send(look);
        } else {
            ClientPlayNetworking.send(new PacketSetAppearance(look));
        }
        finish = null;
        mandatory = false;
        onboarding = false;
        close();
    }

    @Override
    public void removed() {
        AppearanceClient.setPreview(null);
        super.removed();
    }

    @Override
    public void render(DrawContext context, int screenX, int screenY, float delta) {
        // The widgets are drawn here in Middle-earth's own look, so the vanilla ones are not (no super.render).
        int mouseX = (int) Math.floor(screenX / scale), mouseY = (int) Math.floor(screenY / scale);
        CustomWidget.updateMouse(mouseX, mouseY);
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(scale, scale);
        drawPanel(context, x, y, panelW, panelH);
        context.drawText(textRenderer, title, x + (panelW - textRenderer.getWidth(title)) / 2, y + 6, TEXT_COLOR, false);
        drawInset(context, x + PREVIEW_X - 1, y + PREVIEW_Y - 1, x + PREVIEW_X + PREVIEW_W + 1, y + PREVIEW_Y + PREVIEW_H + 1);

        drawCharacter(context, delta);
        drawPreviewButton(context, turnLeft, 0, mouseX, mouseY, 9);
        drawPreviewButton(context, turnReset, 28, mouseX, mouseY, 6);
        drawPreviewButton(context, turnRight, 14, mouseX, mouseY, 9);
        heightSlider.visible = heightRange != null;
        if (heightSlider.visible) {
            heightSlider.render(context, mouseX, mouseY, delta);
        }
        unitsButton.visible = heightSlider.visible;
        if (unitsButton.visible) {
            unitsButton.render(context, mouseX, mouseY, delta);
        }
        randomButton.render(context, mouseX, mouseY, delta);

        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int rowX = x + COLUMN_X + (i / ROWS) * COLUMN_W;
            int rowY = y + ROW_Y + (i % ROWS) * ROW_STEP;
            boolean offered = row.offered.getAsBoolean();
            row.widget.enableArrows(offered);
            boolean greyed = !offered && i >= 2;
            MutableText label = Text.translatableWithFallback(KEY + "." + row.name, words(row.name));
            context.drawText(textRenderer, textRenderer.trimToWidth(label, LABEL_W - 2).getString(), rowX, rowY + 5,
                greyed ? GREYED : TEXT_COLOR, false);
            MutableText value = !greyed || row.keepValue ? row.value.get() : Text.literal("-");
            MutableText shown = Text.literal(textRenderer.trimToWidth(value.getString(), CycledSelectionButtonType.WIDTH - 8));
            row.widget.drawAnchored(context, rowX + LABEL_W, rowY, true, greyed ? shown.withColor(GREYED & 0xFFFFFF) : shown, textRenderer);
        }

        boolean overApply = applyButton.isMouseOver(mouseX, mouseY) || applyButton.isFocused();
        context.drawTexture(RenderPipelines.GUI_TEXTURED, BUTTONS, applyButton.getX(), applyButton.getY(),
            103, overApply ? 37 : 19, BUTTON_W, BUTTON_H, 256, 256);
        boolean overCancel = cancelButton.visible && (cancelButton.isMouseOver(mouseX, mouseY) || cancelButton.isFocused());
        if (cancelButton.visible) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, BUTTONS, cancelButton.getX(), cancelButton.getY(),
                overCancel ? 156 : 103, 55, BUTTON_W, BUTTON_H, 256, 256);
        }
        context.getMatrices().popMatrix();
        if (overCancel) {
            context.drawTooltip(textRenderer, cancelButton.getMessage(), screenX, screenY);
        } else if (overApply) {
            context.drawTooltip(textRenderer, applyButton.getMessage(), screenX, screenY);
        }
    }

    /** The onboarding panel's corners and edges around a plain fill, so it can take any size. */
    private static void drawPanel(DrawContext context, int left, int top, int w, int h) {
        int right = left + w - CORNER, bottom = top + h - CORNER, innerW = w - 2 * CORNER, innerH = h - 2 * CORNER;
        context.fill(left + CORNER, top + CORNER, right, bottom, FILL);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL, left, top, 0, 0, CORNER, CORNER, 256, 256);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL, right, top, PANEL_TW - CORNER, 0, CORNER, CORNER, 256, 256);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL, left, bottom, 0, PANEL_TH - CORNER, CORNER, CORNER, 256, 256);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL, right, bottom, PANEL_TW - CORNER, PANEL_TH - CORNER, CORNER, CORNER, 256, 256);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL, left + CORNER, top, EDGE_U, 0, innerW, CORNER, 1, CORNER, 256, 256);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL, left + CORNER, bottom, EDGE_U, PANEL_TH - CORNER, innerW, CORNER, 1, CORNER, 256, 256);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL, left, top + CORNER, 0, EDGE_V, CORNER, innerH, CORNER, 1, 256, 256);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL, right, top + CORNER, PANEL_TW - CORNER, EDGE_V, CORNER, innerH, CORNER, 1, 256, 256);
    }

    /** The framed box the onboarding panel uses for its banner. */
    private static void drawInset(DrawContext context, int left, int top, int right, int bottom) {
        context.fill(left, top, right, top + 1, LIGHT);
        context.fill(left, top, left + 1, bottom, LIGHT);
        context.fill(left + 1, bottom - 1, right, bottom, SHADE);
        context.fill(right - 1, top + 1, right, bottom, SHADE);
    }

    private Click local(Click click) {
        return new Click(click.x() / scale, click.y() / scale, click.buttonInfo());
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        return super.mouseClicked(local(click), doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        return super.mouseReleased(local(click));
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        return super.mouseDragged(local(click), deltaX / scale, deltaY / scale);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        return super.mouseScrolled(mouseX / scale, mouseY / scale, horizontal, vertical);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(mouseX / scale, mouseY / scale);
    }

    private void drawPreviewButton(DrawContext context, ButtonWidget button, int u, int mouseX, int mouseY, int step) {
        boolean over = button.isMouseOver(mouseX, mouseY) || button.isFocused();
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PREVIEW_BUTTONS, button.getX(), button.getY(), u, over ? step : 0,
            button.getWidth(), button.getHeight(), 256, 256);
    }

    /** The player in the window, whole, turning; wearing the look chosen here (AppearanceFeatureRenderer). */
    private void drawCharacter(DrawContext context, float delta) {
        ClientPlayerEntity player = client == null ? null : client.player;
        if (player == null) {
            return;
        }
        long now = Util.getMeasuringTimeMs();
        if (spinning && lastFrame != 0) {
            angle += SPIN * (now - lastFrame) / 1000F;
        }
        lastFrame = now;

        EntityRenderer<? super ClientPlayerEntity, ?> renderer = client.getEntityRenderDispatcher().getRenderer(player);
        EntityRenderState state = renderer.getAndUpdateRenderState(player, delta);
        if (!(state instanceof PlayerEntityRenderState playerState)) {
            return;
        }
        playerState.bodyYaw = angle;
        playerState.relativeHeadYaw = 0;
        playerState.pitch = 0;
        playerState.displayName = null;

        float height = player.getHeight();
        float scale = (PREVIEW_H - 10) / Math.max(height, 0.5F);
        double current = player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.SCALE);
        if (look.height() > 0 && current > 0) {
            scale *= (float) (look.height() / current);
        }
        Vector3f lift = new Vector3f(0, height / 2, 0);
        // Entities are placed in window space, outside the panel's scaling.
        int left = Math.round((x + PREVIEW_X) * this.scale), top = Math.round((y + PREVIEW_Y) * this.scale);
        int right = Math.round((x + PREVIEW_X + PREVIEW_W) * this.scale), bottom = Math.round((y + PREVIEW_Y + PREVIEW_H) * this.scale);
        context.addEntity(playerState, scale * this.scale, lift, VIEW, null, left, top, right, bottom);
    }

    /**
     * Esc in mandatory onboarding opens the pause menu (to quit) and the screen comes back after it, as the faction
     * screen does. Leaving optional onboarding without applying changes nothing.
     */
    @Override
    public void close() {
        if (mandatory && client != null) {
            pendingReopen = this;
            client.setScreen(new GameMenuScreen(true));
            return;
        }
        onboarding = false;
        super.close();
    }

    /** "beard_long_braids_ornamented" reads "Long braids ornamented"; lang keys can name any value instead. */
    private static MutableText valueName(@Nullable Identifier id) {
        if (id == null) {
            return Text.translatable(KEY + ".none");
        }
        String path = id.getPath();
        for (String prefix : PREFIXES) {
            if (path.startsWith(prefix) && path.length() > prefix.length()) {
                path = path.substring(prefix.length());
                break;
            }
        }
        String words = path.replace("_and_", " & ").replace('_', ' ');
        String fallback = words.isEmpty() ? id.getPath() : words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
        return Text.translatableWithFallback(KEY + ".value." + id.getPath(), fallback);
    }

    private final class Row {
        final String name;
        final CycledSelectionWidget widget;
        final java.util.function.Supplier<MutableText> value;
        final java.util.function.BooleanSupplier offered;
        /** Shows the value, greyed, while the row has no effect, instead of a dash. */
        boolean keepValue;

        Row(String name, IntConsumer cycle, java.util.function.Supplier<MutableText> value, java.util.function.BooleanSupplier offered) {
            this.name = name;
            this.value = value;
            this.offered = offered;
            this.widget = new CycledSelectionWidget(b -> cycle.accept(-1), b -> cycle.accept(1), null, CycledSelectionButtonType.NORMAL);
        }

        Row keepValue() {
            keepValue = true;
            return this;
        }
    }

    private final class HeightSlider extends SliderWidget {
        HeightSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Text.empty(), 0.5);
            sync();
        }

        void sync() {
            if (heightRange != null && heightRange[1] > heightRange[0]) {
                value = (look.height() - heightRange[0]) / (heightRange[1] - heightRange[0]);
            }
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.translatable(KEY + ".height", HeightUnits.format(look == null ? 0F : look.height())));
        }

        @Override
        protected void applyValue() {
            if (heightRange != null) {
                look = look.withHeight(heightRange[0] + (float) value * (heightRange[1] - heightRange[0]));
                AppearanceClient.setPreview(look);
            }
        }
    }
}
