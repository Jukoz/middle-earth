package net.sevenstars.middleearth.gui.lapidarytable;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.items.gems.GemCut;
import net.sevenstars.middleearth.registries.content.gems.GemTypeRegistry;

/**
 * Lapidary Table screen. Switches between the Refraction Reading study ({@link RefractionBoard}) and the
 * Faceting cut ({@link FacetingBench}), and shrinks the whole screen to fit small windows.
 */
@Environment(EnvType.CLIENT)
public class LapidaryScreen extends HandledScreen<LapidaryScreenHandler> {
    static final Identifier BACKGROUND = Identifier.of(MiddleEarth.MOD_ID, "textures/gui/lapidary_table.png");
    static final Identifier BACKGROUND_FACETING = Identifier.of(MiddleEarth.MOD_ID, "textures/gui/lapidary_faceting.png");

    static final int WIDTH = 248;
    static final int HEIGHT = 260;
    static final int BOARD_X = 84;
    static final int BOARD_Y = 90;
    static final int PANEL_X = 164;
    private static final int TEXT_BOTTOM = 156;

    static final int COLOR_LABEL = 0xFF404040;
    static final int INK = 0xFF3B2A1A;
    static final int INK_DIM = 0xFF7A6448;
    static final int INK_GOOD = 0xFF2F6B1F;
    static final int INK_BAD = 0xFF9E2B25;

    private final LapidaryParticles particles = new LapidaryParticles();
    private final RefractionBoard reading = new RefractionBoard(this, particles);
    private final FacetingBench faceting = new FacetingBench(this, particles);

    private IconButton readingButton;
    private IconButton facetingButton;
    private long lastFrame;
    private float fit = 1.0F;

    public LapidaryScreen(LapidaryScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = WIDTH;
        backgroundHeight = HEIGHT;
        titleX = 8;
        titleY = 4;
        playerInventoryTitleX = LapidaryScreenHandler.INVENTORY_X;
        playerInventoryTitleY = LapidaryScreenHandler.INVENTORY_Y - 10;
    }

    int left() {
        return x;
    }

    int top() {
        return y;
    }

    <T extends Element & Drawable & Selectable> T add(T widget) {
        return addDrawableChild(widget);
    }

    void click(int id) {
        client.interactionManager.clickButton(handler.syncId, id);
    }

