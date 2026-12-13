package Controller;

import static org.junit.Assert.*;

import Model.*;
import java.nio.file.*;
import java.util.*;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Runs the white-box and black-box test cases designed in iteration3_tests_Elephant. Each method gives the
 * input of the designed case and checks its expected output, so the "actual value" in the document comes from
 * the real code. Habib Najjar: WB-01, WB-02 (white box), BB-01, BB-02 (black box). The other members add their
 * cases here in the same way.
 */
public class DesignedCasesTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Game g;
    private Player p0, p1;
    private GameController ctl;
    private boolean answerRight;

    /** A view that answers questions with {@link #answerRight}. */
    private class FakeUI implements GameUI {
        public boolean askQuestion(Question q) { return answerRight; }
        public void showSurprise(String t, String x) { }
        public Player chooseOpponent(List<Player> o) { return o.get(0); }
        public int rollForOpponent(Player o) { return 4; }
        public boolean saveFailed(String e) { return false; }
    }

    /** Fixture: an Easy game Habib (Cat) vs Israa (Bird), no special squares, Habib to move. */
    @Before
    public void setUp() throws Exception {
        GameController.FAST = true;
        g = new Game(Difficulty.EASY, new ArrayList<>(List.of(new Player("Habib", Animal.CAT), new Player("Israa", Animal.BIRD))), new Random(5));
        for (Cell c : g.board.cells()) c.special = Cell.Special.NONE;
        g.turn = 0;
        p0 = g.players.get(0); p1 = g.players.get(1);
        ctl = new GameController(g, new FakeUI(), new QuestionBank(tmp.getRoot().toPath().resolve("q.accdb")),
                new HistoryRepository(tmp.getRoot().toPath().resolve("h.csv")), r -> { });
    }

    @After
    public void tearDown() { ctl.shutdown(); }

    private int sameSquare(Player owner, int pos) { return g.board.route(owner.animal).indexOf(g.keyOf(p0, pos)); }

    /* ======================= white box ======================= */

    /** WB-01 (Habib) Game.capture: Habib lands on square 10 where Israa has one piece → Israa's piece returns to its castle. */
    @Test
    public void wb01_captureLoneOpponent() {
        p0.pieces[0] = 10; p1.pieces[0] = sameSquare(p1, 10);
        assertSame(p1, g.capture(p0, 0));
        assertEquals(-1, p1.pieces[0]);
    }

    /** WB-02 (Habib) GameController.moveBy: a wrong hard answer moves a piece at position 2 back 3 steps → it stops at its start square (0). */
    @Test
    public void wb02_moveBackStopsAtStartSquare() {
        p0.pieces[0] = 2;
        assertTrue(ctl.moveBy(p0, 0, -3));
        assertEquals(0, p0.pieces[0]);
    }

    /* ======================= black box ======================= */

    /** BB-01 (Habib) question reward: hard question, wrong answer, piece 2 squares from its start → the piece stops at its start square. */
    @Test
    public void bb01_wrongHardAnswerNearStart() {
        Cell q = g.board.cell(g.keyOf(p0, 2)); q.special = Cell.Special.QUESTION; q.questionLevel = Difficulty.HARD;
        p0.pieces[0] = 0; answerRight = false;
        ctl.roll(new int[]{2});
        ctl.move(0);
        assertEquals(0, p0.pieces[0]);
    }

    /** BB-02 (Habib) exact finish: the piece is 2 squares from the finish, the roll is 3, no other piece is on the board → no move, the piece stays. */
    @Test
    public void bb02_rollLargerThanDistanceToFinish() {
        p0.pieces[0] = g.finish() - 2;
        ctl.roll(new int[]{3});
        assertEquals(Game.Phase.NO_MOVE, g.phase);
        assertEquals(g.finish() - 2, p0.pieces[0]);
    }

    /* ======================= Samah Hammoud: WB-03, WB-04, BB-03, BB-04 ======================= */

    /** WB-03 (Samah) AdminAccount.login: two wrong passwords already, a third wrong password → login is blocked (LOCKED). */
    @Test
    public void wb03_thirdWrongPasswordLocksLogin() {
        AdminAccount admin = new AdminAccount(tmp.getRoot().toPath().resolve("admin.dat"));
        assertEquals(AdminAccount.LoginResult.WRONG, admin.login("admin", "guess1"));
        assertEquals(AdminAccount.LoginResult.WRONG, admin.login("admin", "guess2"));
        assertEquals(AdminAccount.LoginResult.LOCKED, admin.login("admin", "guess3"));
        assertTrue(admin.isLocked());
    }

    /** WB-04 (Samah) GameSetup.nameError: player 1 is "Samah", player 2 types "samah" → "This name is already used." */
    @Test
    public void wb04_duplicateNameIgnoringCase() {
        GameSetup setup = new GameSetup();
        setup.count = 2;
        setup.names[0] = "Samah";
        setup.names[1] = "samah";
        assertEquals("", setup.nameError(0));
        assertEquals("This name is already used.", setup.nameError(1));
    }

    /** BB-03 (Samah) new administrator password: "elephant" (8 letters, no digit) is refused. */
    @Test
    public void bb03_passwordWithoutDigitIsRefused() {
        assertFalse(AdminAccount.validNewPassword("elephant"));
    }

    /** BB-04 (Samah) rule of 6: Samah rolls 6, 6 and then a third 6 in the same turn → the third roll is cancelled and the turn passes. */
    @Test
    public void bb04_thirdSixCancelsTheRoll() {
        p0.pieces[0] = 5;
        ctl.roll(new int[]{6}); ctl.move(0);          // first 6: 5 → 11, roll again
        ctl.roll(new int[]{6}); ctl.move(0);          // second 6: 11 → 17, roll again
        ctl.roll(new int[]{6});                       // third 6: cancelled
        assertEquals(17, p0.pieces[0]);
        assertTrue(g.message().contains("rolled a third 6 in a row – the roll is cancelled and the turn passes."));
        assertSame(p1, g.current());
        assertEquals(Game.Phase.ROLL, g.phase);
    }

}
