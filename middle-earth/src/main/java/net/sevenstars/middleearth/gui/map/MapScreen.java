package net.sevenstars.middleearth.gui.map;

import net.sevenstars.middleearth.features.world.taurnufuin.TaurNuFuin;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.event.KeyInputHandler;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipSyncPayload;
import net.sevenstars.middleearth.features.world.fellowship.client.ClientFellowship;
import net.sevenstars.middleearth.gui.utils.widgets.CustomWidget;
import net.sevenstars.middleearth.gui.utils.widgets.backgrounds.BackgroundContainerWidget;
import net.sevenstars.middleearth.gui.utils.widgets.backgrounds.types.BackgroundContainerTypes;
import net.sevenstars.middleearth.gui.utils.widgets.map.FullscreenToggeableMapWidget;
import net.sevenstars.middleearth.utils.ColorsME;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import org.joml.Vector2d;
import org.joml.Vector2i;

import java.util.ArrayList;
import java.util.List;

@Environment(EnvType.CLIENT)
public class MapScreen extends Screen {
    private static final Identifier BACKGROUND_TEXTURE = Identifier.of(MiddleEarth.MOD_ID,"textures/gui/map_background.png");
    private static final Identifier MAP_UI_TEXTURE = Identifier.of(MiddleEarth.MOD_ID,"textures/gui/map_ui.png");

    private static final Text MAP_TITLE_TEXT = Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.map_title_text");
    private static final Vector2i NORMAL_BUTTON_SIZE = new Vector2i(15,15);

    BackgroundContainerWidget backgroundContainerWidget;
    private static final int WIDTH = 208;
    private static final int HEIGHT = 208;
    public static final int MARGIN = 5;

    private static int startX = 0;
    private static int endX = 0;
    private static int startY = 0;
    private static int endY = 0;

    public FullscreenToggeableMapWidget mapWidget;
    public ButtonWidget fullscreenButton;
    public ButtonWidget overlayToggleButton;
    public ButtonWidget zoomInButton;
    public ButtonWidget zoomOutButton;
    public ButtonWidget recenterButton;
    private int mouseX, mouseY;
    public MapScreenController controller = null;
    public boolean isFullscreen = false;
    public boolean playerIsInDimension = false;
    public BlockPos playerBlockPos = null;
    public boolean hasTeleportPermission = false;

    public MapScreen() {
        super(MAP_TITLE_TEXT);
        backgroundContainerWidget = new BackgroundContainerWidget(BackgroundContainerTypes.FULLSCREEN_MAP);
    }

    @Override
    protected void init() {
        mapWidget = new FullscreenToggeableMapWidget(WIDTH - (MARGIN * 2), HEIGHT - (MARGIN * 2));

        // Fullscreen toggle button register
        fullscreenButton = ButtonWidget.builder(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.button.fullscreen_toggle"), x -> {
            isFullscreen = !isFullscreen;
        }).build();
        fullscreenButton.setDimensions(NORMAL_BUTTON_SIZE.x,NORMAL_BUTTON_SIZE.y);
        addDrawableChild(fullscreenButton);