    void playClick(float pitch) {
        client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, pitch, 0.35F));
    }

    private boolean isFaceting() {
        return handler.isFaceting();
    }

    @Override
    protected void init() {
        int realWidth = client.getWindow().getScaledWidth();
        int realHeight = client.getWindow().getScaledHeight();
        fit = Math.min(1.0F, Math.min((float) realWidth / WIDTH, (float) realHeight / HEIGHT));
        width = (int) Math.ceil(realWidth / fit);
        height = (int) Math.ceil(realHeight / fit);
        super.init();
        reading.init(x, y);
        int modeX = x + (3 + LapidaryScreenHandler.INVENTORY_X - 1) / 2 - 10;
        readingButton = add(new IconButton(modeX, y + LapidaryScreenHandler.INVENTORY_Y, 20,
            new ItemStack(Items.CANDLE), Text.translatable("gui.middle-earth.lapidary.mode.reading"),
            () -> setMode(false)));
        facetingButton = add(new IconButton(modeX, y + LapidaryScreenHandler.INVENTORY_Y + 22, 20,
            ResourceItemsME.cutGem(GemCut.BRILLIANT, GemTypeRegistry.RUBY),
            Text.translatable("gui.middle-earth.lapidary.mode.faceting"), () -> setMode(true)));
        faceting.init(x, y);
        updateModeButtons();
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        reading.tick();
        faceting.tick();
        updateModeButtons();
    }

    private void setMode(boolean toFaceting) {
        reading.release();
        faceting.release();
        click(toFaceting ? LapidaryScreenHandler.MODE_FACETING : LapidaryScreenHandler.MODE_READING);
    }

    private void updateModeButtons() {
        boolean busy = reading.isBusy() || faceting.isBusy();
        readingButton.active = !busy && isFaceting();
        facetingButton.active = !busy && !isFaceting();
        reading.setVisible(!isFaceting());
        faceting.updateButtons(isFaceting());
    }

    /** Draws text wrapped to the side panel, clipped above the inventory; returns the y below it. */
    int wrapped(DrawContext context, Text text, int tx, int ty, int color) {
        for (var line : textRenderer.wrapLines(text, 70)) {
            if (ty <= TEXT_BOTTOM) {
                context.drawText(textRenderer, line, tx, ty, color, false);
            }
            ty += 10;
        }
        return ty;
    }

    /** The XP level cost line, shrunk to fit the panel and kept centred on its line. */
    void drawCost(DrawContext context, int cost, boolean affordable, int px, int line) {
        Text text = Text.translatable(cost == 1 ? "gui.middle-earth.lapidary.xp_cost_one"
            : "gui.middle-earth.lapidary.xp_cost", cost);
        float scale = Math.min(1F, 72F / textRenderer.getWidth(text));
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(px, line + (1 - scale) * 4);
        context.getMatrices().scale(scale);
        context.drawText(textRenderer, text, 0, 0, affordable ? INK_GOOD : INK_BAD, false);
        context.getMatrices().popMatrix();
    }

    boolean isOverHelp(double mouseX, double mouseY) {
        return mouseX >= x + PANEL_X + 64 && mouseX < x + PANEL_X + 76 && mouseY >= y + 1 && mouseY < y + 14;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(fit);
        super.renderBackground(context, (int) (mouseX / fit), (int) (mouseY / fit), deltaTicks);
        context.getMatrices().popMatrix();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(fit);
        renderFitted(context, (int) (mouseX / fit), (int) (mouseY / fit), deltaTicks);
        context.drawDeferredElements();
        context.getMatrices().popMatrix();
    }

    private void renderFitted(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        long now = Util.getMeasuringTimeNano();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.1F, (now - lastFrame) / 1.0E9F);
        lastFrame = now;
        if (isFaceting()) {
            faceting.frame(seconds);
        } else {
            reading.frame(seconds);
        }
        particles.update(seconds);

        super.render(context, mouseX, mouseY, deltaTicks);
        drawMouseoverTooltip(context, mouseX, mouseY);
        if (isFaceting()) {
            faceting.drawTooltips(context, mouseX, mouseY);
        } else {
            reading.drawTooltips(context, mouseX, mouseY);
        }
    }

    @Override
    protected void drawBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY) {
        if (isFaceting()) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND_FACETING, x, y, 0, 0, WIDTH, HEIGHT,
                LapidaryBoardSprites.TEXTURE_WIDTH, LapidaryBoardSprites.TEXTURE_HEIGHT);
            faceting.drawBackground(context, x, y);
        } else {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
            reading.drawBackground(context, x, y, mouseX, mouseY);
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(textRenderer, title, titleX, titleY, COLOR_LABEL, false);
        context.drawText(textRenderer, playerInventoryTitle, playerInventoryTitleX, playerInventoryTitleY,
            COLOR_LABEL, false);
        if (isFaceting()) {
            faceting.drawPanel(context);
        } else {
            reading.drawPanel(context, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x() / fit;
        double mouseY = click.y() / fit;
        boolean handled = isFaceting() ? faceting.mouseClicked(mouseX, mouseY, click.button())
            : reading.mouseClicked(mouseX, mouseY, click.button());
        return handled || super.mouseClicked(new Click(mouseX, mouseY, click.buttonInfo()), doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        double mouseX = click.x() / fit;
        double mouseY = click.y() / fit;
        return reading.mouseDragged(mouseX, mouseY)
            || super.mouseDragged(new Click(mouseX, mouseY, click.buttonInfo()), deltaX / fit, deltaY / fit);
    }

    @Override
    public boolean mouseReleased(Click click) {
        double mouseX = click.x() / fit;
        double mouseY = click.y() / fit;
        return faceting.mouseReleased(click.button()) || reading.mouseReleased()
            || super.mouseReleased(new Click(mouseX, mouseY, click.buttonInfo()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        mouseX /= fit;
        mouseY /= fit;
        return !isFaceting() && reading.mouseScrolled(mouseX, mouseY, verticalAmount)
            || super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        boolean handled = isFaceting() ? faceting.keyPressed(input.key()) : reading.keyPressed(input.key());
        return handled || super.keyPressed(input);
    }

    @Override
    public boolean keyReleased(KeyInput input) {
        return faceting.keyReleased(input.key()) || super.keyReleased(input);
    }
}
