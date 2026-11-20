package net.sevenstars.middleearth.gui.rings;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.PageTurnWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.InscriptionScrollDataComponent;
import net.sevenstars.middleearth.item.items.rings.RingLore;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingLoreTomeRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingThemeRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingWordRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;
import net.sevenstars.middleearth.resources.datas.rings.RingScript;
import net.sevenstars.middleearth.resources.datas.rings.RingScrollTier;
import net.sevenstars.middleearth.resources.datas.rings.RingTheme;
import net.sevenstars.middleearth.resources.datas.rings.RingWord;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * An open Ring Lore Tome, drawn on the player book's art recoloured per tome. Spreads: contents (title, author, wear
 * and the page list), two lore pages per spread, then, once restored, the scrolls kept (a second contents, with the
 * inventory under the book) and one spread per kept scroll: its tier and lore, each word written in the scripts of
 * the tome's two themes, and a hint per polarity. The ribbon lies in the centre fold and follows the tome's wear: none
 * when ruined, worn while mending, and on a restored tome it turns to the scrolls kept and back.
 */
public class RingLoreTomeScreen extends HandledScreen<RingLoreTomeScreenHandler> {
    private static final int BOOK_WIDTH = 320;
    private static final int BOOK_HEIGHT = 220;
    private static final int TEXTURE_SIZE = 384;
    /** Book offset down the screen when no inventory shows, so it stays centred. */
    private static final int READING_OFFSET = 49;
    private static final int LEFT_X = 33;
    private static final int RIGHT_X = 171;
    private static final int PAGE_WIDTH = 116;
    private static final int TITLE_Y = 22;
    /** Scroll spreads start higher so three words of hints fit above the page-turn arrows. */
    private static final int SCROLL_TITLE_Y = 15;
    private static final int TEXT_Y = 44;
    private static final int LINE = 10;
    private static final int ENTRY = 11;
    private static final int LEFT_ENTRIES = 12;
    private static final int RIBBON_X = 160;
    private static final int RIBBON_Y = 13;
    private static final int RIBBON_W = 5;
    private static final int RIBBON_H = 214;
    private static final int WORN_RIBBON_H = 207;
    private static final float SMALL = 0.75F;
    private static final int INK = 0xFF2E2118;
    private static final int FADED = 0xFF7A6A58;
    private static final int HOVER = 0xFF8A4B12;
    private static final int[] POLARITY_INK = {0xFF8A6A12, 0xFF5A5A50, 0xFF7A1E1E};
    private static final String[] POLARITIES = {"hallowed", "unbound", "corrupted"};
    private static final String SCREEN = "screen." + MiddleEarth.MOD_ID + ".ring_lore_tome.";
    /** Overlay in the book's layout tearing both pages down to a scrap by the spine; the contents' torn mark below. */
    private static final Identifier TORN = MiddleEarth.id("textures/gui/ring_lore_tome/torn_page.png");
    private static final int TORN_HEIGHT = 232;
    private static final int TORN_SPLIT = 162;
    /** Where the stub's writing sits on the scrap left by the tear. */
    private static final int SCRAP_LEFT_X = 70;
    private static final int SCRAP_RIGHT_X = 168;
    private static final int SCRAP_WIDTH = 84;

    /** A spot that shows a tooltip when hovered: either lines of text or an item's own tooltip. */
    private record Hover(int x, int y, int width, int height, List<Text> lines, ItemStack stack) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private final List<Hover> hovers = new ArrayList<>();
    private int spread;
    private PageTurnWidget previous;
    private PageTurnWidget next;

    public RingLoreTomeScreen(RingLoreTomeScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = BOOK_WIDTH;
        backgroundHeight = 318;
    }

    @Override
    protected void init() {
        super.init();
        previous = addDrawableChild(new PageTurnWidget(0, 0, false, button -> turn(-1), true));
        next = addDrawableChild(new PageTurnWidget(0, 0, true, button -> turn(1), true));
        update();
    }

    private RegistryWrapper.WrapperLookup lookup() {
        return client.world.getRegistryManager();
    }

    private Optional<RingLoreTome> tomeData() {
        return RingLoreTomeRegistry.get(lookup(), RingLore.tome(handler.tome()));
    }

