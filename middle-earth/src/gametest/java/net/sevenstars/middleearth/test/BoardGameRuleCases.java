package net.sevenstars.middleearth.test;

import net.sevenstars.middleearth.features.boardgames.rules.CellGame;
import net.sevenstars.middleearth.features.boardgames.rules.Click;
import net.sevenstars.middleearth.features.boardgames.rules.HuntGame;
import net.sevenstars.middleearth.features.boardgames.rules.KnucklebonesGame;
import net.sevenstars.middleearth.features.boardgames.rules.MerelsGame;
import net.sevenstars.middleearth.features.boardgames.rules.SoldiersGame;
import net.sevenstars.middleearth.features.boardgames.rules.SowingGame;

/**
 * Rule checks for the five board games. They use only the rules classes, so {@link BoardGameTests} runs them as game
 * tests and they can also be run on their own.
 */
public final class BoardGameRuleCases {
    private BoardGameRuleCases() {
    }

    static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    private static int c(int size, int x, int y) {
        return y * size + x;
    }

    private static void move(CellGame game, int from, int to) {
        check(game.click(from).kind() == Click.Kind.SELECT, "select " + from);
        Click click = game.click(to);
        check(click.changed(), "move " + from + " -> " + to + " refused: " + click.reason());
    }

    // ---- Noldorin king's board ----

    public static void huntStartPosition() {
        HuntGame g = new HuntGame();
        int a = 0, d = 0, k = 0;
        for (int i = 0; i < g.cells(); i++) {
            if (g.pieceAt(i) == HuntGame.ATTACKER) a++;
            if (g.pieceAt(i) == HuntGame.DEFENDER) d++;
            if (g.pieceAt(i) == HuntGame.KING) k++;
        }
        check(a == 8 && d == 4 && k == 1, "8 attackers, 4 defenders, 1 king");
        check(g.pieceAt(HuntGame.THRONE) == HuntGame.KING, "king on the throne");
        check(g.toMove() == 0, "attackers move first");
        check(g.click(HuntGame.THRONE).kind() == Click.Kind.REFUSED, "defenders cannot move first");
    }

    public static void huntRookMovesAndRestrictedSquares() {
        HuntGame g = new HuntGame();
        int[] b = new int[49];
        b[c(7, 1, 0)] = HuntGame.ATTACKER;
        b[c(7, 3, 2)] = HuntGame.ATTACKER;
        b[c(7, 6, 6)] = HuntGame.KING;
        b[c(7, 5, 5)] = HuntGame.DEFENDER;
        g.set(b, 0);
        check(!g.legal(c(7, 1, 0), c(7, 0, 0)), "attacker cannot stop on a corner");
        check(!g.legal(c(7, 1, 0), c(7, 2, 1)), "no diagonal moves");
        check(!g.legal(c(7, 3, 2), c(7, 3, 3)), "attacker cannot stop on the throne");
        check(g.legal(c(7, 3, 2), c(7, 3, 4)), "attacker may slide over the empty throne");
        b[c(7, 3, 4)] = HuntGame.DEFENDER;
        g.set(b, 0);
        check(!g.legal(c(7, 3, 2), c(7, 3, 5)), "no jumping over pieces");
    }

    public static void huntCustodialCaptureAndSafeEntry() {
        HuntGame g = new HuntGame();
        int[] b = new int[49];
        b[c(7, 2, 1)] = HuntGame.ATTACKER;
        b[c(7, 3, 1)] = HuntGame.DEFENDER;
        b[c(7, 4, 5)] = HuntGame.ATTACKER;
        b[c(7, 0, 5)] = HuntGame.KING;
        b[c(7, 6, 2)] = HuntGame.DEFENDER;
        g.set(b, 0);
        move(g, c(7, 4, 5), c(7, 4, 1));
        check(g.pieceAt(c(7, 3, 1)) == 0, "defender sandwiched between two attackers is taken");
        // a defender stepping in between two attackers is safe
        b = new int[49];
        b[c(7, 2, 1)] = HuntGame.ATTACKER;
        b[c(7, 4, 1)] = HuntGame.ATTACKER;
        b[c(7, 3, 5)] = HuntGame.DEFENDER;
        b[c(7, 0, 5)] = HuntGame.KING;
        b[c(7, 6, 6 - 1)] = HuntGame.ATTACKER;
        g.set(b, 1);
        move(g, c(7, 3, 5), c(7, 3, 1));
        check(g.pieceAt(c(7, 3, 1)) == HuntGame.DEFENDER, "moving into a sandwich is safe");
    }

