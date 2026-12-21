package net.sevenstars.middleearth.features.cooking.compat;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemConvertible;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** A cooking station's REI page: the inputs in a row, an arrow, the outputs, and the display's note beneath. */
@Environment(EnvType.CLIENT)
public class CookingCategory implements DisplayCategory<CookingDisplay> {
    private final CategoryIdentifier<CookingDisplay> id;
    private final Text title;
    private final ItemConvertible icon;

    public CookingCategory(CategoryIdentifier<CookingDisplay> id, Text title, ItemConvertible icon) {
        this.id = id;
        this.title = title;
        this.icon = icon;
    }

    @Override
    public CategoryIdentifier<? extends CookingDisplay> getCategoryIdentifier() {
        return id;
    }

    @Override
    public Text getTitle() {
        return title;
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(icon);
    }

    @Override
    public int getDisplayHeight() {
        return 60;
    }

    @Override
    public int getDisplayWidth(CookingDisplay display) {
        return Math.max(150, 18 * (display.getInputEntries().size() + display.getOutputEntries().size()) + 50);
    }

    @Override
    public List<Widget> setupDisplay(CookingDisplay display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        int ins = display.getInputEntries().size(), outs = display.getOutputEntries().size();
        int width = 18 * ins + 30 + 26 * outs;
        int x = bounds.getCenterX() - width / 2, y = bounds.y + 7;
        for (int i = 0; i < ins; i++) {
            widgets.add(Widgets.createSlot(new Point(x + 18 * i, y)).entries(display.getInputEntries().get(i)).markInput());
        }
        x += 18 * ins + 4;
        widgets.add(Widgets.createArrow(new Point(x, y)));
        x += 28;
        for (int i = 0; i < outs; i++) {
            widgets.add(Widgets.createResultSlotBackground(new Point(x + 4 + 26 * i, y)));
            widgets.add(Widgets.createSlot(new Point(x + 4 + 26 * i, y)).entries(display.getOutputEntries().get(i)).disableBackground().markOutput());
        }
        if (!display.note().isEmpty()) {
            // wrapped to the page so long notes don't run past REI's window
            Text note = Text.translatable(display.note(), display.args().toArray());
            List<StringVisitable> lines = MinecraftClient.getInstance().textRenderer.getTextHandler().wrapLines(note, bounds.width - 8, Style.EMPTY);
            for (int i = 0; i < Math.min(3, lines.size()); i++) {
                widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 28 + 10 * i),
                    Text.literal(lines.get(i).getString())).noShadow().color(0xFF404040, 0xFFBBBBBB));
            }
        }
        return widgets;
    }
}
