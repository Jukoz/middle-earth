package net.sevenstars.middleearth.features.inscription.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.CyclingSlotIcon;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.MutableText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Colors;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.api.enums.LangCategory;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.inscription.InscriptionPhrase;
import net.sevenstars.middleearth.features.inscription.InscriptionWord;
import net.sevenstars.middleearth.features.inscription.network.InscriptionConfirmationPacket;
import net.sevenstars.middleearth.features.inscription.network.InscriptionWordUpdatePacket;

import java.util.List;

@Environment(value= EnvType.CLIENT)
public class InscriptionTableScreen extends HandledScreen<InscriptionTableScreenHandler> {
    private static final Identifier TEXTURE = MiddleEarth.idFilePath( "textures", "gui", "inscription_table.png");

    private static final Identifier SCROLLER_TEXTURE = Identifier.ofVanilla("container/villager/scroller");
    private static final Identifier SCROLLER_DISABLED_TEXTURE = Identifier.ofVanilla("container/villager/scroller_disabled");

    private static final Identifier EMPTY_SLOT_EMERALD_TEXTURE = Identifier.ofVanilla("container/slot/emerald");
    private static final Identifier EMPTY_SLOT_LAPIS_LAZULI_TEXTURE = Identifier.ofVanilla("container/slot/lapis_lazuli");
    private static final Identifier EMPTY_SLOT_ADAMANT_TEXTURE = MiddleEarth.idFilePath( "container", "slot", "adamant");
    private static final Identifier EMPTY_SLOT_RUBY_TEXTURE = MiddleEarth.idFilePath( "container", "slot", "ruby");
    private static final Identifier EMPTY_SLOT_SAPPHIRE_TEXTURE = MiddleEarth.idFilePath( "container", "slot", "sapphire");

    private static final Identifier FONT_ID = Identifier.ofVanilla("alt");
    private static final Style STYLE = Style.EMPTY.withFont(new StyleSpriteSource.Font(FONT_ID));

    private static final Text AWAITING_RUNES = Text.literal("awaiting runes").fillStyle(STYLE.withObfuscated(true));

    int indexStartOffset;
    private boolean scrolling;

    private RegistryEntry<Enchantment> enchantment;
    private int level;
    private int levelCost;
    private Text enchantText = AWAITING_RUNES;

    private final CyclingSlotIcon catalystSlotIcon = new CyclingSlotIcon(0);

    private WidgetArrowButtonPage confirmationButton;

    private final WidgetInscriptionButtonPage[] words = new WidgetInscriptionButtonPage[11];
    private List<InscriptionWord> sortedWords = List.of();
    private int usableCount;

    public InscriptionTableScreen(InscriptionTableScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 275;
        this.backgroundHeight = 183;
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        this.catalystSlotIcon.updateTexture(List.of(
                EMPTY_SLOT_LAPIS_LAZULI_TEXTURE,
                EMPTY_SLOT_ADAMANT_TEXTURE,
                EMPTY_SLOT_EMERALD_TEXTURE,
                EMPTY_SLOT_RUBY_TEXTURE,
                EMPTY_SLOT_SAPPHIRE_TEXTURE));
    }

    public void updateInfo(RegistryEntry<Enchantment> enchantment, int level, int levelCost, List<InscriptionWord> sortedWords, int usableCount){
        this.enchantment = enchantment;
        this.level = level;
        this.levelCost = levelCost;
        this.usableCount = usableCount;
        if (!sortedWords.equals(this.sortedWords)){
            this.sortedWords = sortedWords;
            this.indexStartOffset = 0;
        }
    }

    private void updateWord(boolean add, InscriptionWord word) {
        this.handler.updateWords(add, word);
        ClientPlayNetworking.send(new InscriptionWordUpdatePacket(add, word));
    }

    private static MutableText inscriptionText(String key, Object... args) {
        return Text.translatable(MiddleEarth.rawTranslationKey(LangCategory.INSCRIPTION, MiddleEarth.id(key)), args);
    }