    public static void huntCornerAndArmedKingCapture() {
        HuntGame g = new HuntGame();
        int[] b = new int[49];
        b[c(7, 1, 0)] = HuntGame.ATTACKER;
        b[c(7, 2, 3)] = HuntGame.DEFENDER;
        b[c(7, 2, 6)] = HuntGame.KING;
        b[c(7, 5, 5)] = HuntGame.ATTACKER;
        g.set(b, 1);
        move(g, c(7, 2, 3), c(7, 2, 0));
        check(g.pieceAt(c(7, 1, 0)) == 0, "attacker against a corner is taken");
        // the armed king acts as the anvil
        b = new int[49];
        b[c(7, 4, 2)] = HuntGame.KING;
        b[c(7, 5, 2)] = HuntGame.ATTACKER;
        b[c(7, 6, 0)] = 0;
        b[c(7, 6, 4)] = HuntGame.DEFENDER;
        b[c(7, 0, 4)] = HuntGame.ATTACKER;
        g.set(b, 1);
        move(g, c(7, 6, 4), c(7, 6, 2));
        check(g.pieceAt(c(7, 5, 2)) == 0, "attacker between the king and a defender is taken");
    }

    public static void huntKingEscapesToCorner() {
        HuntGame g = new HuntGame();
        int[] b = new int[49];
        b[c(7, 0, 4)] = HuntGame.KING;
        b[c(7, 5, 5)] = HuntGame.ATTACKER;
        g.set(b, 1);
        move(g, c(7, 0, 4), c(7, 0, 6));
        check(g.winner() == 1, "king on a corner wins for the defenders");
    }

    public static void huntKingCapture() {
        HuntGame g = new HuntGame();
        int[] b = new int[49];
        b[c(7, 1, 5)] = HuntGame.KING;
        b[c(7, 0, 5)] = HuntGame.ATTACKER;
        b[c(7, 2, 0)] = HuntGame.ATTACKER;
        b[c(7, 5, 0)] = HuntGame.DEFENDER;
        g.set(b, 0);
        move(g, c(7, 2, 0), c(7, 2, 5));
        check(g.winner() == 0, "king away from the throne falls to two attackers");

        b = new int[49];
        b[HuntGame.THRONE] = HuntGame.KING;
        b[c(7, 2, 3)] = HuntGame.ATTACKER;
        b[c(7, 4, 3)] = HuntGame.ATTACKER;
        b[c(7, 3, 2)] = HuntGame.ATTACKER;
        b[c(7, 1, 4)] = HuntGame.ATTACKER;
        b[c(7, 6, 1)] = HuntGame.DEFENDER;
        g.set(b, 0);
        move(g, c(7, 1, 4), c(7, 3, 4));
        check(g.winner() == 0, "king on the throne falls when closed in on four sides");

        b = new int[49];
        b[HuntGame.THRONE] = HuntGame.KING;
        b[c(7, 2, 3)] = HuntGame.ATTACKER;
        b[c(7, 1, 3)] = 0;
        b[c(7, 4, 6)] = HuntGame.ATTACKER;
        b[c(7, 6, 1)] = HuntGame.DEFENDER;
        g.set(b, 0);
        move(g, c(7, 4, 6), c(7, 4, 3));
        check(g.winner() == CellGame.NONE && g.pieceAt(HuntGame.THRONE) == HuntGame.KING, "two attackers do not take a throned king");
    }

    public static void huntRepetitionDraws() {
        HuntGame g = new HuntGame();
        int[] b = new int[49];
        b[c(7, 0, 2)] = HuntGame.ATTACKER;
        b[c(7, 6, 2)] = HuntGame.KING;
        g.set(b, 0);
        for (int i = 0; i < 2; i++) {
            move(g, c(7, 0, 2), c(7, 1, 2));
            move(g, c(7, 6, 2), c(7, 5, 2));
            move(g, c(7, 1, 2), c(7, 0, 2));
            move(g, c(7, 5, 2), c(7, 6, 2));
        }
        check(g.winner() == CellGame.DRAW, "third repetition is a draw");
    }

    public static void huntSaveRoundTrip() {
        HuntGame g = new HuntGame();
        move(g, c(7, 3, 0), c(7, 2, 0));
        HuntGame copy = new HuntGame();
        copy.load(g.save());
        for (int i = 0; i < g.cells(); i++) check(copy.pieceAt(i) == g.pieceAt(i), "cell " + i + " survives save");
        check(copy.toMove() == 1, "turn survives save");
    }

    // ---- Cardolan soldiers' slab ----

