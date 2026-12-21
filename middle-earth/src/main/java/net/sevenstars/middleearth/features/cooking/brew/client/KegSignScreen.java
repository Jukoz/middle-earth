package net.sevenstars.middleearth.features.cooking.brew.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.brew.KegSignPayload;
import org.lwjgl.glfw.GLFW;

/** One line, like writing on a sign: the brew's name. Enter signs the keg, Escape leaves it as it was. */
public class KegSignScreen extends Screen {
    private final BlockPos pos;
    private TextFieldWidget field;

    public KegSignScreen(BlockPos pos) {
        super(Text.translatable("screen." + MiddleEarth.MOD_ID + ".keg_sign"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        field = new TextFieldWidget(textRenderer, width / 2 - 90, height / 2 - 10, 180, 20, title);
        field.setMaxLength(KegSignPayload.MAX_LENGTH);
        field.setPlaceholder(Text.translatable("screen." + MiddleEarth.MOD_ID + ".keg_sign.placeholder"));
        addDrawableChild(field);
        setInitialFocus(field);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER) {
            ClientPlayNetworking.send(new KegSignPayload(pos, field.getText()));
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 28, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen." + MiddleEarth.MOD_ID + ".keg_sign.hint"), width / 2, height / 2 + 16, 0xFFA0A0A0);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
