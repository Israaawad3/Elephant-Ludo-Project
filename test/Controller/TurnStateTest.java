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
 * moves to the right next state. Test IDs ST-01 … ST-13 match the results table in iteration3_tests_Elephant.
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

    /** Waits (up to 3 s) until the game-flow thread has made {@code done} true. */
    private static boolean waitFor(BooleanSupplier done) throws InterruptedException {
        long end = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < end) { if (done.getAsBoolean()) return true; Thread.sleep(10); }
        return done.getAsBoolean();
    }

    /** ST-01 A new game starts in the Roll state, and the View sees the phase ROLL. */
    @Test
    public void st01_newGameStartsInRollState() {
        assertTrue(ctl.state() instanceof TurnState.RollState);
        assertEquals(Game.Phase.ROLL, g.phase);
    }

    /** ST-02 Each state reports its own phase to the View (the View never sees the Controller classes – MVC). */
    @Test
    public void st02_eachStateReportsItsPhase() {
        assertEquals(Game.Phase.ROLL, new TurnState.RollState(600).phase());
        assertEquals(Game.Phase.MOVE, new TurnState.MoveState().phase());
        assertEquals(Game.Phase.NO_MOVE, new TurnState.NoMoveState().phase());
        assertEquals(Game.Phase.CHOOSE, new TurnState.ChooseState().phase());
        assertEquals(Game.Phase.BUSY, TurnState.BUSY.phase());
        assertEquals(Game.Phase.OVER, TurnState.OVER.phase());
    }

    /** ST-03 In the Roll state, "OK – continue" and a click on a piece are ignored. */
    @Test
    public void st03_rollStateIgnoresPassAndPieceClicks() throws Exception {
        samah.pieces[0] = 5;
        ctl.passClicked();
        ctl.pieceClicked(samah, 0);
        Thread.sleep(50);
        assertEquals(Game.Phase.ROLL, g.phase);
        assertFalse(g.rolled);
        assertEquals(5, samah.pieces[0]);
    }

    /** ST-04 Pressing Roll leaves the Roll state at once (BUSY), so three quick clicks roll the dice only once. */
    @Test
    public void st04_tripleRollClickRollsOnce() throws Exception {
        ctl.rollClicked();
        assertNotEquals(Game.Phase.ROLL, g.phase);
        ctl.rollClicked();
        ctl.rollClicked();
        assertTrue(waitFor(() -> g.phase != Game.Phase.BUSY));
        Thread.sleep(50);
        assertEquals(1, diceRolls.get());
    }

    /** ST-05 A roll with no legal move (all pieces in the castle, no 6) leads to the No-move state. */
    @Test
    public void st05_noLegalMoveGivesNoMoveState() {
        ctl.roll(new int[]{5});
        assertTrue(ctl.state() instanceof TurnState.NoMoveState);
        assertEquals(Game.Phase.NO_MOVE, g.phase);
    }

    /** ST-06 In the No-move state, Roll and piece clicks are ignored. */
    @Test
    public void st06_noMoveStateIgnoresRollAndPieceClicks() throws Exception {
        ctl.roll(new int[]{5});
        ctl.rollClicked();
        ctl.pieceClicked(samah, 0);
        Thread.sleep(50);
        assertEquals(Game.Phase.NO_MOVE, g.phase);
        assertEquals(Integer.valueOf(5), g.roll);
        assertEquals(-1, samah.pieces[0]);
    }

    /** ST-07 In the No-move state, "OK – continue" passes the turn to the next player, who starts in the Roll state. */
    @Test
    public void st07_passInNoMoveStateGivesTheTurnAway() throws Exception {
        ctl.roll(new int[]{5});
        ctl.passClicked();
        assertTrue(waitFor(() -> g.current() == israa && g.phase == Game.Phase.ROLL));
        assertSame(israa, g.current());
    }

    /** ST-08 A roll with a legal move leads to the Move state. */
    @Test
    public void st08_legalMoveGivesMoveState() {
        samah.pieces[0] = 5;
        ctl.roll(new int[]{3});
        assertTrue(ctl.state() instanceof TurnState.MoveState);
        assertEquals(Game.Phase.MOVE, g.phase);
    }

    /** ST-09 In the Move state, a click on an opponent's piece is ignored. */
    @Test
    public void st09_moveStateIgnoresOpponentPiece() throws Exception {
        samah.pieces[0] = 5; israa.pieces[0] = 20;
        ctl.roll(new int[]{3});
        ctl.pieceClicked(israa, 0);
        Thread.sleep(50);
        assertEquals(Game.Phase.MOVE, g.phase);
        assertEquals(20, israa.pieces[0]);
    }

    /** ST-10 In the Move state, a click on the player's own piece that has no legal move (in the castle) is ignored. */
    @Test
    public void st10_moveStateIgnoresPieceWithoutMove() throws Exception {
        samah.pieces[0] = 5;
        ctl.roll(new int[]{3});
        ctl.pieceClicked(samah, 1);
        Thread.sleep(50);
        assertEquals(Game.Phase.MOVE, g.phase);
        assertEquals(-1, samah.pieces[1]);
    }

    /** ST-11 In the Move state, a click on a pulsing piece moves it (5 → 8) and the turn passes (no 6). */
    @Test
    public void st11_clickOnPulsingPieceMovesIt() throws Exception {
        samah.pieces[0] = 5;
        ctl.roll(new int[]{3});
        ctl.pieceClicked(samah, 0);
        assertTrue(waitFor(() -> samah.pieces[0] == 8 && g.current() == israa));
        assertEquals(Game.Phase.ROLL, g.phase);
    }

    /** ST-12 After a move with a 6 the same player gets a new Roll state (rule of 6, FR-DIC-03). */
    @Test
    public void st12_sixGivesANewRollStateToTheSamePlayer() {
        samah.pieces[0] = 5;
        ctl.roll(new int[]{6});
        ctl.move(0);
        assertEquals(11, samah.pieces[0]);
        assertTrue(ctl.state() instanceof TurnState.RollState);
        assertSame(samah, g.current());
    }

    /** ST-13 finish() switches to the Over state: the game ends (and is saved) only once, and Roll is ignored. */
    @Test
    public void st13_overStateEndsTheGameOnce() throws Exception {
        ctl.finish(true);
        ctl.finish(true);
        ctl.rollClicked();
        Thread.sleep(50);
        assertSame(TurnState.OVER, ctl.state());
        assertEquals(Game.Phase.OVER, g.phase);
        assertEquals(1, finished.get());
        assertFalse(g.rolled);
    }

    /** ST-14 A bot does not wait for "OK – continue": the entry action of the No-move state continues for it. */
    @Test(timeout = 5000)
    public void st14_botContinuesFromNoMoveStateByItself() throws Exception {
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