    public static void soldiersCaptureAndLeaderImmunity() {
        SoldiersGame g = new SoldiersGame();
        check(g.toMove() == 0, "light moves first");
        int[] b = new int[64];
        b[c(8, 2, 3)] = SoldiersGame.LIGHT_SOLDIER;
        b[c(8, 3, 3)] = SoldiersGame.DARK_SOLDIER;
        b[c(8, 4, 6)] = SoldiersGame.LIGHT_LEADER;
        b[c(8, 3, 4)] = SoldiersGame.DARK_LEADER;
        b[c(8, 7, 0)] = SoldiersGame.DARK_SOLDIER;
        g.set(b, 0);
        move(g, c(8, 4, 6), c(8, 4, 3));
        check(g.pieceAt(c(8, 3, 3)) == 0, "soldier between a soldier and the leader is taken");
        b = new int[64];
        b[c(8, 2, 3)] = SoldiersGame.LIGHT_SOLDIER;
        b[c(8, 3, 3)] = SoldiersGame.DARK_LEADER;
        b[c(8, 4, 6)] = SoldiersGame.LIGHT_SOLDIER;
        b[c(8, 7, 0)] = SoldiersGame.DARK_SOLDIER;
        g.set(b, 0);
        move(g, c(8, 4, 6), c(8, 4, 3));
        check(g.pieceAt(c(8, 3, 3)) == SoldiersGame.DARK_LEADER, "the leader cannot be taken");
    }

    public static void soldiersBlockedSideLoses() {
        SoldiersGame g = new SoldiersGame();
        int[] b = new int[64];
        b[c(8, 0, 0)] = SoldiersGame.DARK_LEADER;
        b[c(8, 1, 0)] = SoldiersGame.LIGHT_SOLDIER;
        b[c(8, 0, 2)] = SoldiersGame.LIGHT_SOLDIER;
        b[c(8, 5, 5)] = SoldiersGame.LIGHT_LEADER;
        g.set(b, 0);
        move(g, c(8, 0, 2), c(8, 0, 1));
        check(g.winner() == 0, "a side that cannot move loses");
    }

    // ---- Merels ----

    public static void merelsBoardShape() {
        int lines = 0;
        for (int a = 0; a < MerelsGame.POINTS; a++) {
            for (int b = a + 1; b < MerelsGame.POINTS; b++) if (MerelsGame.adjacent(a, b)) lines++;
        }
        check(lines == 32, "nine men's morris has 32 line segments");
        check(MerelsGame.pointAt(3, 3) == CellGame.NONE, "no point in the centre");
        check(MerelsGame.pointAt(6, 6) == 4, "outer bottom-right corner");
    }

    public static void merelsMillRemovesAndProtects() {
        MerelsGame g = new MerelsGame();
        int[] b = new int[24];
        b[0] = 1;
        b[1] = 1;
        b[16] = 2;
        b[17] = 2;
        b[18] = 2;
        b[10] = 2;
        g.set(b, 3, 3, 0);
        check(g.click(2).kind() == Click.Kind.PLACE, "place onto a free point");
        check(g.removing() && g.toMove() == 0, "a mill lets light take a man");
        check(g.click(17).kind() == Click.Kind.REFUSED, "a man in a mill is protected");
        check(g.click(10).kind() == Click.Kind.REMOVE, "a man outside a mill can be taken");
        check(g.pieceAt(10) == 0 && g.toMove() == 1, "man gone, turn passes");
    }

    public static void merelsFlyingAndLoss() {
        MerelsGame g = new MerelsGame();
        int[] b = new int[24];
        b[0] = 1;
        b[1] = 1;
        b[20] = 1;
        b[8] = 2;
        b[9] = 2;
        b[12] = 2;
        g.set(b, 0, 0, 0);
        check(g.isTarget(20) == false, "nothing targeted before a pick");
        move(g, 20, 2);
        check(g.removing(), "flying man completes a mill");
        check(g.click(12).changed(), "take a dark man");
        check(g.winner() == 0, "dark down to two men loses");
    }

    // ---- Dwarven sowing slab ----

    public static void sowingBasicAndCapture() {
        SowingGame g = new SowingGame();
        check(g.click(7).kind() == Click.Kind.REFUSED, "seat 0 cannot sow the far row");
        g.click(2);
        check(g.pieceAt(2) == 0 && g.pieceAt(3) == 5 && g.pieceAt(6) == 5 && g.toMove() == 1, "four counters sown on");
        int[] p = {0, 0, 0, 0, 0, 3, 1, 2, 1, 4, 0, 0};
        g.set(p, 0, 0, 0);
        g.click(5);
        check(g.store(0) == 7 && g.pieceAt(6) == 0 && g.pieceAt(7) == 0 && g.pieceAt(8) == 0 && g.pieceAt(9) == 4,
            "last counter on a 2 takes it and the run of 2s and 3s behind it");
    }

