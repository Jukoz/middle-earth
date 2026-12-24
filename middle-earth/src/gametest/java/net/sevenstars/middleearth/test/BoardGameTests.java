package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.test.TestContext;

/** The board game rules, run as game tests: turns, legal moves, captures, named throws and winners. */
public class BoardGameTests {
    private static void run(TestContext context, Runnable rules) {
        try {
            rules.run();
        } catch (AssertionError e) {
            context.assertTrue(false, e.getMessage());
        }
        context.complete();
    }

    @GameTest
    public void huntStartPosition(TestContext context) {
        run(context, BoardGameRuleCases::huntStartPosition);
    }

    @GameTest
    public void huntRookMovesAndRestrictedSquares(TestContext context) {
        run(context, BoardGameRuleCases::huntRookMovesAndRestrictedSquares);
    }

    @GameTest
    public void huntCustodialCaptureAndSafeEntry(TestContext context) {
        run(context, BoardGameRuleCases::huntCustodialCaptureAndSafeEntry);
    }

    @GameTest
    public void huntCornerAndArmedKingCapture(TestContext context) {
        run(context, BoardGameRuleCases::huntCornerAndArmedKingCapture);
    }

    @GameTest
    public void huntKingEscapesToCorner(TestContext context) {
        run(context, BoardGameRuleCases::huntKingEscapesToCorner);
    }

    @GameTest
    public void huntKingCapture(TestContext context) {
        run(context, BoardGameRuleCases::huntKingCapture);
    }

    @GameTest
    public void huntRepetitionDraws(TestContext context) {
        run(context, BoardGameRuleCases::huntRepetitionDraws);
    }

    @GameTest
    public void huntSaveRoundTrip(TestContext context) {
        run(context, BoardGameRuleCases::huntSaveRoundTrip);
    }

    @GameTest
    public void soldiersCaptureAndLeaderImmunity(TestContext context) {
        run(context, BoardGameRuleCases::soldiersCaptureAndLeaderImmunity);
    }

    @GameTest
    public void soldiersBlockedSideLoses(TestContext context) {
        run(context, BoardGameRuleCases::soldiersBlockedSideLoses);
    }

    @GameTest
    public void merelsBoardShape(TestContext context) {
        run(context, BoardGameRuleCases::merelsBoardShape);
    }

    @GameTest
    public void merelsMillRemovesAndProtects(TestContext context) {
        run(context, BoardGameRuleCases::merelsMillRemovesAndProtects);
    }

    @GameTest
    public void merelsFlyingAndLoss(TestContext context) {
        run(context, BoardGameRuleCases::merelsFlyingAndLoss);
    }

    @GameTest
    public void sowingBasicAndCapture(TestContext context) {
        run(context, BoardGameRuleCases::sowingBasicAndCapture);
    }

    @GameTest
    public void sowingGrandSlamAndFeeding(TestContext context) {
        run(context, BoardGameRuleCases::sowingGrandSlamAndFeeding);
    }

    @GameTest
    public void sowingSkipsOriginOnLaps(TestContext context) {
        run(context, BoardGameRuleCases::sowingSkipsOriginOnLaps);
    }

    @GameTest
    public void sowingWinAndEnd(TestContext context) {
        run(context, BoardGameRuleCases::sowingWinAndEnd);
    }

    @GameTest
    public void knucklebonesNamedThrows(TestContext context) {
        run(context, BoardGameRuleCases::knucklebonesNamedThrows);
    }

    @GameTest
    public void knucklebonesTurnsAndDogs(TestContext context) {
        run(context, BoardGameRuleCases::knucklebonesTurnsAndDogs);
    }

    @GameTest
    public void knucklebonesWinAfterFullRound(TestContext context) {
        run(context, BoardGameRuleCases::knucklebonesWinAfterFullRound);
    }

    @GameTest
    public void knucklebonesThrowOff(TestContext context) {
        run(context, BoardGameRuleCases::knucklebonesThrowOff);
    }
}
