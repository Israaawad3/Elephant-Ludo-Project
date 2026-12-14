package Model;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.*;

import java.util.*;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of the game rules in {@link Game} (legal moves, captures, Double Blocks, safe squares,
 * ranking). Test IDs GT-01 … GT-26. Developer: Habib Najjar.
 * <p>
 * Every test has exactly one assert: when an assert fails, JUnit stops that test, so any later assert would never
 * run and its result would stay unknown. One check per test shows exactly which rule is broken.
 */
public class GameTest {
    private Game g;
    private Player p0, p1;

    /** Fixture: an Easy game with two human players and no random special squares; player 0 is to move. */
    @Before
    public void setUp() {
        List<Player> ps = new ArrayList<>(List.of(new Player("Habib", Animal.CAT), new Player("Israa", Animal.BIRD)));
        g = new Game(Difficulty.EASY, ps, new Random(1));
        for (Cell c : g.board.cells()) c.special = Cell.Special.NONE;
        g.turn = 0;
        p0 = g.players.get(0);
        p1 = g.players.get(1);
    }

    /** Sets the dice as if the current player had rolled them (Easy: steps = regular die). */
    private void roll(int regular, int steps) { g.roll = regular; g.steps = steps; }

    /** @return the position on {@code owner}'s route of the square where {@code p0} would stand at {@code pos} */
    private int sameSquare(Player owner, int pos) { return g.board.route(owner.animal).indexOf(g.keyOf(p0, pos)); }

    /** GT-01: with all pieces in the castle and a roll of 5 there is no legal move (FR-MOV-01). */
    @Test
    public void noMoveWithoutSixWhenAllPiecesInCastle() {
        roll(5, 5);
        assertTrue(g.legalMoves().isEmpty());
    }

    /** GT-02: a regular 6 gives one legal move for each of the four castle pieces. */
    @Test
    public void sixGivesAMoveForEveryCastlePiece() {
        roll(6, 6);
        assertEquals(4, g.legalMoves().size());
    }

    /** GT-03: every move offered after a 6 (all pieces in the castle) is an entry from the castle. */
    @Test
    public void everyMoveAfterASixIsAnEntry() {
        roll(6, 6);
        assertTrue(g.legalMoves().stream().allMatch(m -> m.enter));
    }

    /** GT-04: a piece that enters goes to its start square (route position 0). */
    @Test
    public void enteringPieceGoesToTheStartSquare() {
        roll(6, 6);
        assertTrue(g.legalMoves().stream().allMatch(m -> m.target == 0));
    }

    /** GT-05: a piece on the board moves forward by the number of steps. */
    @Test
    public void pieceMovesForwardByTheSteps() {
        p0.pieces[0] = 10;
        roll(4, 4);
        assertEquals(14, g.legalMoves().get(0).target);
    }

    /** GT-06: a roll larger than the distance to the finish is not a legal move (exact finish). */
    @Test
    public void overshootingTheFinishIsNotLegal() {
        p0.pieces[0] = g.finish() - 2;
        roll(3, 3);
        assertTrue(g.legalMoves().isEmpty());
    }

    /** GT-07: the exact roll reaches the finish. */
    @Test
    public void exactRollReachesTheFinish() {
        p0.pieces[0] = g.finish() - 2;
        roll(2, 2);
        assertEquals(g.finish(), g.legalMoves().get(0).target);
    }

    /** GT-08: a piece on the home path moves by the regular die only, not by the multiplied steps. */
    @Test
    public void homePathUsesTheRegularDieOnly() {
        p0.pieces[0] = g.finish() - 4;                 // on the home path
        roll(2, 8);                                    // regular 2, multiplied 8
        assertEquals(g.finish() - 2, g.legalMoves().get(0).target);
    }

    /** GT-09: landing on a lone opponent piece on an unsafe square captures it: capture() returns its owner. */
    @Test
    public void captureReturnsTheOpponent() {
        p0.pieces[0] = 10;
        p1.pieces[0] = sameSquare(p1, 10);
        assertSame(p1, g.capture(p0, 0));
    }

    /** GT-10: the captured piece goes back to its castle (position −1). */
    @Test
    public void capturedPieceGoesBackToItsCastle() {
        p0.pieces[0] = 10;
        p1.pieces[0] = sameSquare(p1, 10);
        g.capture(p0, 0);
        assertEquals(-1, p1.pieces[0]);
    }

    /** GT-11: there is no capture on a safe square (★): capture() returns null. */
    @Test
    public void noCaptureOnASafeSquare() {
        p0.pieces[0] = 10;
        p1.pieces[0] = sameSquare(p1, 10);
        g.board.cell(g.keyOf(p0, 10)).special = Cell.Special.SAFE;
        assertNull(g.capture(p0, 0));
    }