    private List<RegistryEntry.Reference<RingLorePage>> contents() {
        return client == null || client.world == null || RingLore.tome(handler.tome()) == null ? List.of()
                : RingLorePageRegistry.pagesOf(lookup(), RingLore.tome(handler.tome()));
    }

    private int wear() {
        return RingLore.wear(handler.tome(), lookup());
    }

    /** Slot indices of the scrolls kept, in order. */
    private List<Integer> kept() {
        List<Integer> kept = new ArrayList<>();
        for (int i = 0; i < RingLoreTomeScreenHandler.SCROLL_SLOTS; i++) {
            if (!handler.getSlot(i).getStack().isEmpty()) {
                kept.add(i);
            }
        }
        return kept;
    }

    private int loreSpreads() {
        return (contents().size() + 1) / 2;
    }

    private int scrollContents() {
        return handler.restored() ? loreSpreads() + 1 : -1;
    }

    private int lastSpread() {
        return handler.restored() ? scrollContents() + kept().size() : loreSpreads();
    }

    private boolean onScrolls() {
        return spread == scrollContents();
    }

    private int bookY() {
        return onScrolls() ? y : y + READING_OFFSET;
    }

    private void turn(int by) {
        spread = Math.max(0, Math.min(lastSpread(), spread + by));
        update();
    }

    private void update() {
        handler.scrollsShown = onScrolls();
        int by = bookY();
        previous.setPosition(x + 40, by + 182);
        next.setPosition(x + BOOK_WIDTH - 63, by + 182);
        previous.visible = spread > 0;
        next.visible = spread < lastSpread();
    }

