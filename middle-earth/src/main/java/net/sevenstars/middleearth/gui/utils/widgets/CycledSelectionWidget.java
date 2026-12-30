package net.sevenstars.middleearth.gui.utils.widgets;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Colors;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.gui.utils.CycledSelectionButtonType;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CycledSelectionWidget extends CustomWidget {
    private static final Identifier TEXTURE = Identifier.of(MiddleEarth.MOD_ID,"textures/gui/widget/cycled_selection_widget.png");
    private final ButtonWidget buttonLeft;
    private final ButtonWidget buttonRight;
    private final CycledSelectionButtonType buttonType;
    private boolean shouldDisplay = true;
    static final int ARROW_SIZE_X = 7;
    static final int ARROW_SIZE_Y = 11;
    static final int PANEL_SIZE_X = CycledSelectionButtonType.WIDTH;
    static final int PANEL_SIZE_Y = CycledSelectionButtonType.HEIGHT;
    public static final int TOTAL_WIDTH = ((MARGIN + ARROW_SIZE_X) * 2) + PANEL_SIZE_X;
    public static final int TOTAL_HEIGHT = Math.max(PANEL_SIZE_Y, ARROW_SIZE_Y);
    private MutableText text;

    public CycledSelectionWidget(ButtonWidget.PressAction leftAction, ButtonWidget.PressAction rightAction, CycledSelectionButtonType buttonType){
        this.buttonType = buttonType;
        buttonLeft = ButtonWidget.builder(Text.empty(), leftAction).build();
        buttonLeft.setDimensions(ARROW_SIZE_X, ARROW_SIZE_Y);

        buttonRight = ButtonWidget.builder(Text.empty(), rightAction).build();
        buttonRight.setDimensions(ARROW_SIZE_X, ARROW_SIZE_Y);

        setText(null);
    }

    public List<ButtonWidget> getButtons(){
        return List.of(buttonLeft, buttonRight);
    }

    public void show(MutableText text, boolean canCycle){
        shouldDisplay = true;
        setText(text);
        enableArrows(canCycle);
    }

    public void hide(){
        shouldDisplay = false;
        enableArrows(false);
    }

    public void enableArrows(boolean activate){
        this.buttonLeft.active = activate;
        this.buttonRight.active = activate;
    }

    public void setText(@Nullable MutableText text){
        this.text = text == null ? Text.translatable("ui." + MiddleEarth.MOD_ID + ".selection.none") : text;
        buttonLeft.setMessage(Text.translatable("screen." + MiddleEarth.MOD_ID + ".button.previous_option", this.text));
        buttonRight.setMessage(Text.translatable("screen." + MiddleEarth.MOD_ID + ".button.next_option", this.text));
    }

    public int drawAnchored(DrawContext context, int anchorX, int startY, boolean isLeftAnchor, TextRenderer textRenderer){
        int startX = anchorX;
        if(!isLeftAnchor)
            startX -= TOTAL_WIDTH;
        return draw(context, startX, startY, this.text, textRenderer);
    }
    public int drawAnchored(DrawContext context, int anchorX, int startY, boolean isLeftAnchor, MutableText text, TextRenderer textRenderer){
        int startX = anchorX;
        if(!isLeftAnchor)
            startX -= TOTAL_WIDTH;
        return draw(context, startX, startY, text, textRenderer);
    }

    protected int draw(DrawContext context, int startX, int startY, MutableText text, TextRenderer textRenderer){
        if(!shouldDisplay){
            return 0;
        }

        int x = startX;
        int y = startY;

        int arrowStartOffsetY = (TOTAL_HEIGHT - ARROW_SIZE_Y) / 2;
        int buttonStartOffsetY = (TOTAL_HEIGHT - PANEL_SIZE_Y) / 2;

        boolean buttonIsHovered = false;

        // Left arrow
        if(buttonLeft.active){
            buttonLeft.setPosition(x, y + arrowStartOffsetY);
            buttonIsHovered = buttonLeft.isFocused() || isMouseOver(ARROW_SIZE_X, ARROW_SIZE_Y, x, y + arrowStartOffsetY);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
                    x, y + arrowStartOffsetY, 206, buttonIsHovered ? 11 : 0,
                    ARROW_SIZE_X, ARROW_SIZE_Y, 256, 256);

            if(buttonLeft.isFocused() && getFocusEnabled())
                context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
                        x, y + arrowStartOffsetY, 206, 33,
                        ARROW_SIZE_X, ARROW_SIZE_Y, 256, 256);
        }

        // Center panel
        x += ARROW_SIZE_X + MARGIN;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
                x, y + buttonStartOffsetY, buttonType.uvX, buttonType.uvY,
                PANEL_SIZE_X, PANEL_SIZE_Y, 256, 256);

        context.drawText(textRenderer, text,
                x + (int)((PANEL_SIZE_X - textRenderer.getWidth(text)) / 2f),
                startY + (int) ((PANEL_SIZE_Y / 2f) - (textRenderer.fontHeight / 2f)) + 1,
                Colors.BLACK, false);


        x += PANEL_SIZE_X + MARGIN;
        // Left arrow
        if(buttonRight.active){
            buttonRight.setPosition(x, y + arrowStartOffsetY);
            buttonIsHovered = buttonRight.isFocused() || isMouseOver(ARROW_SIZE_X, ARROW_SIZE_Y, x, y + arrowStartOffsetY);

            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
                    x, y + arrowStartOffsetY, 215, buttonIsHovered ? 11 : 0,
                    ARROW_SIZE_X, ARROW_SIZE_Y, 256, 256);

            if(buttonRight.isFocused() && getFocusEnabled())
                context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
                        x, y + arrowStartOffsetY, 215, 33,
                        ARROW_SIZE_X, ARROW_SIZE_Y, 256, 256);
        }

        return PANEL_SIZE_Y;
    }
}
