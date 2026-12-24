package net.sevenstars.middleearth.features.boardgames.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.boardgames.block.BoardGameBlock;
import net.sevenstars.middleearth.features.boardgames.block.BoardGameBlockEntity;
import net.sevenstars.middleearth.features.boardgames.block.KnucklebonesBlock;
import net.sevenstars.middleearth.features.boardgames.block.KnucklebonesBlockEntity;
import net.sevenstars.middleearth.features.boardgames.block.Seats;
import net.sevenstars.middleearth.features.boardgames.rules.CellGame;
import net.sevenstars.middleearth.features.boardgames.rules.KnucklebonesGame;
import net.sevenstars.middleearth.features.boardgames.rules.MerelsGame;
import net.sevenstars.middleearth.features.boardgames.rules.SowingGame;

import java.util.ArrayList;
import java.util.List;

/**
 * A few lines under the crosshair while it rests on a game: whose turn it is and who holds each side, what a click
 * will do next, counts the board cannot show plainly (men in hand, captured counters, a pit's contents), knucklebones
 * scores, and the result once the game is over. Everything comes from the synced block entity.
 */
@Environment(EnvType.CLIENT)
public final class BoardGameHud {
    private static final String KEY = "boardgame.middle-earth.";
    private static final int TOP_GAP = 14, LINE = 10;

    private BoardGameHud() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || client.currentScreen != null || client.options.hudHidden) return;
        if (!(client.crosshairTarget instanceof BlockHitResult hit)) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = client.world.getBlockState(pos);
        List<Text> lines = new ArrayList<>();
        if (state.getBlock() instanceof BoardGameBlock
            && client.world.getBlockEntity(BoardGameBlock.originPos(state, pos)) instanceof BoardGameBlockEntity board) {
            boardLines(board, board.cellAt(hit.getPos()), lines);
        } else if (state.getBlock() instanceof KnucklebonesBlock
            && client.world.getBlockEntity(pos) instanceof KnucklebonesBlockEntity mat) {
            knucklebonesLines(mat, lines);
        } else {
            return;
        }
        int x = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 2 + TOP_GAP;
        for (Text line : lines) {
            context.drawCenteredTextWithShadow(client.textRenderer, line, x, y, 0xFFFFFFFF);
            y += LINE;
        }
    }

    private static Text seatName(Seats seats, int seat) {
        return seats.held(seat) ? Text.literal(seats.name(seat))
            : Text.translatable(KEY + "hud.open_seat").formatted(Formatting.GRAY);
    }

    private static void boardLines(BoardGameBlockEntity board, int cell, List<Text> lines) {
        CellGame game = board.game();
        String kind = board.kind().key;
        if (game.over()) {
            int winner = game.winner();
            lines.add((winner == CellGame.DRAW
                ? Text.translatable(KEY + kind + ".draw")
                : Text.translatable(KEY + kind + ".won." + winner, board.who(winner))).formatted(Formatting.GOLD));
            lines.add(Text.translatable(KEY + "hud.reset").formatted(Formatting.GRAY));
            return;
        }
        int seat = game.toMove();
        lines.add(Text.translatable(KEY + "hud.to_move", Text.translatable(KEY + kind + ".side." + seat),
            seatName(board.seats(), seat)));
        if (game instanceof MerelsGame merels) {
            if (merels.removing()) {
                lines.add(Text.translatable(KEY + "hud.merels.remove").formatted(Formatting.YELLOW));
            } else if (merels.inHand(0) + merels.inHand(1) > 0) {
                lines.add(Text.translatable(KEY + "hud.merels.in_hand", merels.inHand(0), merels.inHand(1)).formatted(Formatting.GRAY));
            }
        }
        if (game instanceof SowingGame sowing) {
            lines.add(Text.translatable(KEY + "hud.sowing.stores", sowing.store(0), sowing.store(1)).formatted(Formatting.GRAY));
            if (cell != CellGame.NONE) lines.add(Text.translatable(KEY + "hud.sowing.pit", sowing.pieceAt(cell)));
        }
        if (game.selected() != CellGame.NONE) {
            lines.add(Text.translatable(KEY + "hud.selected").formatted(Formatting.GRAY));
        }
    }

    private static void knucklebonesLines(KnucklebonesBlockEntity mat, List<Text> lines) {
        KnucklebonesGame game = mat.game();
        Seats seats = mat.seats();
        String k = KEY + "hud.knucklebones.";
        if (game.over()) {
            lines.add(Text.translatable(KEY + "knucklebones.won", seats.name(game.winner()), game.score(game.winner()))
                .formatted(Formatting.GOLD));
        } else if (!game.started()) {
            lines.add(Text.translatable(k + "waiting", game.seatedCount()));
            for (int s = 0; s < KnucklebonesGame.MAX_SEATS; s++) {
                if (game.seated(s)) {
                    lines.add(Text.translatable(k + "first", seats.name(s)).formatted(Formatting.GRAY));
                    break;
                }
            }
        } else if (game.current() != KnucklebonesGame.NONE) {
            String who = seats.name(game.current());
            lines.add(game.throwingOff()
                ? Text.translatable(k + "throw_off", who).formatted(Formatting.YELLOW)
                : Text.translatable(k + "turn", who, KnucklebonesGame.THROWS_PER_TURN - game.throwsLeft() + 1, game.turnPoints()));
        }
        if (game.started()) {
            for (int s = 0; s < KnucklebonesGame.MAX_SEATS; s++) {
                if (game.seated(s)) {
                    Text line = Text.translatable(k + "seat", seats.name(s), game.score(s));
                    lines.add(s == game.current() ? line.copy().formatted(Formatting.WHITE) : line.copy().formatted(Formatting.GRAY));
                }
            }
            if (game.lastSeat() != KnucklebonesGame.NONE) {
                String sides = game.face(0) + "-" + game.face(1) + "-" + game.face(2) + "-" + game.face(3);
                Text named = game.lastThrow() == KnucklebonesGame.Throw.PLAIN ? Text.literal(sides)
                    : Text.translatable(KEY + "knucklebones.throw." + game.lastThrow().name().toLowerCase())
                        .append(" (" + sides + ")");
                lines.add(Text.translatable(k + "last", named).formatted(Formatting.GRAY));
            }
        }
        if (game.over()) lines.add(Text.translatable(KEY + "hud.reset").formatted(Formatting.GRAY));
    }
}