    /** GT-12: an opponent piece on a safe square stays where it is. */
    @Test
    public void pieceOnASafeSquareStays() {
        p0.pieces[0] = 10;
        p1.pieces[0] = sameSquare(p1, 10);
        g.board.cell(g.keyOf(p0, 10)).special = Cell.Special.SAFE;
        g.capture(p0, 0);
        assertEquals(sameSquare(p1, 10), p1.pieces[0]);
    }

    /** Puts two of Israa's pieces on the square where Habib would stand at position 10 (a Double Block). */
    private void israaBlockAt10() {
        p1.pieces[0] = sameSquare(p1, 10);
        p1.pieces[1] = sameSquare(p1, 10);
    }

    /** GT-13: two pieces of one player on a square block the opponents (Double Block). */
    @Test
    public void doubleBlockBlocksAnOpponent() {
        israaBlockAt10();
        assertTrue(g.opponentBlock(g.keyOf(p0, 10), p0.animal));
    }

    /** GT-14: a Double Block does not block its owner's own pieces. */
    @Test
    public void doubleBlockDoesNotBlockItsOwner() {
        israaBlockAt10();
        assertFalse(g.opponentBlock(g.keyOf(p0, 10), p1.animal));
    }

    /** GT-15: with a piece behind a Double Block and another free piece, only one move is legal. */
    @Test
    public void withAFreePieceOnlyOneMoveIsLegal() {
        p0.pieces[0] = 7; p0.pieces[1] = 30;
        israaBlockAt10();
        roll(5, 5);
        assertThat(g.legalMoves().size(), is(1));
    }

    /** GT-16: that one legal move is the free piece's, not the blocked piece's. */
    @Test
    public void theFreePieceIsTheOneThatMoves() {
        p0.pieces[0] = 7; p0.pieces[1] = 30;
        israaBlockAt10();
        roll(5, 5);
        assertEquals(1, g.legalMoves().get(0).piece);
    }

    /** GT-17: when no other piece can move, the blocked piece gets a partial move. */
    @Test
    public void blockedPieceAloneGetsAPartialMove() {
        p0.pieces[0] = 7;
        israaBlockAt10();
        roll(5, 5);
        assertTrue(g.legalMoves().get(0).partial);
    }

    /** GT-18: the partial move stops on the square in front of the Double Block. */
    @Test
    public void partialMoveStopsInFrontOfTheBlock() {
        p0.pieces[0] = 7;
        israaBlockAt10();
        roll(5, 5);
        assertEquals(9, g.legalMoves().get(0).target);
    }

    /** GT-19: question squares are not safe. */
    @Test
    public void questionSquareIsNotSafe() {
        g.board.cell(g.keyOf(p0, 12)).special = Cell.Special.QUESTION;
        assertFalse(g.isSafe(g.keyOf(p0, 12)));
    }

    /** GT-20: surprise squares are safe. */
    @Test
    public void surpriseSquareIsSafe() {
        g.board.cell(g.keyOf(p0, 14)).special = Cell.Special.SURPRISE;
        assertTrue(g.isSafe(g.keyOf(p0, 14)));
    }

    /** GT-21: start squares are safe. */
    @Test
    public void startSquareIsSafe() {
        assertTrue(g.isSafe(g.keyOf(p0, 0)));
    }

    /** GT-22: the home path starts 5 squares before the finish. */
    @Test
    public void fifthSquareBeforeTheFinishIsHomePath() {
        assertTrue(g.inHome(g.finish() - 5));
    }

    /** GT-23: the 6th square before the finish is not on the home path. */
    @Test
    public void sixthSquareBeforeTheFinishIsNotHomePath() {
        assertFalse(g.inHome(g.finish() - 6));
    }

    /** GT-24: the final ranking lists finished players first, then the others by progress. */
    @Test
    public void finalRankingFinishedFirstThenByProgress() {
        p1.pieces[0] = 40;                     // p1 has more progress
        g.ranking.add(p0);                     // but p0 finished
        assertEquals(List.of(p0, p1), g.finalRanking());
    }

    /** GT-25: a position beyond the end of the route does not exist. */
    @Test(expected = IndexOutOfBoundsException.class)
    public void positionBeyondTheRouteThrows() {
        g.keyOf(p0, g.finish() + 1);
    }

    /** GT-26: computing the legal moves is fast enough for a bot to call it many times (10,000 times in under 1 s). */
    @Test(timeout = 1000)
    public void legalMovesIsFast() {
        p0.pieces[0] = 5; p0.pieces[1] = 20; p0.pieces[2] = 33;
        roll(4, 4);
        for (int i = 0; i < 10_000; i++) g.legalMoves();
    }
}
