package Model;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.*;

import java.util.*;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of the game rules in {@link Game} (legal moves, captures, Double Blocks, safe squares,
 * ranking). Test IDs GT-01 … GT-14. Developer: Habib Najjar.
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

    /** GT-02: a regular 6 lets every castle piece enter its start square. */
    @Test
    public void sixLetsEveryCastlePieceEnter() {
        roll(6, 6);
        List<Move> moves = g.legalMoves();
        assertEquals(4, moves.size());
        for (Move m : moves) { assertTrue(m.enter); assertEquals(0, m.target); }
    }

    /** GT-03: a piece on the board moves forward by the number of steps. */
    @Test
    public void pieceMovesForwardByTheSteps() {
        p0.pieces[0] = 10;
        roll(4, 4);
        assertEquals(14, g.legalMoves().get(0).target);
    }

    /** GT-04: a roll larger than the distance to the finish is not a legal move (exact finish). */
    @Test
    public void overshootingTheFinishIsNotLegal() {
        p0.pieces[0] = g.finish() - 2;
        roll(3, 3);
        assertTrue(g.legalMoves().isEmpty());
    }

    /** GT-05: the exact roll reaches the finish. */
    @Test
    public void exactRollReachesTheFinish() {
        p0.pieces[0] = g.finish() - 2;
        roll(2, 2);
        assertEquals(g.finish(), g.legalMoves().get(0).target);
    }

    /** GT-06: a piece on the home path moves by the regular die only, not by the multiplied steps. */
    @Test
    public void homePathUsesTheRegularDieOnly() {
        p0.pieces[0] = g.finish() - 4;                 // on the home path
        roll(2, 8);                                    // regular 2, multiplied 8
        assertEquals(g.finish() - 2, g.legalMoves().get(0).target);
    }

    /** GT-07: landing on a lone opponent piece on an unsafe square sends it to its castle. */
    @Test
    public void captureSendsALoneOpponentToItsCastle() {
        p0.pieces[0] = 10;
        p1.pieces[0] = sameSquare(p1, 10);
        assertSame(p1, g.capture(p0, 0));
        assertEquals(-1, p1.pieces[0]);
    }

    /** GT-08: there is no capture on a safe square (★). */
    @Test
    public void noCaptureOnASafeSquare() {
        p0.pieces[0] = 10;
        p1.pieces[0] = sameSquare(p1, 10);
        g.board.cell(g.keyOf(p0, 10)).special = Cell.Special.SAFE;
        assertNull(g.capture(p0, 0));
        assertEquals(sameSquare(p1, 10), p1.pieces[0]);
    }

    /** GT-09: two pieces of one opponent form a Double Block; the owner's own pieces are not blocked by it. */
    @Test
    public void doubleBlockBlocksOpponentsOnly() {
        p1.pieces[0] = sameSquare(p1, 10);
        p1.pieces[1] = sameSquare(p1, 10);
        String key = g.keyOf(p0, 10);
        assertTrue(g.opponentBlock(key, p0.animal));
        assertFalse(g.opponentBlock(key, p1.animal));
    }

    /** GT-10: a piece behind a Double Block may move only if no other piece can make the full move. */
    @Test
    public void blockedPieceMovesOnlyIfNoOtherPieceCan() {
        p0.pieces[0] = 7; p0.pieces[1] = 30;
        p1.pieces[0] = sameSquare(p1, 10); p1.pieces[1] = sameSquare(p1, 10);
        roll(5, 5);
        List<Move> moves = g.legalMoves();
        assertThat(moves.size(), is(1));
        assertEquals(1, moves.get(0).piece);
        p0.pieces[1] = -1;                                                       // now only the blocked piece is on the board
        moves = g.legalMoves();
        assertTrue(moves.get(0).partial);
        assertEquals(9, moves.get(0).target);                                    // stops in front of the block
    }

    /** GT-11: question squares are not safe; surprise squares and start squares are safe. */
    @Test
    public void safeSquareKinds() {
        g.board.cell(g.keyOf(p0, 12)).special = Cell.Special.QUESTION;
        g.board.cell(g.keyOf(p0, 14)).special = Cell.Special.SURPRISE;
        assertFalse(g.isSafe(g.keyOf(p0, 12)));
        assertTrue(g.isSafe(g.keyOf(p0, 14)));
        assertTrue(g.isSafe(g.keyOf(p0, 0)));
    }

    /** GT-12: the home path starts 5 squares before the finish. */
    @Test
    public void homePathBoundary() {
        assertTrue(g.inHome(g.finish() - 5));
        assertFalse(g.inHome(g.finish() - 6));
    }

    /** GT-13: the final ranking lists finished players first, then the others by progress. */
    @Test
    public void finalRankingFinishedFirstThenByProgress() {
        p1.pieces[0] = 40;                     // p1 has more progress
        g.ranking.add(p0);                     // but p0 finished
        assertEquals(List.of(p0, p1), g.finalRanking());
    }

    /** GT-14: a position beyond the end of the route does not exist. */
    @Test(expected = IndexOutOfBoundsException.class)
    public void positionBeyondTheRouteThrows() {
        g.keyOf(p0, g.finish() + 1);
    }

    /** GT-15: computing the legal moves is fast enough for a bot to call it many times (10,000 times in under 1 s). */
    @Test(timeout = 1000)
    public void legalMovesIsFast() {
        p0.pieces[0] = 5; p0.pieces[1] = 20; p0.pieces[2] = 33;
        roll(4, 4);
        for (int i = 0; i < 10_000; i++) g.legalMoves();
    }
}
