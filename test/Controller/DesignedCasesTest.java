package Controller;

import static org.junit.Assert.*;

import Model.*;
import java.nio.charset.StandardCharsets;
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
 * the real code. Habib Najjar: WB-01, WB-02 (white box), BB-01, BB-02 (black box). Israa Awad: WB-03, WB-04
 * (white box), BB-03, BB-04 (black box). The other members add their cases here in the same way.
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

    /** @return a history file in the temporary folder with the template header and the given rows */
    private HistoryRepository historyWith(String... rows) throws Exception {
        Path f = tmp.getRoot().toPath().resolve("history.csv");
        Files.write(f, (HistoryRepository.HEADER + "\r\n" + String.join("\r\n", rows) + "\r\n").getBytes(StandardCharsets.UTF_8));
        return new HistoryRepository(f);
    }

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

    /** WB-03 (Israa) GameSetup.animalError: animals Cat, Bird, Bird → player 3 is told that player 2 already has the Bird. */
    @Test
    public void wb03_duplicateAnimalNamesTheEarlierPlayer() {
        GameSetup s = new GameSetup();
        s.count = 3;
        s.animals[0] = Animal.CAT; s.animals[1] = Animal.BIRD; s.animals[2] = Animal.BIRD;
        assertEquals("Player 2 has this animal – choose another.", s.animalError(2));
    }

    /** WB-04 (Israa) HistoryRepository.nextGameId: the file has the games 7 and 3, in this order → the next ID is 8. */
    @Test
    public void wb04_nextIdIsHighestPlusOne() throws Exception {
        HistoryRepository repo = historyWith("7,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04",
                "3,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13");
        assertEquals(8, repo.nextGameId());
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

    /** BB-03 (Israa) player names: "Israa" and "israa" → the second name is already used and the game cannot start. */
    @Test
    public void bb03_sameNameInDifferentCase() {
        GameSetup s = new GameSetup();
        s.count = 2;
        s.names[0] = "Israa"; s.names[1] = "Samah";
        assertTrue(s.valid());   // everything else in the setup is valid
        s.names[1] = "israa";
        assertEquals("This name is already used.", s.nameError(1));
        assertFalse(s.valid());
    }

    /** BB-04 (Israa) history file: one valid row and one row with the level "expert" → 1 game is loaded, 1 invalid row is counted. */
    @Test
    public void bb04_rowWithUnknownLevelIsSkippedAndCounted() throws Exception {
        HistoryRepository.LoadResult r = historyWith("1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04",
                "2,expert,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04").load();
        assertEquals(1, r.records.size());
        assertEquals(1, r.records.get(0).gameId);
        assertEquals(1, r.invalidRows);
        assertNull(r.readError);
    }
}
