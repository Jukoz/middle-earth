package net.sevenstars.middleearth.features.carving.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.sevenstars.middleearth.features.carving.CarvingScript;
import net.sevenstars.middleearth.resources.datas.rings.RingScript;

import java.util.ArrayList;
import java.util.List;

/** Lays typed Latin out in a carving's script: letters through the ring transliteration, digits and marks as typed. */
@Environment(EnvType.CLIENT)
public final class CarvedText {
    public static final int ITHILDIN = 0xCFE3FF;
    private static final int SPACE = 5;

    public record Piece(Text text, int x) {
    }

    public record Line(List<Piece> pieces, int width) {
    }

    private CarvedText() {
    }

    public static int lineHeight(CarvingScript script) {
        return script.font() == null ? 10 : 17;
    }

    // script fonts have ascent 12 against the common font's 7, so their glyphs start 5 above the line's y
    public static int topOffset(CarvingScript script) {
        return script.font() == null ? 0 : 5;
    }

    public static Line layout(TextRenderer font, CarvingScript script, String line) {
        List<Piece> pieces = new ArrayList<>();
        if (script.font() == null) {
            Text text = Text.literal(line);
            pieces.add(new Piece(text, 0));
            return new Line(pieces, font.getWidth(text));
        }
        Style style = Style.EMPTY.withFont(new StyleSpriteSource.Font(script.font()));
        int x = 0;
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (c == ' ') {
                boolean between = x > 0 && i + 1 < line.length() && line.charAt(i + 1) != ' ';
                if (script.wordDivider() != 0 && between) {
                    Text dot = Text.literal(String.valueOf(script.wordDivider())).setStyle(style);
                    pieces.add(new Piece(dot, x + 1));
                    x += font.getWidth(dot) + 3;
                } else {
                    x += SPACE;
                }
                i++;
            } else if (Character.isLetter(c) || c == '\'') {
                int end = i;
                while (end < line.length() && (Character.isLetter(line.charAt(end)) || line.charAt(end) == '\'')) end++;
                for (RingScript.Glyph glyph : script.write(line.substring(i, end))) {
                    Text base = Text.literal(String.valueOf(glyph.base())).setStyle(style);
                    int width = font.getWidth(base);
                    pieces.add(new Piece(base, x));
                    if (glyph.mark() != 0) {
                        Text mark = Text.literal(String.valueOf(glyph.mark())).setStyle(style);
                        pieces.add(new Piece(mark, x + (width - font.getWidth(mark)) / 2));
                    }
                    x += width + 1;
                }
                i = end;
            } else {
                // digits and punctuation stay in common letters, sat on the script's baseline
                Text plain = Text.literal(String.valueOf(c));
                pieces.add(new Piece(plain, x));
                x += font.getWidth(plain) + 1;
                i++;
            }
        }
        return new Line(pieces, Math.max(0, x - 1));
    }

    /** Groove and lip colours from the stone's own map colour: a shadowed cut with a lit lower edge. */
    public static int groove(BlockState state, BlockView world, BlockPos pos) {
        return shade(stone(state, world, pos), 0.45F);
    }

    public static int lip(BlockState state, BlockView world, BlockPos pos) {
        int rgb = stone(state, world, pos);
        int r = Math.min(255, Math.round((rgb >> 16 & 0xFF) * 1.08F + 6));
        int g = Math.min(255, Math.round((rgb >> 8 & 0xFF) * 1.08F + 6));
        int b = Math.min(255, Math.round((rgb & 0xFF) * 1.08F + 6));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int stone(BlockState state, BlockView world, BlockPos pos) {
        MapColor color = state.getMapColor(world, pos);
        return color == null || color.color == 0 ? 0x707070 : color.color;
    }

    private static int shade(int rgb, float by) {
        int r = Math.round((rgb >> 16 & 0xFF) * by);
        int g = Math.round((rgb >> 8 & 0xFF) * by);
        int b = Math.round((rgb & 0xFF) * by);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