        // Overlay toggle
        overlayToggleButton = ButtonWidget.builder(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.button.map_overlay_toggle"), x -> {
            mapWidget.setOverlayState(!mapWidget.isOverlayEnabled());
        }).build();
        overlayToggleButton.active = ClientConfigME.ENABLE_MAP_OVERLAY;
        overlayToggleButton.setDimensions(NORMAL_BUTTON_SIZE.x,NORMAL_BUTTON_SIZE.y);
        addDrawableChild(overlayToggleButton);

        // Recenter on player
        recenterButton = ButtonWidget.builder(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.button.recenter_on_player"), x -> {
            Vector2d playerCoords = new Vector2d(playerBlockPos.getX(), playerBlockPos.getZ());
            playerCoords.x /= MiddleEarthMapConfigs.FULL_MAP_SIZE;
            playerCoords.y /= MiddleEarthMapConfigs.FULL_MAP_SIZE;
            mapWidget.instantCenterOnRatio(playerCoords);
        }).build();
        recenterButton.setDimensions(NORMAL_BUTTON_SIZE.x,NORMAL_BUTTON_SIZE.y);
        addDrawableChild(recenterButton);

        // Zoom in button register
        zoomInButton = ButtonWidget.builder(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.button.zoom_in"), x -> {
            mapWidget.zoomClick();
        }).build();
        zoomInButton.setDimensions(NORMAL_BUTTON_SIZE.x,NORMAL_BUTTON_SIZE.y);
        addDrawableChild(zoomInButton);

        // Zoom out button register
        zoomOutButton = ButtonWidget.builder(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.button.zoom_out"), x -> {
            mapWidget.dezoomClick();
        }).build();
        zoomOutButton.setDimensions(NORMAL_BUTTON_SIZE.x,NORMAL_BUTTON_SIZE.y);
        addDrawableChild(zoomOutButton);

    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if(isFullscreen){
            renderFullscreen(context);
        } else {
            renderNormal(context);
        }
        CustomWidget.updateMouse(mouseX, mouseY);
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        showCursorInformationTooltip(context, mouseX, mouseY);
    }

    private void showCursorInformationTooltip(DrawContext context, int mouseX, int mouseY) {
        Vector2d mapRatio = mapWidget.getCurrentMapRatio(mouseX, mouseY);
        if(mapRatio != null) {
            List<Text> texts = new ArrayList<>();
            texts.add(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.tooltip.coordinates_title").formatted(Formatting.UNDERLINE));
            double x = Math.round((mapRatio.x * MiddleEarthMapConfigs.FULL_MAP_SIZE) * 10) / 10.0;
            double z = Math.round((mapRatio.y * MiddleEarthMapConfigs.FULL_MAP_SIZE) * 10) / 10.0;
            texts.add(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.tooltip.coordinates_label").formatted(Formatting.GRAY)
                    .append(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.tooltip.coordinates_content", x, z).formatted(Formatting.WHITE)));

            MapBasedCustomBiome biome = mapWidget.getBiomeAt((int) (mapRatio.x * MiddleEarthMapConfigs.REGION_SIZE), (int) (mapRatio.y * MiddleEarthMapConfigs.REGION_SIZE));
            texts.add(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.tooltip.biome_label").formatted(Formatting.GRAY)
                    .append(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.tooltip.biome_content", Text.translatable(biome.getBiome().getBiomeRegistryKey().getValue().toTranslationKey("biome"))).formatted(Formatting.WHITE)));
            if(hasTeleportPermission){
                texts.add(Text.translatable("ui." + MiddleEarth.MOD_ID + ".map_screen.tooltip.teleport_keybind", KeyInputHandler.mapTeleportKey.getBoundKeyLocalizedText().getString()).formatted(Formatting.ITALIC).withColor(ColorsME.PENDING.color));
            }
            context.drawTooltip(textRenderer, texts, mouseX, mouseY);
        }

    }

    private void renderFullscreen(DrawContext context) {
        startX = MARGIN;
        endX = context.getScaledWindowWidth() - MARGIN;
        startY = MARGIN;
        endY = context.getScaledWindowHeight() - MARGIN;

        // TODO : Draw dynamic background : context.drawTexture(BACKGROUND_TEXTURE, startX, startY, 0, 0,  WIDTH, HEIGHT);
        backgroundContainerWidget.draw(context, 0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight());

        mapWidget.drawFullscreen(context, MARGIN);
        drawFullscreenToggleButton(context);
        drawMapOverlayToggleButton(context);
        drawRecenterButton(context);
        drawZoomButtons(context);
        if (!bewildered()) {
            drawFellowship(context);
            drawPlayer(context);
        }
    }

    private void renderNormal(DrawContext context) {
        int centerX = context.getScaledWindowWidth() / 2;
        startX = centerX - (WIDTH / 2);
        endX = centerX + (WIDTH / 2);
        startY = (context.getScaledWindowHeight() / 2) - (HEIGHT / 2);
        endY = startY + HEIGHT;

        context.drawTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND_TEXTURE,
                startX, startY, 0, 0,
                WIDTH, HEIGHT, 256, 256);

        mapWidget.drawCentered(context, centerX, startY + MARGIN);
        drawFullscreenToggleButton(context);
        drawMapOverlayToggleButton(context);
        drawRecenterButton(context);
        drawZoomButtons(context);
        if (!bewildered()) {
            drawFellowship(context);
            drawPlayer(context);
        }
    }

    // inside Taur-nu-Fuin the map opens but shows neither you nor your fellowship
    private boolean bewildered() {
        return client != null && client.player != null && TaurNuFuin.bewilders(client.world, client.player.getBlockPos());
    }

    // Fellowship members in this world as small dots, kept inside the map like the player marker
    private void drawFellowship(DrawContext context) {
        if (client == null || client.world == null || client.player == null)
            return;
        int margin = (isFullscreen) ? 0 : MARGIN;
        for (FellowshipSyncPayload.Entry entry : ClientFellowship.members()) {
            if (!entry.online() || entry.id().equals(client.player.getUuid()) || !client.world.getRegistryKey().getValue().equals(entry.world()))
                continue;
            PlayerEntity loaded = client.world.getPlayerByUuid(entry.id());
            Vector2d point = mapWidget.getMapPointFromWorldCoordinate(new Vector2d(loaded != null ? loaded.getX() : entry.x(), loaded != null ? loaded.getZ() : entry.z()));
            int x = (int) Math.max(startX + margin + 3, Math.min(endX - 3 - ((isFullscreen) ? NORMAL_BUTTON_SIZE.x : MARGIN), point.x));
            int y = (int) Math.max(startY + margin + 3, Math.min(endY - 3 - margin, point.y));
            context.fill(x - 2, y - 2, x + 2, y + 2, 0xFF202020);
            context.fill(x - 1, y - 1, x + 1, y + 1, 0xFF60E0FF);
        }
    }

    private void drawPlayer(DrawContext context) {
        if(!playerIsInDimension) return;
        Vector2d playerRatio = mapWidget.getMapPointFromWorldCoordinate(new Vector2d(playerBlockPos.getX(), playerBlockPos.getZ()));
        int margin = (isFullscreen) ? 0 : MARGIN;
        double x = Math.max(startX + margin + 4, Math.min(endX - 4 - ((isFullscreen) ? NORMAL_BUTTON_SIZE.x : MARGIN), playerRatio.x));
        double y = Math.max(startY + margin + 4, Math.min(endY - 4 - margin, playerRatio.y));


        // TODO (?) : show the head?
        //PlayerSkinDrawer.draw(context, player.getSkinTextures(), (int)x, (int)y, 4);
        //PlayerSkinDrawer.draw(context, minecraft.getSkinProvider().getSkinTexturesSupplier(new GameProfile(UUID.fromString(this.uuid),this.name)).get(),x,y);

        context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                (int)x- 4, (int) y- 4, 154, 1,
                8, 8, 256, 256);
    }

    private void drawFullscreenToggleButton(DrawContext context){
        int fullscreenToggleButtonUvY = ((CustomWidget.isMouseOver(fullscreenButton) || fullscreenButton.isFocused()) ? 18 : 1);
        if(!fullscreenButton.active)
            fullscreenToggleButtonUvY = 35;
        if(isFullscreen){
            int x = context.getScaledWindowWidth() - MARGIN - NORMAL_BUTTON_SIZE.x;
            int y = MARGIN;
            fullscreenButton.setPosition(x, y);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                    x, y, 35, fullscreenToggleButtonUvY,
                    NORMAL_BUTTON_SIZE.x, NORMAL_BUTTON_SIZE.y, 256, 256);

        } else {
            fullscreenButton.setPosition(endX, startY);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                    fullscreenButton.getX(), fullscreenButton.getY(), 35, fullscreenToggleButtonUvY,
                    NORMAL_BUTTON_SIZE.x, NORMAL_BUTTON_SIZE.y, 256, 256);
        }
    }

    private void drawMapOverlayToggleButton(DrawContext context){
        int overlayToggleButtonUvY = (CustomWidget.isMouseOver(overlayToggleButton) || overlayToggleButton.isFocused()) ? 69 : 52;
        if(!overlayToggleButton.active)
            overlayToggleButtonUvY = 86;

        int x = fullscreenButton.getX();
        int y = fullscreenButton.getY() + NORMAL_BUTTON_SIZE.y;
        overlayToggleButton.setPosition(x, y);

        context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                x, y, 1, overlayToggleButtonUvY,
                NORMAL_BUTTON_SIZE.x, NORMAL_BUTTON_SIZE.y, 256, 256);
    }

    private void drawRecenterButton(DrawContext context){
        recenterButton.active = playerIsInDimension && !bewildered();

        int recenterButtonUvY = (CustomWidget.isMouseOver(recenterButton) || recenterButton.isFocused()) ? 18 : 1;
        if(!recenterButton.active)
            recenterButtonUvY = 35;

        int x = fullscreenButton.getX();
        int y = zoomInButton.getY() - NORMAL_BUTTON_SIZE.y;
        recenterButton.setPosition(x, y);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                x,x, y, 52, recenterButtonUvY,
                NORMAL_BUTTON_SIZE.x, NORMAL_BUTTON_SIZE.y, 256, 256);
    }

    private void drawZoomButtons(DrawContext context){
        int zoomInButtonUvX = 86;
        int zoomInButtonUvY = (CustomWidget.isMouseOver(zoomInButton) || zoomInButton.isFocused()) ? 18 : 1;
        zoomInButton.active = mapWidget.canZoomIn();
        if(!zoomInButton.active)
            zoomInButtonUvY = 35;
        int zoomOutButtonUvX = 69;
        int zoomOutButtonUvY = (CustomWidget.isMouseOver(zoomOutButton)|| zoomOutButton.isFocused()) ? 18 : 1;
        zoomOutButton.active = mapWidget.canZoomOut();
        if(!zoomOutButton.active)
            zoomOutButtonUvY = 35;

        if(isFullscreen){
            // Zoom out
            int x = context.getScaledWindowWidth() - MARGIN - NORMAL_BUTTON_SIZE.x;
            int y = context.getScaledWindowHeight() - MARGIN - NORMAL_BUTTON_SIZE.y;
            zoomOutButton.setPosition(x, y);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                    x, y, zoomOutButtonUvX, zoomOutButtonUvY,
                    NORMAL_BUTTON_SIZE.x, NORMAL_BUTTON_SIZE.y, 256, 256);
            // Zoom in
            y -= NORMAL_BUTTON_SIZE.y;
            zoomInButton.setPosition(x, y);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                    x, y, zoomInButtonUvX, zoomInButtonUvY,
                    NORMAL_BUTTON_SIZE.x, NORMAL_BUTTON_SIZE.y, 256, 256);
        } else {
            // Zoom out
            int y = endY - NORMAL_BUTTON_SIZE.y;
            zoomOutButton.setPosition(endX, y);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                    endX, y, zoomOutButtonUvX, zoomOutButtonUvY,
                    NORMAL_BUTTON_SIZE.x, NORMAL_BUTTON_SIZE.y, 256, 256);
            // Zoom in
            y -= NORMAL_BUTTON_SIZE.y;
            zoomInButton.setPosition(endX, y);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, MAP_UI_TEXTURE,
                    endX, y, zoomInButtonUvX, zoomInButtonUvY,
                    NORMAL_BUTTON_SIZE.x, NORMAL_BUTTON_SIZE.y, 256, 256);
        }
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        controller.keyPressed(input, mouseX, mouseY);
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        controller.mouseClicked(click);
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        mapWidget.mouseDragged(click.x(), click.y(), click.button(), deltaX, deltaY);
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        mapWidget.mouseReleased(click.x(), click.y(), click.button());
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        mapWidget.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }
}
