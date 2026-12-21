package net.sevenstars.middleearth.features.carving.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.texture.Sprite;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.carving.CarvingPayload;
import net.sevenstars.middleearth.features.carving.CarvingScript;
import net.sevenstars.middleearth.features.carving.StoneCarving;

import java.util.ArrayList;
import java.util.List;

/** Like a sign editor: the block's own face as the backdrop, a live preview in the chosen script, four lines to type. */
@Environment(EnvType.CLIENT)
public class CarvingScreen extends Screen {
    private static final String LANG = "screen." + MiddleEarth.MOD_ID + ".stone_carving";
    private static final int FACE = 112;
    private static final int COLUMN = 170;

    // kept across screens so a run of carvings stays in one script
    private static CarvingScript lastScript = CarvingScript.LATIN;

    private final BlockPos pos;
    private final Direction face;
    private final BlockState state;
    private final boolean mithril;
    private final boolean hasDust;
    private final TextFieldWidget[] fields = new TextFieldWidget[StoneCarving.MAX_LINES];
    private CarvingScript script = lastScript;
    private boolean large;
    private boolean ithildin;
    private ButtonWidget scriptButton;
    private ButtonWidget sizeButton;
    private ButtonWidget ithildinButton;

    public CarvingScreen(BlockPos pos, Direction face, BlockState state, boolean mithril, boolean hasDust) {
        super(Text.translatable(LANG));
        this.pos = pos;
        this.face = face;
        this.state = state;
        this.mithril = mithril;
        this.hasDust = hasDust;
    }

    private int left() {
        return width / 2 - (FACE + 10 + COLUMN) / 2;
    }

    private int top() {
        return height / 2 - FACE / 2 - 10;
    }

    @Override
    protected void init() {
        int x = left() + FACE + 10;
        int y = top();
        for (int i = 0; i < fields.length; i++) {
            String old = fields[i] == null ? "" : fields[i].getText();
            fields[i] = new TextFieldWidget(textRenderer, x, y + i * 22, COLUMN, 20, Text.empty());
            fields[i].setMaxLength(StoneCarving.MAX_CHARS);
            fields[i].setText(old);
            addDrawableChild(fields[i]);
        }
        int by = y + fields.length * 22 + 2;
        scriptButton = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
            script = script.next();
            lastScript = script;
            refresh();
        }).dimensions(x, by, COLUMN, 20).build());
        sizeButton = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
            large = !large;
            refresh();
        }).dimensions(x, by + 22, COLUMN / 2 - 1, 20).build());
        ithildinButton = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
            ithildin = !ithildin;
            refresh();
        }).dimensions(x + COLUMN / 2 + 1, by + 22, COLUMN / 2 - 1, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable(LANG + ".carve"), b -> carve())
            .dimensions(left(), top() + FACE + 8, FACE, 20).build());
        setInitialFocus(fields[0]);
        refresh();
    }

    private void refresh() {
        scriptButton.setMessage(Text.translatable(LANG + ".script", Text.translatable(LANG + ".script." + script.asString())));
        sizeButton.setMessage(Text.translatable(LANG + (large ? ".size.large" : ".size.normal")));
        boolean canIthildin = mithril && script.allowsIthildin();
        if (!canIthildin) ithildin = false;
        ithildinButton.visible = canIthildin;
        ithildinButton.active = hasDust;
        ithildinButton.setMessage(Text.translatable(LANG + (!hasDust ? ".ithildin.no_dust" : ithildin ? ".ithildin.on" : ".ithildin.off")));
        for (int i = 0; i < fields.length; i++) fields[i].setVisible(i < StoneCarving.maxLines(large));
    }

    private List<String> lines() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < StoneCarving.maxLines(large); i++) lines.add(fields[i].getText());
        while (!lines.isEmpty() && lines.getLast().isBlank()) lines.removeLast();
        return lines;
    }

    private void carve() {
        List<String> lines = lines();
        if (!lines.isEmpty()) {
            ClientPlayNetworking.send(new CarvingPayload(pos, face, script.asString(), lines, ithildin, large));
        }
        close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int fx = left();
        int fy = top();
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, fy - 16, 0xFFFFFFFF);
        Sprite sprite = client.getBlockRenderManager().getModels().getModelParticleSprite(state);
        context.drawSpriteStretched(RenderPipelines.GUI_TEXTURED, sprite, fx, fy, FACE, FACE);
        if (ithildin) context.fill(fx, fy, fx + FACE, fy + FACE, 0x99101820);
        preview(context, fx, fy);
    }

    private void preview(DrawContext context, int fx, int fy) {
        List<String> lines = lines();
        if (lines.isEmpty()) return;
        int lineHeight = CarvedText.lineHeight(script);
        int widest = 1;
        List<CarvedText.Line> laid = new ArrayList<>();
        for (String line : lines) {
            CarvedText.Line l = CarvedText.layout(textRenderer, script, line);
            laid.add(l);
            widest = Math.max(widest, l.width());
        }
        float scale = Math.min(FACE * 0.875F / (StoneCarving.maxLines(large) * lineHeight), FACE * 0.875F / widest);
        int groove = ithildin ? 0xFF000000 | CarvedText.ITHILDIN : CarvedText.groove(state, client.world, pos);
        int lip = CarvedText.lip(state, client.world, pos);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(fx + FACE / 2F, fy + FACE / 2F);
        context.getMatrices().scale(scale, scale);
        int y = -lines.size() * lineHeight / 2 + CarvedText.topOffset(script);
        for (CarvedText.Line line : laid) {
            int x = -line.width() / 2;
            for (CarvedText.Piece piece : line.pieces()) {
                if (!ithildin) context.drawText(textRenderer, piece.text(), x + piece.x(), y + 1, lip, false);
                context.drawText(textRenderer, piece.text(), x + piece.x(), y, groove, false);
            }
            y += lineHeight;
        }
        context.getMatrices().popMatrix();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