    public static void sowingGrandSlamAndFeeding() {
        SowingGame g = new SowingGame();
        int[] p = {1, 0, 0, 0, 0, 2, 1, 1, 0, 0, 0, 0};
        g.set(p, 10, 10, 0);
        g.click(5);
        check(g.store(0) == 10 && g.pieceAt(6) == 2 && g.pieceAt(7) == 2, "a grand slam captures nothing");
        p = new int[]{0, 0, 0, 1, 0, 3, 0, 0, 0, 0, 0, 0};
        g.set(p, 0, 0, 0);
        check(g.click(3).reason().equals("must_feed"), "must feed an empty opponent");
        check(g.click(5).changed(), "the feeding move is allowed");
    }

    public static void sowingSkipsOriginOnLaps() {
        SowingGame g = new SowingGame();
        int[] p = {12, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1};
        g.set(p, 0, 0, 0);
        g.click(0);
        check(g.pieceAt(0) == 0, "the emptied pit is skipped on a lap");
        check(g.pieceAt(1) == 2, "the lap lands one past the start");
    }

    public static void sowingWinAndEnd() {
        SowingGame g = new SowingGame();
        int[] p = {0, 0, 0, 0, 0, 1, 1, 3, 0, 0, 0, 0};
        g.set(p, 24, 20, 0);
        g.click(5);
        check(g.store(0) >= SowingGame.TO_WIN && g.winner() == 0, "25 captured wins");
    }

    // ---- Knucklebones ----

    public static void knucklebonesNamedThrows() {
        check(KnucklebonesGame.score(new int[]{6, 1, 4, 3}) == 40, "Venus scores 40");
        check(KnucklebonesGame.name(new int[]{1, 1, 1, 1}) == KnucklebonesGame.Throw.DOGS, "four 1s are Dogs");
        check(KnucklebonesGame.score(new int[]{4, 4, 4, 4}) == 32, "Vultures double the sum");
        check(KnucklebonesGame.score(new int[]{6, 3, 3, 4}) == 22, "Senio adds 6");
        check(KnucklebonesGame.score(new int[]{6, 6, 3, 4}) == 19, "two 6s are plain");
    }

    public static void knucklebonesTurnsAndDogs() {
        KnucklebonesGame g = new KnucklebonesGame();
        check(g.join() == 0 && g.join() == 1, "two players sit down");
        g.throwBones(new java.util.Random(1));
        check(g.started() && g.join() == KnucklebonesGame.NONE, "the first throw locks the seats");
        g.apply(new int[]{3, 3, 4, 4});
        g.apply(new int[]{3, 3, 4, 1});
        check(g.current() == 1, "a turn is three throws");
        int banked = g.score(0);
        check(banked > 0, "points are banked at the end of the turn");
        g.apply(new int[]{3, 3, 3, 4});
        g.apply(new int[]{1, 1, 1, 1});
        check(g.score(1) == 0 && g.current() == 0, "Dogs wipes the turn and ends it");
    }

    public static void knucklebonesWinAfterFullRound() {
        KnucklebonesGame g = new KnucklebonesGame();
        g.join();
        g.join();
        int[] venus = {1, 3, 4, 6};
        int[] small = {3, 3, 3, 4};
        while (g.current() != 1) g.apply(venus);
        check(!g.over() && g.score(0) >= 100, "no winner until the round is complete");
        while (g.current() == 1) g.apply(small);
        check(g.over() && g.winner() == 0, "highest score over 100 wins at the end of the round");
    }

    public static void knucklebonesThrowOff() {
        KnucklebonesGame g = new KnucklebonesGame();
        g.join();
        g.join();
        int[] venus = {1, 3, 4, 6};
        while (g.current() != 1) g.apply(venus);
        while (g.current() == 1) g.apply(venus);
        check(g.throwingOff() && !g.over(), "a tie on top goes to a throw-off");
        g.apply(new int[]{3, 3, 3, 4});
        g.apply(venus);
        check(g.over() && g.winner() == 1, "the best throw-off throw wins");
    }

    /** Every case, by name, for running outside the game. */
    public static final String[] ALL = {"huntStartPosition", "huntRookMovesAndRestrictedSquares",
        "huntCustodialCaptureAndSafeEntry", "huntCornerAndArmedKingCapture", "huntKingEscapesToCorner", "huntKingCapture",
        "huntRepetitionDraws", "huntSaveRoundTrip", "soldiersCaptureAndLeaderImmunity", "soldiersBlockedSideLoses",
        "merelsBoardShape", "merelsMillRemovesAndProtects", "merelsFlyingAndLoss", "sowingBasicAndCapture",
        "sowingGrandSlamAndFeeding", "sowingSkipsOriginOnLaps", "sowingWinAndEnd", "knucklebonesNamedThrows",
        "knucklebonesTurnsAndDogs", "knucklebonesWinAfterFullRound", "knucklebonesThrowOff"};
}