    @Override
    protected void init() {
        super.init();
        titleX = 6;
        playerInventoryTitleX = 108;
        playerInventoryTitleY = 92;

        int i = (this.width - this.backgroundWidth) / 2;
        int j = (this.height - this.backgroundHeight) / 2;
        int k = j + 22;

        for(int l = 0; l < 11; ++l) {
            this.words[l] = this.addDrawableChild(new WidgetInscriptionButtonPage(i + 5, k, l, button -> {
                if (button instanceof WidgetInscriptionButtonPage wordButton) {
                    InscriptionWord word = wordButton.word;
                    if (button.isSelected() && !wordButton.unusable){
                        List<InscriptionWord> selectedWords = this.handler.selectedWords;
                        if (selectedWords.contains(word)){
                            updateWord(false, word);
                        } else {
                            if (selectedWords.size() == InscriptionPhrase.MAX_WORDS){
                                updateWord(false, selectedWords.getLast());
                            }
                            updateWord(true, word);
                        }
                    }
                    this.enchantText = AWAITING_RUNES;
                }
            }));
            k += 14;
        }

        this.confirmationButton = new WidgetArrowButtonPage(i + 204, j + 50, button -> {
            if (button instanceof WidgetArrowButtonPage && this.enchantment != null){
                ClientPlayNetworking.send(new InscriptionConfirmationPacket(this.enchantment, this.level));
                this.enchantText = Text.of(this.enchantment.value().description().getString());
            }
        });
        this.confirmationButton.active = false;

        this.addDrawableChild(this.confirmationButton);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int i = (this.width - this.backgroundWidth) / 2;
        int j = (this.height - this.backgroundHeight) / 2;

        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, this.x, this.y, 0, 0, this.backgroundWidth, this.backgroundHeight, 512, 256);

