package Controller;

import static org.junit.Assert.*;

import Model.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * JUnit 4 unit tests of the State pattern ({@link TurnState}) – Samah Hammoud, iteration 3 (Exercise 6, part 2c).
 *
 * <p>{@link GameController} is the Context and holds one {@link TurnState}. Each test puts the game in one phase of
 * the turn and checks that the state accepts only its own inputs (Roll, OK – continue, a click on a piece) and
 * moves to the right next state. One assert per test, so a situation with several expected results has several
 * tests that share a helper. Test IDs ST-01 … ST-37 match the results table in iteration3_tests_Elephant.
 *
 * <p>Fixture: an Easy game Samah (Cat) vs Israa (Bird), no special squares, Samah (player 0) to move,
 * {@code GameController.FAST} on (no animation delays).
 */
public class TurnStateTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Game g;
    private Player samah, israa;
    private GameController ctl;
    private final AtomicInteger diceRolls = new AtomicInteger();
    private final AtomicInteger finished = new AtomicInteger();

    /** A view without windows: questions are answered right, the opponent is the first one offered. */
    private static class FakeUI implements GameUI {
        public boolean askQuestion(Question q) { return true; }
        public void showSurprise(String t, String x) { }
        public Player chooseOpponent(List<Player> o) { return o.get(0); }
        public int rollForOpponent(Player o) { return 4; }
        public boolean saveFailed(String e) { return false; }
    }

    @Before
    public void setUp() throws Exception {
        GameController.FAST = true;
        samah = new Player("Samah", Animal.CAT); israa = new Player("Israa", Animal.BIRD);
        g = newGame(samah, israa);
        g.turn = g.players.indexOf(samah);                       // the Game orders the players by castle position
        ctl = controllerFor(g);
        g.addObserver(e -> { if (e.type == GameEvent.Type.DICE_ROLLED) diceRolls.incrementAndGet(); });
    }

    @After
    public void tearDown() { ctl.shutdown(); }

    private Game newGame(Player a, Player b) {
        Game game = new Game(Difficulty.EASY, new ArrayList<>(List.of(a, b)), new Random(7));
        for (Cell c : game.board.cells()) c.special = Cell.Special.NONE;
        game.turn = 0;
        return game;
    }

    private GameController controllerFor(Game game) throws Exception {
        return new GameController(game, new FakeUI(), new QuestionBank(tmp.getRoot().toPath().resolve("q.accdb")),
                new HistoryRepository(tmp.getRoot().toPath().resolve("h.csv")), r -> finished.incrementAndGet());
    }

    /** Waits (up to 3 s) until the game-flow thread has made {@code done} true; if it never does, the assert of the test fails. */
    private static boolean waitFor(BooleanSupplier done) throws InterruptedException {
        long end = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < end) { if (done.getAsBoolean()) return true; Thread.sleep(10); }
        return done.getAsBoolean();
    }

    /* ---------- helpers: each one puts the game in the situation that the tests below it check ---------- */

    /** Roll state, one piece on the board: "OK – continue" and a click on the piece, which must both be ignored. */
    private void passAndClickInRollState() throws Exception {
        samah.pieces[0] = 5;
        ctl.passClicked();
        ctl.pieceClicked(samah, 0);
        Thread.sleep(50);
    }

    /** No-move state (all pieces in the castle, roll 5): Roll and a click on a piece, which must both be ignored. */
    private void rollAndClickInNoMoveState() throws Exception {
        ctl.roll(new int[]{5});
        ctl.rollClicked();
        ctl.pieceClicked(samah, 0);
        Thread.sleep(50);
    }

    /** No-move state: "OK – continue", then waits until the next player's turn has started. */
    private void passInNoMoveState() throws Exception {
        ctl.roll(new int[]{5});
        ctl.passClicked();
        waitFor(() -> g.current() == israa && g.phase == Game.Phase.ROLL);
    }

    /** Samah's piece 0 is on square 5 and the roll is 3, so the game is in the Move state. */
    private void rollThreeWithPieceOnFive() {
        samah.pieces[0] = 5;
        ctl.roll(new int[]{3});
    }

    /** Move state: a click on an opponent's piece (on square 20), which must be ignored. */
    private void clickOpponentPieceInMoveState() throws Exception {
        israa.pieces[0] = 20;
        rollThreeWithPieceOnFive();
        ctl.pieceClicked(israa, 0);
        Thread.sleep(50);
    }

    /** Move state: a click on the player's own piece in the castle, which has no legal move and must be ignored. */
    private void clickCastlePieceInMoveState() throws Exception {
        rollThreeWithPieceOnFive();
        ctl.pieceClicked(samah, 1);
        Thread.sleep(50);
    }

    /** Move state: a click on the pulsing piece, then waits until the next player's turn has started. */
    private void clickPulsingPiece() throws Exception {
        rollThreeWithPieceOnFive();
        ctl.pieceClicked(samah, 0);
        waitFor(() -> g.current() == israa && g.phase == Game.Phase.ROLL);
    }

    /** Samah's piece 0 moves from square 5 with a roll of 6. */
    private void moveWithASix() {
        samah.pieces[0] = 5;
        ctl.roll(new int[]{6});
        ctl.move(0);
    }

    /** The game is finished twice and then Roll is pressed. */
    private void finishTwiceAndRoll() throws Exception {
        ctl.finish(true);
        ctl.finish(true);
        ctl.rollClicked();
        Thread.sleep(50);
    }

    /* ---------- the start of a game ---------- */

    /** ST-01 A new game starts in the Roll state. */
    @Test
    public void st01_newGameStartsInRollState() {
        assertTrue(ctl.state() instanceof TurnState.RollState);
    }

    /** ST-02 In a new game the View sees the phase ROLL. */
    @Test
    public void st02_newGameShowsPhaseRoll() {
        assertEquals(Game.Phase.ROLL, g.phase);
    }

    /* ---------- each state reports its own phase (the View never sees the Controller classes – MVC) ---------- */

    /** ST-03 The Roll state reports the phase ROLL. */
    @Test
    public void st03_rollStateReportsRoll() {
        assertEquals(Game.Phase.ROLL, new TurnState.RollState(600).phase());
    }

    /** ST-04 The Move state reports the phase MOVE. */
    @Test
    public void st04_moveStateReportsMove() {
        assertEquals(Game.Phase.MOVE, new TurnState.MoveState().phase());
    }

    /** ST-05 The No-move state reports the phase NO_MOVE. */
    @Test
    public void st05_noMoveStateReportsNoMove() {
        assertEquals(Game.Phase.NO_MOVE, new TurnState.NoMoveState().phase());
    }

    /** ST-06 The Choose state reports the phase CHOOSE. */
    @Test
    public void st06_chooseStateReportsChoose() {
        assertEquals(Game.Phase.CHOOSE, new TurnState.ChooseState().phase());
    }

    /** ST-07 The Busy state reports the phase BUSY. */
    @Test
    public void st07_busyStateReportsBusy() {
        assertEquals(Game.Phase.BUSY, TurnState.BUSY.phase());
    }

    /** ST-08 The Over state reports the phase OVER. */
    @Test
    public void st08_overStateReportsOver() {
        assertEquals(Game.Phase.OVER, TurnState.OVER.phase());
    }

    /* ---------- Roll state ---------- */

    /** ST-09 In the Roll state, "OK – continue" and a click on a piece do not change the phase. */
    @Test
    public void st09_passAndClickKeepTheRollPhase() throws Exception {
        passAndClickInRollState();
        assertEquals(Game.Phase.ROLL, g.phase);
    }

    /** ST-10 In the Roll state, "OK – continue" and a click on a piece do not roll the dice. */
    @Test
    public void st10_passAndClickDoNotRoll() throws Exception {
        passAndClickInRollState();
        assertFalse(g.rolled);
    }

    /** ST-11 In the Roll state, a click on a piece does not move it. */
    @Test
    public void st11_clickInRollStateDoesNotMoveThePiece() throws Exception {
        passAndClickInRollState();
        assertEquals(5, samah.pieces[0]);
    }

    /** ST-12 Pressing Roll leaves the Roll state at once. */
    @Test
    public void st12_rollClickLeavesTheRollState() {
        ctl.rollClicked();
        assertNotEquals(Game.Phase.ROLL, g.phase);
    }

    /** ST-13 Three quick clicks on Roll roll the dice only once. */
    @Test
    public void st13_tripleRollClickRollsOnce() throws Exception {
        ctl.rollClicked();
        ctl.rollClicked();
        ctl.rollClicked();
        waitFor(() -> g.phase != Game.Phase.BUSY);
        Thread.sleep(50);
        assertEquals(1, diceRolls.get());
    }

    /* ---------- No-move state ---------- */

    /** ST-14 A roll with no legal move (all pieces in the castle, no 6) leads to the No-move state. */
    @Test
    public void st14_noLegalMoveGivesNoMoveState() {
        ctl.roll(new int[]{5});
        assertTrue(ctl.state() instanceof TurnState.NoMoveState);
    }

    /** ST-15 After a roll with no legal move the View sees the phase NO_MOVE. */
    @Test
    public void st15_noLegalMoveShowsPhaseNoMove() {
        ctl.roll(new int[]{5});
        assertEquals(Game.Phase.NO_MOVE, g.phase);
    }

    /** ST-16 In the No-move state, Roll and a click on a piece do not change the phase. */
    @Test
    public void st16_rollAndClickKeepTheNoMovePhase() throws Exception {
        rollAndClickInNoMoveState();
        assertEquals(Game.Phase.NO_MOVE, g.phase);
    }

    /** ST-17 In the No-move state, pressing Roll does not change the number that was rolled. */
    @Test
    public void st17_rollInNoMoveStateKeepsTheNumber() throws Exception {
        rollAndClickInNoMoveState();
        assertEquals(Integer.valueOf(5), g.roll);
    }

    /** ST-18 In the No-move state, a click on a piece in the castle does not move it. */
    @Test
    public void st18_clickInNoMoveStateDoesNotMoveThePiece() throws Exception {
        rollAndClickInNoMoveState();
        assertEquals(-1, samah.pieces[0]);
    }

    /** ST-19 In the No-move state, "OK – continue" passes the turn to the next player. */
    @Test
    public void st19_passInNoMoveStateGivesTheTurnAway() throws Exception {
        passInNoMoveState();
        assertSame(israa, g.current());
    }

    /** ST-20 After "OK – continue" the next player starts in the phase ROLL. */
    @Test
    public void st20_nextPlayerStartsInPhaseRoll() throws Exception {
        passInNoMoveState();
        assertEquals(Game.Phase.ROLL, g.phase);
    }

    /* ---------- Move state ---------- */

    /** ST-21 A roll with a legal move leads to the Move state. */
    @Test
    public void st21_legalMoveGivesMoveState() {
        rollThreeWithPieceOnFive();
        assertTrue(ctl.state() instanceof TurnState.MoveState);
    }

    /** ST-22 After a roll with a legal move the View sees the phase MOVE. */
    @Test
    public void st22_legalMoveShowsPhaseMove() {
        rollThreeWithPieceOnFive();
        assertEquals(Game.Phase.MOVE, g.phase);
    }

    /** ST-23 In the Move state, a click on an opponent's piece does not change the phase. */
    @Test
    public void st23_opponentPieceClickKeepsTheMovePhase() throws Exception {
        clickOpponentPieceInMoveState();
        assertEquals(Game.Phase.MOVE, g.phase);
    }

    /** ST-24 In the Move state, a click on an opponent's piece does not move it. */
    @Test
    public void st24_opponentPieceDoesNotMove() throws Exception {
        clickOpponentPieceInMoveState();
        assertEquals(20, israa.pieces[0]);
    }

    /** ST-25 In the Move state, a click on the player's own piece without a legal move does not change the phase. */
    @Test
    public void st25_castlePieceClickKeepsTheMovePhase() throws Exception {
        clickCastlePieceInMoveState();
        assertEquals(Game.Phase.MOVE, g.phase);
    }

    /** ST-26 In the Move state, the player's own piece without a legal move stays in the castle. */
    @Test
    public void st26_castlePieceDoesNotMove() throws Exception {
        clickCastlePieceInMoveState();
        assertEquals(-1, samah.pieces[1]);
    }

    /** ST-27 In the Move state, a click on a pulsing piece moves it (5 → 8). */
    @Test
    public void st27_clickOnPulsingPieceMovesIt() throws Exception {
        clickPulsingPiece();
        assertEquals(8, samah.pieces[0]);
    }

    /** ST-28 After a move without a 6 the turn passes to the next player. */
    @Test
    public void st28_turnPassesAfterTheMove() throws Exception {
        clickPulsingPiece();
        assertSame(israa, g.current());
    }

    /** ST-29 After a move without a 6 the next player's turn starts in the phase ROLL. */
    @Test
    public void st29_phaseIsRollAfterTheMove() throws Exception {
        clickPulsingPiece();
        assertEquals(Game.Phase.ROLL, g.phase);
    }

    /* ---------- rule of 6 (FR-DIC-03) ---------- */

    /** ST-30 A roll of 6 moves the piece 6 squares (5 → 11). */
    @Test
    public void st30_sixMovesThePieceSixSquares() {
        moveWithASix();
        assertEquals(11, samah.pieces[0]);
    }

    /** ST-31 After a move with a 6 the game is in a new Roll state. */
    @Test
    public void st31_sixGivesANewRollState() {
        moveWithASix();
        assertTrue(ctl.state() instanceof TurnState.RollState);
    }

    /** ST-32 After a move with a 6 the same player keeps the turn. */
    @Test
    public void st32_samePlayerContinuesAfterASix() {
        moveWithASix();
        assertSame(samah, g.current());
    }

    /* ---------- Over state ---------- */

    /** ST-33 finish() switches to the Over state. */
    @Test
    public void st33_finishGivesOverState() throws Exception {
        finishTwiceAndRoll();
        assertSame(TurnState.OVER, ctl.state());
    }

    /** ST-34 After finish() the View sees the phase OVER. */
    @Test
    public void st34_finishShowsPhaseOver() throws Exception {
        finishTwiceAndRoll();
        assertEquals(Game.Phase.OVER, g.phase);
    }

    /** ST-35 A game that is finished twice ends (and is saved) only once. */
    @Test
    public void st35_gameEndsOnlyOnce() throws Exception {
        finishTwiceAndRoll();
        assertEquals(1, finished.get());
    }

    /** ST-36 In the Over state, Roll is ignored. */
    @Test
    public void st36_rollIsIgnoredAfterTheEnd() throws Exception {
        finishTwiceAndRoll();
        assertFalse(g.rolled);
    }

    /* ---------- bots ---------- */

    /** ST-37 A bot does not wait for "OK – continue": the entry action of the No-move state continues for it. */
    @Test(timeout = 5000)
    public void st37_botContinuesFromNoMoveStateByItself() throws Exception {
        Player robo = new Player("Robo", Animal.CAT, true);
        Game gb = newGame(robo, new Player("Samah", Animal.BIRD));
        gb.turn = gb.players.indexOf(robo);
        GameController cb = controllerFor(gb);
        try {
            cb.roll(new int[]{5});
            assertTrue(waitFor(() -> gb.current() != robo && gb.phase == Game.Phase.ROLL));
        } finally {
            cb.shutdown();
        }
    }
}