    private Identifier texture() {
        String name = tomeData().map(RingLoreTome::texture).orElse("craft_of_the_mirdain");
        Identifier id = MiddleEarth.id("textures/gui/ring_lore_tome/" + name + ".png");
        return client.getResourceManager().getResource(id).isPresent() ? id
                : MiddleEarth.id("textures/gui/ring_lore_tome/craft_of_the_mirdain.png");
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        hovers.clear();
        Identifier texture = texture();
        int by = bookY();
        if (onScrolls()) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x + RingLoreTomeScreenHandler.INVENTORY_X,
                    y + RingLoreTomeScreenHandler.INVENTORY_Y, 0, 224, 176, 90, TEXTURE_SIZE, TEXTURE_SIZE);
            for (Slot slot : handler.slots.subList(RingLoreTomeScreenHandler.SCROLL_SLOTS, handler.slots.size())) {
                context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x + slot.x - 1, y + slot.y - 1, 340, 0, 18, 18,
                        TEXTURE_SIZE, TEXTURE_SIZE);
            }
        }
        context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, by, 0, 0, BOOK_WIDTH, BOOK_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        if (spread == 0) {
            drawContents(context, by, mouseX, mouseY);
        } else if (onScrolls()) {
            drawScrollContents(context, by, mouseX, mouseY);
        } else if (handler.restored() && spread > scrollContents()) {
            drawScroll(context, handler.getSlot(kept().get(spread - scrollContents() - 1)).getStack(), by);
        } else {
            List<RegistryEntry.Reference<RingLorePage>> pages = contents();
            int first = (spread - 1) * 2;
            drawLorePage(context, pages, first, x + LEFT_X, by);
            drawLorePage(context, pages, first + 1, x + RIGHT_X, by);
        }
        int wear = wear();
        if (wear == RingLore.RESTORED) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x + RIBBON_X, by + RIBBON_Y,
                    overRibbon(mouseX, mouseY) ? 328 : 322, 0, RIBBON_W, RIBBON_H, TEXTURE_SIZE, TEXTURE_SIZE);
        } else if (wear == RingLore.MENDING) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x + RIBBON_X, by + RIBBON_Y, 334, 0,
                    RIBBON_W, WORN_RIBBON_H, TEXTURE_SIZE, TEXTURE_SIZE);
        }
    }

    private void drawContents(DrawContext context, int by, int mouseX, int mouseY) {
        ItemStack tome = handler.tome();
        RegistryKey<RingLoreTome> key = RingLore.tome(tome);
        int lx = x + LEFT_X;
        int ly = by + TITLE_Y;
        RingLoreTome data = tomeData().orElse(null);
        if (data != null) {
            ly = centredWrapped(context, data.title().copy().formatted(Formatting.BOLD), lx, ly, INK) + 4;
            ly = centredWrapped(context, Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.author", data.author())
                    .formatted(Formatting.ITALIC), lx, ly, FADED) + LINE;
        }
        if (key != null) {
            int total = RingLore.pageCount(lookup(), key);
            int restored = RingLore.restored(tome, lookup(), key);
            ly = centredWrapped(context, Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.wear."
                    + RingLore.wear(restored, total)), lx, ly, INK);
            ly = centredWrapped(context, Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.pages", restored, total),
                    lx, ly, INK) + LINE;
            if (handler.restored()) {
                long scrolls = tome.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).streamNonEmpty().count();
                ly = centredWrapped(context, Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.scrolls", scrolls,
                        RingLoreTomeScreenHandler.SCROLL_SLOTS), lx, ly, INK) + LINE;
                centredWrapped(context, Text.translatable(SCREEN + "ribbon").formatted(Formatting.ITALIC), lx, ly, FADED);
            } else {
                centredWrapped(context, Text.translatable(SCREEN + "missing").formatted(Formatting.ITALIC), lx, ly, FADED);
            }
        }
        int rx = x + RIGHT_X;
        centredWrapped(context, Text.translatable(SCREEN + "contents").formatted(Formatting.BOLD, Formatting.UNDERLINE),
                rx, by + TITLE_Y, INK);
        List<RegistryKey<RingLorePage>> bound = RingLore.pages(tome);
        List<RegistryEntry.Reference<RingLorePage>> pages = contents();
        for (int i = 0; i < pages.size(); i++) {
            boolean known = bound.contains(pages.get(i).registryKey());
            Text line = Text.translatable(RingLorePageRegistry.translationKey(pages.get(i).registryKey()));
            int lineY = contentsLineY(by, i);
            int color = overContentsLine(mouseX, mouseY, by, i) ? HOVER : known ? INK : FADED;
            int indent = known ? 0 : 9;
            if (!known) {
                context.drawTexture(RenderPipelines.GUI_TEXTURED, TORN, rx, lineY - 1, 0, 222, 7, 9, BOOK_WIDTH, TORN_HEIGHT);
            }
            context.drawText(textRenderer, textRenderer.trimToWidth(line, PAGE_WIDTH - indent).getString(), rx + indent, lineY, color, false);
        }
    }

    private int contentsLineY(int by, int index) {
        return by + TEXT_Y + index * (LINE + 4);
    }

    private boolean overContentsLine(double mouseX, double mouseY, int by, int index) {
        int lineY = contentsLineY(by, index);
        return mouseX >= x + RIGHT_X && mouseX < x + RIGHT_X + PAGE_WIDTH && mouseY >= lineY - 2 && mouseY < lineY + LINE;
    }

    private void drawLorePage(DrawContext context, List<RegistryEntry.Reference<RingLorePage>> pages, int index, int px, int by) {
        if (index >= pages.size()) {
            return;
        }
        RegistryKey<RingLorePage> key = pages.get(index).registryKey();
        boolean known = RingLore.pages(handler.tome()).contains(key);
        String translation = RingLorePageRegistry.translationKey(key);
        if (known) {
            int ly = centredWrapped(context, Text.translatable(translation).formatted(Formatting.BOLD), px, by + TITLE_Y, INK) + 6;
            context.drawWrappedText(textRenderer, Text.translatable(translation + ".text"), px, ly, PAGE_WIDTH, INK, false);
            return;
        }
        drawTornPage(context, translation, px == x + LEFT_X, by);
    }

    /** A page not yet found: torn down to a scrap by the spine, holding its title, word stubs and where the rest went. */
    private void drawTornPage(DrawContext context, String translation, boolean left, int by) {
        int u = left ? 0 : TORN_SPLIT;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TORN, x + u, by, u, 0, left ? TORN_SPLIT : BOOK_WIDTH - TORN_SPLIT,
                BOOK_HEIGHT, BOOK_WIDTH, TORN_HEIGHT);
        int sx = x + (left ? SCRAP_LEFT_X : SCRAP_RIGHT_X);
        int ly = by + TITLE_Y;
        for (OrderedText line : textRenderer.wrapLines(Text.translatable(translation).formatted(Formatting.BOLD), SCRAP_WIDTH)) {
            context.drawText(textRenderer, line, sx + (SCRAP_WIDTH - textRenderer.getWidth(line)) / 2, ly, FADED, false);
            ly += LINE;
        }
        Text fragment = Text.translatableWithFallback(translation + ".fragment",
                Text.translatable("screen." + MiddleEarth.MOD_ID + ".ring_lore.lost_text").getString()).formatted(Formatting.ITALIC);
        ly = small(context, fragment, sx, ly + 4, SCRAP_WIDTH, INK, false) + 5;
        small(context, Text.translatableWithFallback(translation + ".where", "").formatted(Formatting.ITALIC), sx, ly,
                SCRAP_WIDTH, FADED, false);
    }

    /** Scrolls kept: 12 entries on the left page under the heading, 15 on the right, and the help line. */
    private int[] entryAt(int index, int by) {
        return index < LEFT_ENTRIES ? new int[]{x + LEFT_X, by + TITLE_Y + 16 + index * ENTRY}
                : new int[]{x + RIGHT_X, by + TITLE_Y + (index - LEFT_ENTRIES) * ENTRY};
    }

    private boolean overEntry(double mouseX, double mouseY, int index) {
        int[] at = entryAt(index, bookY());
        return mouseX >= at[0] && mouseX < at[0] + PAGE_WIDTH && mouseY >= at[1] - 1 && mouseY < at[1] + ENTRY - 1;
    }

    private void drawScrollContents(DrawContext context, int by, int mouseX, int mouseY) {
        centredWrapped(context, Text.translatable(SCREEN + "scrolls").formatted(Formatting.BOLD, Formatting.UNDERLINE),
                x + LEFT_X, by + TITLE_Y, INK);
        List<Integer> kept = kept();
        if (kept.isEmpty()) {
            centredWrapped(context, Text.translatable(SCREEN + "scrolls_empty").formatted(Formatting.ITALIC), x + LEFT_X,
                    by + TEXT_Y, FADED);
        }
        for (int i = 0; i < kept.size(); i++) {
            ItemStack stack = handler.getSlot(kept.get(i)).getStack();
            InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
            int[] at = entryAt(i, by);
            boolean over = overEntry(mouseX, mouseY, i);
            Text name = scroll == null ? stack.getName() : scroll.word()
                    .<Text>map(word -> Text.translatable(SCREEN + "scroll_entry_word", Text.translatable(scroll.tier().translationKey()),
                            Text.translatable(RingWordRegistry.translationKey(word))))
                    .orElseGet(() -> scrollName(scroll.tier()));
            String line = (i + 1) + ". " + name.getString();
            context.drawText(textRenderer, textRenderer.trimToWidth(line, PAGE_WIDTH), at[0], at[1],
                    over ? HOVER : scroll == null ? INK : tierInk(scroll.tier()), false);
            hovers.add(new Hover(at[0], at[1] - 1, PAGE_WIDTH, ENTRY, List.of(), stack));
        }
        small(context, Text.translatable(SCREEN + "scrolls_help").formatted(Formatting.ITALIC), x + LEFT_X,
                by + TITLE_Y + 16 + LEFT_ENTRIES * ENTRY + 2, PAGE_WIDTH, FADED, true);
    }

    private Text scrollName(RingScrollTier tier) {
        return Text.translatable(SCREEN + "scroll_entry", Text.translatable(tier.translationKey()));
    }

    private static int tierInk(RingScrollTier tier) {
        return switch (tier) {
            case TATTERED -> FADED;
            case SCRIBED -> INK;
            case SEALED -> 0xFF1E5A6E;
            case ANCIENT -> 0xFF6A2A7A;
        };
    }

    /** One kept scroll: tier, lore and its word in the tome's scripts on the left; the word's hints on the right. */
    private void drawScroll(DrawContext context, ItemStack stack, int by) {
        InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
        if (scroll == null) {
            return;
        }
        int px = x + LEFT_X;
        int ly = centredWrapped(context, scrollName(scroll.tier()).copy().formatted(Formatting.BOLD), px, by + SCROLL_TITLE_Y,
                tierInk(scroll.tier())) + 1;
        ly = small(context, Text.translatable(scroll.tier().translationKey() + ".lore").formatted(Formatting.ITALIC), px, ly,
                PAGE_WIDTH, FADED, true) + 4;
        if (scroll.unread()) {
            centredWrapped(context, Text.translatable(SCREEN + "unread").formatted(Formatting.ITALIC), px, ly, FADED);
            return;
        }
        List<RegistryKey<RingTheme>> themes = tomeData().map(RingLoreTome::themes).orElse(List.of());
        int column = PAGE_WIDTH / 2 + 2;
        for (int t = 0; t < Math.min(2, themes.size()); t++) {
            int color = themeInk(themes.get(t));
            small(context, Text.translatable(RingThemeRegistry.translationKey(themes.get(t))).formatted(Formatting.UNDERLINE),
                    px + t * column, ly, column - 4, color, false);
        }
        if (!themes.isEmpty()) {
            ly += 9;
        }
        int ry = by + SCROLL_TITLE_Y;
        for (RegistryKey<RingWord> key : scroll.word().stream().toList()) {
            Optional<RegistryEntry.Reference<RingWord>> entry = lookup().getOptional(DynamicRegistriesME.RING_WORD)
                    .flatMap(registry -> registry.getOptional(key));
            if (entry.isEmpty()) {
                continue;
            }
            RingWord word = entry.get().value();
            int ink = darken(word.rarity().color().getRgb(), 0.6F);
            MutableText name = Text.translatable(RingWordRegistry.translationKey(key));
            context.drawText(textRenderer, name, px, ly, ink, false);
            ly = small(context, Text.translatable(SCREEN + "word_meta", Text.translatable(word.rarity().translationKey()),
                    Text.translatable(word.aspect().translationKey()), word.minSlots()), px, ly + 9, PAGE_WIDTH, FADED, false) + 1;
            for (int t = 0; t < Math.min(2, themes.size()); t++) {
                drawForm(context, entry.get(), themes.get(t), px + t * column, ly);
            }
            ly += 17;

            context.drawText(textRenderer, name, x + RIGHT_X, ry, ink, false);
            ry += 10;
            for (int p = 0; p < POLARITIES.length; p++) {
                Text hint = Text.literal("• ").append(Text.translatable(RingWordRegistry.translationKey(key) + "." + POLARITIES[p]));
                int top = ry;
                ry = small(context, hint, x + RIGHT_X + 2, ry, PAGE_WIDTH - 2, POLARITY_INK[p], false) + 1;
                hovers.add(new Hover(x + RIGHT_X, top, PAGE_WIDTH, ry - top,
                        List.of(Text.translatable(SCREEN + POLARITIES[p])), ItemStack.EMPTY));
            }
            ry += 4;
        }
    }

    /** A word's form in one theme, written in that theme's script, or a faded "no word" if the theme can't take it. */
    private void drawForm(DrawContext context, RegistryEntry.Reference<RingWord> word, RegistryKey<RingTheme> themeKey, int fx, int fy) {
        Optional<RegistryEntry.Reference<RingTheme>> theme = RingThemeRegistry.get(lookup(), themeKey);
        String form = word.value().forms().get(themeKey);
        Text themeName = Text.translatable(RingThemeRegistry.translationKey(themeKey));
        if (theme.isEmpty() || form == null || !word.isIn(theme.get().value().words()) || theme.get().value().script().isEmpty()) {
            small(context, Text.translatable(SCREEN + "no_word").formatted(Formatting.ITALIC), fx, fy + 4, 50, FADED, false);
            hovers.add(new Hover(fx, fy, 50, 14, List.of(Text.translatable(SCREEN + "no_word.tooltip", themeName)), ItemStack.EMPTY));
            return;
        }
        int width = drawScript(context, theme.get().value().script().get(), form, fx, fy + 2, themeInk(themeKey));
        hovers.add(new Hover(fx, fy, Math.max(width, 8), 16, List.of(Text.translatable(SCREEN + "form", form, themeName)),
                ItemStack.EMPTY));
    }

    /** Draws a word in a script's font, each mark centred over its letter; returns the width drawn. */
    private int drawScript(DrawContext context, RingScript script, String form, int gx, int gy, int color) {
        Style style = Style.EMPTY.withFont(new net.minecraft.text.StyleSpriteSource.Font(script.font()));
        int cx = gx;
        for (RingScript.Glyph glyph : script.write(form)) {
            Text base = Text.literal(String.valueOf(glyph.base())).setStyle(style);
            int baseWidth = textRenderer.getWidth(base);
            context.drawText(textRenderer, base, cx, gy, color, false);
            if (glyph.mark() != 0) {
                Text mark = Text.literal(String.valueOf(glyph.mark())).setStyle(style);
                context.drawText(textRenderer, mark, cx + (baseWidth - textRenderer.getWidth(mark)) / 2, gy, color, false);
            }
            cx += baseWidth + 1;
        }
        return cx - gx;
    }

    private int themeInk(RegistryKey<RingTheme> key) {
        return RingThemeRegistry.get(lookup(), key).map(theme -> darken(theme.value().color().getRgb(), 0.55F)).orElse(INK);
    }

    private static int darken(int rgb, float by) {
        int r = Math.round((rgb >> 16 & 0xFF) * by);
        int g = Math.round((rgb >> 8 & 0xFF) * by);
        int b = Math.round((rgb & 0xFF) * by);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Draws text wrapped to the page width, each line centred on the page; returns the y below it. */
    private int centredWrapped(DrawContext context, Text text, int px, int py, int color) {
        for (OrderedText line : textRenderer.wrapLines(text, PAGE_WIDTH)) {
            context.drawText(textRenderer, line, px + (PAGE_WIDTH - textRenderer.getWidth(line)) / 2, py, color, false);
            py += LINE;
        }
        return py;
    }

    /** Draws text at three-quarter size wrapped to {@code width}; returns the y below it. */
    private int small(DrawContext context, Text text, int px, int py, int width, int color, boolean centred) {
        int scaledWidth = (int) (width / SMALL);
        List<OrderedText> lines = textRenderer.wrapLines(text, scaledWidth);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(px, py);
        context.getMatrices().scale(SMALL, SMALL);
        int ly = 0;
        for (OrderedText line : lines) {
            context.drawText(textRenderer, line, centred ? (scaledWidth - textRenderer.getWidth(line)) / 2 : 0, ly, color, false);
            ly += 9;
        }
        context.getMatrices().popMatrix();
        return py + Math.round(ly * SMALL);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
    }

    private boolean overRibbon(double mouseX, double mouseY) {
        int by = bookY();
        return mouseX >= x + RIBBON_X && mouseX < x + RIBBON_X + RIBBON_W && mouseY >= by + RIBBON_Y && mouseY < by + RIBBON_Y + RIBBON_H;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        if (button == 0) {
            if (handler.restored() && overRibbon(mouseX, mouseY)) {
                spread = onScrolls() ? 0 : scrollContents();
                update();
                playPageTurn();
                return true;
            }
            if (spread == 0) {
                for (int i = 0; i < contents().size(); i++) {
                    if (overContentsLine(mouseX, mouseY, bookY(), i)) {
                        spread = i / 2 + 1;
                        update();
                        playPageTurn();
                        return true;
                    }
                }
            } else if (onScrolls()) {
                List<Integer> kept = kept();
                for (int i = 0; i < kept.size(); i++) {
                    if (overEntry(mouseX, mouseY, i)) {
                        if (client.isShiftPressed()) {
                            client.interactionManager.clickButton(handler.syncId, kept.get(i));
                        } else {
                            spread = scrollContents() + 1 + i;
                            update();
                        }
                        playPageTurn();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(new Click(mouseX, mouseY, click.buttonInfo()), doubled);
    }

    private void playPageTurn() {
        client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F));
    }

    @Override
    protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top) {
        int by = bookY();
        boolean overBook = mouseX >= left && mouseX < left + BOOK_WIDTH && mouseY >= by && mouseY < by + BOOK_HEIGHT;
        boolean overInventory = onScrolls() && mouseX >= left + RingLoreTomeScreenHandler.INVENTORY_X
                && mouseX < left + RingLoreTomeScreenHandler.INVENTORY_X + 176
                && mouseY >= top + RingLoreTomeScreenHandler.INVENTORY_Y && mouseY < top + RingLoreTomeScreenHandler.INVENTORY_Y + 90;
        return !overBook && !overInventory && !overRibbon(mouseX, mouseY);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (spread > lastSpread()) {
            spread = lastSpread();
        }
        if (handler.scrollsShown != onScrolls() || next.visible != spread < lastSpread()) {
            update();
        }
        super.render(context, mouseX, mouseY, delta);
        for (Hover hover : hovers) {
            if (hover.contains(mouseX, mouseY)) {
                if (!hover.stack().isEmpty()) {
                    context.drawItemTooltip(textRenderer, hover.stack(), mouseX, mouseY);
                } else {
                    context.drawTooltip(textRenderer, hover.lines(), mouseX, mouseY);
                }
                return;
            }
        }
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