        if (this.handler.selectedWords.isEmpty()){
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 104, j + 7, 347, 1, 164, 16, 512, 256);
        } else {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 104, j + 7, 347, 19, 164, 16, 512, 256);
        }

        if (this.enchantment != null){
            String enchant = this.enchantment.value().description().getString();
            int maxLevel = this.enchantment.value().getMaxLevel();
            int m = 19;
            if (maxLevel == 1) m = 21;
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
                    i + 188 - m * maxLevel /2, j + 81,
                    282, 33 * (maxLevel - 1) + 1,
                    m * maxLevel, 12,
                    512, 256);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
                    i + 188 - m * maxLevel /2, j + 81,
                    282, 33 * (maxLevel - 1) + 21,
                    m * this.level, 12,
                    512, 256);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
                    i + 188 + (m * (this.level - 1)) - m * maxLevel /2, j + 81,
                    282 + (m * (this.level  - 1)), 33 * (maxLevel - 1) + 14,
                    m, 6,
                    512, 256);

            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 123, j + 25, 347, 39, 130, 16, 512, 256);
            context.drawText(this.textRenderer, enchant, i + 188 - textRenderer.getWidth(enchant) / 2, j + 29, ColorHelper.fullAlpha(0xad6b3f), false);

            int l = this.handler.getPlayerLevels();

            int color;
            Text text = inscriptionText(this.levelCost == 1 ? "level" : "levels", this.levelCost);

            if (this.client.player.isInCreativeMode() || l >= this.levelCost){
                color = -8323296;
                this.confirmationButton.active = true;
            } else{
                color = -40864;
                this.confirmationButton.active = false;
            }

            context.fill(i + 156, j + 71, i + 221, j + 79, 1325400064);

            context.drawText(this.textRenderer, text, i + 188 - textRenderer.getWidth(text) / 2, j + 71, color, true);
        } else {
            this.confirmationButton.active = false;
            if(!this.handler.selectedWords.isEmpty()){
                context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 123, j + 25, 347, 39, 130, 16, 512, 256);
                StringVisitable stringVisitable = textRenderer.getTextHandler().trimToWidth(this.enchantText, 159, Style.EMPTY);
                context.drawWrappedText(this.textRenderer, stringVisitable, i + 188 - textRenderer.getWidth(stringVisitable.getString()) / 2, j + 29, 159, ColorHelper.fullAlpha(0xad6b3f),false);
            }
        }

        if (this.handler.hasGem()){
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 130, j + 43, 282, 166, 26, 26, 512, 256);
        }

        this.catalystSlotIcon.render(this.handler, context, delta, this.x, this.y);

        StringBuilder stringBuilder = new StringBuilder();

        int m = 0;
        for(InscriptionWord word : this.handler.selectedWords){
            if (m != 0){
                stringBuilder.append(inscriptionText("linking_dash").getString());
            }
            stringBuilder.append(inscriptionText(word.asString()).getString());
            m++;
        }
        StringVisitable stringVisitable = textRenderer.getTextHandler().trimToWidth(Text.literal(stringBuilder.toString()), 159, Style.EMPTY);
        context.drawCenteredTextWithShadow(this.textRenderer, stringVisitable.getString(), i + 186, j + 11, Colors.WHITE);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        for (WidgetInscriptionButtonPage button : this.words) {
            int wordIndex = button.index + this.indexStartOffset;
            button.visible = wordIndex < this.sortedWords.size();
            if (button.visible) {
                button.word = this.sortedWords.get(wordIndex);
                button.unusable = wordIndex >= this.usableCount;
                button.selectedIndex = this.handler.selectedWords.indexOf(button.word);
                button.setMessage(inscriptionText(button.word.asString()).setStyle(Style.EMPTY.withStrikethrough(button.unusable)));
            }
        }

        super.render(context, mouseX, mouseY, delta);

        int i = (this.width - this.backgroundWidth) / 2;
        int j = (this.height - this.backgroundHeight) / 2;
        this.renderScrollbar(context, i, j);

        drawMouseoverTooltip(context, mouseX, mouseY);
    }

    private int maxScroll() {
        return Math.max(0, this.sortedWords.size() - this.words.length);
    }

    private void renderScrollbar(DrawContext context, int x, int y) {
        int i = maxScroll() + 1;
        if (i > 1) {
            int j = 153 - (27 + (i - 1) * 153 / i);
            int k = 1 + j / i + 153 / i;
            int m = Math.min(127, this.indexStartOffset * k);
            if (this.indexStartOffset == i - 1) {
                m = 127;
            }
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, SCROLLER_TEXTURE, x + 94, y + 22 + m, 6, 27);
        } else {
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, SCROLLER_DISABLED_TEXTURE, x + 94, y + 22, 6, 27);
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)) {
            this.indexStartOffset = MathHelper.clamp((int) ((double) this.indexStartOffset - verticalAmount), 0, maxScroll());
        }
        return true;
    }

    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        double mouseY = click.y();
        if (this.scrolling) {
            int j = this.y + 18;
            int k = j + 153;
            int l = maxScroll();
            float f = ((float)mouseY - (float)j - 13.5F) / ((float)(k - j) - 27.0F);
            f = f * (float)l + 0.5F;
            this.indexStartOffset = MathHelper.clamp((int)f, 0, l);
            return true;
        } else {
            return super.mouseDragged(click, deltaX, deltaY);
        }
    }

    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        this.scrolling = false;
        int i = (this.width - this.backgroundWidth) / 2;
        int j = (this.height - this.backgroundHeight) / 2;
        if (maxScroll() > 0 && mouseX > (double)(i + 94) && mouseX < (double)(i + 94 + 6) && mouseY > (double)(j + 22) && mouseY <= (double)(j + 22 + 153 + 1)) {
            this.scrolling = true;
        }

        return super.mouseClicked(click, doubled);
    }

    static class WidgetInscriptionButtonPage extends ButtonWidget {
        final int index;
        InscriptionWord word;
        int selectedIndex = -1;
        boolean unusable;

        private static final Identifier BUTTON_TEXTURE = MiddleEarth.id("word_button");
        private static final Identifier DISABLED_BUTTON_TEXTURE = MiddleEarth.id("word_button_disabled");
        private static final Identifier SELECTED_BUTTON_TEXTURE = MiddleEarth.id("word_button_selected");
        private static final Identifier HIGHLIGHTED_BUTTON_TEXTURE = MiddleEarth.id("word_button_highlighted");
        private static final Identifier BUTTON_MARKERS = MiddleEarth.id("inscription_table_markers");

        public WidgetInscriptionButtonPage(final int x, final int y, final int index, final ButtonWidget.PressAction onPress) {
            super(x, y, 86, 14, ScreenTexts.EMPTY, onPress, DEFAULT_NARRATION_SUPPLIER);
            this.index = index;
            this.visible = false;
        }

        @Override
        protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
            final int x = getX();
            final int y = getY();
            final int width = getWidth();
            final int height = getHeight();
            if (this.unusable){
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, DISABLED_BUTTON_TEXTURE, x, y, width, height, ColorHelper.getWhite(this.alpha));
            } else if (this.selectedIndex >= 0){
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, SELECTED_BUTTON_TEXTURE, x, y, width, height, ColorHelper.getWhite(this.alpha));
            } else if (this.isHovered()) {
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HIGHLIGHTED_BUTTON_TEXTURE, x, y, width, height, ColorHelper.getWhite(this.alpha));
            } else {
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, BUTTON_TEXTURE, x, y, width, height, ColorHelper.getWhite(this.alpha));
            }

            context.drawText(MinecraftClient.getInstance().textRenderer, this.getMessage(), x + 6, y + 3, this.unusable ? Colors.LIGHT_GRAY : Colors.WHITE, false);

            if(selectedIndex >= 0 && selectedIndex < 3) {
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, BUTTON_MARKERS, 16, 4,
                        4 * selectedIndex, 0, x + width - 8, y + 5, 4, 4, ColorHelper.getWhite(this.alpha));
            }
        }

        @Override
        public void playDownSound(SoundManager soundManager) {

        }
    }

    static class WidgetArrowButtonPage extends ButtonWidget {

        private static final Identifier BUTTON_TEXTURE = MiddleEarth.id("arrow_button");
        private static final Identifier BUTTON_UNAVAILABLE = MiddleEarth.id("arrow_button_unavailable");
        private static final Identifier HIGHLIGHTED_BUTTON_TEXTURE = MiddleEarth.id("arrow_button_highlighted");

        private long lastClickTime;

        public WidgetArrowButtonPage(final int x, final int y, final ButtonWidget.PressAction onPress) {
            super(x, y, 16, 11, ScreenTexts.EMPTY, onPress, DEFAULT_NARRATION_SUPPLIER);
        }

        @Override
        public void onClick(Click click, boolean doubled) {
            // doubled also counts a first click somewhere else
            long time = Util.getMeasuringTimeMs();
            if (time - this.lastClickTime >= 250) super.onClick(click, doubled);
            this.lastClickTime = time;
        }

        @Override
        protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
            if (this.isHovered() && this.active){
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HIGHLIGHTED_BUTTON_TEXTURE, this.getX(), this.getY(), this.getWidth(), this.getHeight(), ColorHelper.getWhite(this.alpha));
            } else if (this.active) {
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, BUTTON_TEXTURE, this.getX(), this.getY(), this.getWidth(), this.getHeight(), ColorHelper.getWhite(this.alpha));
            } else {
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, BUTTON_UNAVAILABLE, this.getX(), this.getY(), this.getWidth(), this.getHeight(), ColorHelper.getWhite(this.alpha));
            }
            this.drawLabel(context.getHoverListener(this, DrawContext.HoverType.NONE));
        }
    }
}