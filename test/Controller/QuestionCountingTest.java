package Controller;

import static org.junit.Assert.assertEquals;

import Model.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * JUnit 4 tests of how the game counts the answers for the question statistics (bonus): a piece lands on a
 * question square through {@link GameController#land}, with a fake window that answers. The answers of human
 * players are counted, a bot's random answers are not, an answer is not counted when the game was left while the
 * question was open, and a database that cannot be written never stops the game.
 * Every test uses databases in a temporary folder. Test IDs QC-01 … QC-08, one assert each. Developer: Samar.
 */
public class QuestionCountingTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Game g;
    private Player p0;
    private QuestionBank bank;
    private GameController ctl;
    private boolean answerRight;
    private boolean leaveWhileAsking;
    private Question asked;

    /** A window that answers with {@link #answerRight} and remembers the question; it can also leave the game while the question is open. */
    private class FakeUI implements GameUI {
        public boolean askQuestion(Question q) { asked = q; if (leaveWhileAsking) ctl.shutdown(); return answerRight; }
        public void showSurprise(String t, String x) { }
        public Player chooseOpponent(List<Player> o) { return o.get(0); }
        public int rollForOpponent(Player o) { return 4; }
        public boolean saveFailed(String e) { return false; }
    }

    /** Fixture: an Easy game Samar (Cat) vs Samah (Bird); Samar's first piece stands on a hard question square (3 steps). */
    @Before
    public void setUp() {
        start(tmp.getRoot().toPath().resolve("questions.accdb"), false);
    }

    /** Starts the game of the fixture with this question database; Samar is a bot if {@code samarIsBot}. */
    private void start(Path database, boolean samarIsBot) {
        GameController.FAST = true;
        g = new Game(Difficulty.EASY, new ArrayList<>(List.of(new Player("Samar", Animal.CAT, samarIsBot), new Player("Samah", Animal.BIRD))), new Random(5));
        for (Cell c : g.board.cells()) c.special = Cell.Special.NONE;
        for (Player p : g.players) if (p.name.equals("Samar")) p0 = p;   // the game orders the players by castle, so find Samar by name
        g.turn = 1 - g.players.indexOf(p0);                               // Samah's turn: a bot Samar never starts to play by itself
        p0.pieces[0] = 10;
        Cell c = g.board.cell(g.keyOf(p0, 10)); c.special = Cell.Special.QUESTION; c.questionLevel = Difficulty.HARD;
        bank = new QuestionBank(database);
        ctl = new GameController(g, new FakeUI(), bank, new HistoryRepository(tmp.getRoot().toPath().resolve("h.csv")), r -> { });
    }

    @After
    public void tearDown() { if (ctl != null) ctl.shutdown(); }

    /** Starts the fixture again with Samar as a bot (same database). */
    private void restartWithBot() { ctl.shutdown(); start(tmp.getRoot().toPath().resolve("questions.accdb"), true); }

    /** @return how many answers of the question with this id were counted, read from the database */
    private int answersOf(int questionId) { return bank.stats().getOrDefault(questionId, QuestionStats.none(questionId)).asked; }

    /** @return how many answers of all questions were counted */
    private int allAnswers() { int n = 0; for (QuestionStats s : bank.stats().values()) n += s.asked; return n; }

    /** QC-01: a human player's answer is counted for the question that was asked. */
    @Test
    public void humanAnswerIsCounted() {
        answerRight = true;
        ctl.land(p0, 0, 0);
        int n = answersOf(asked.id);
        assertEquals(1, n);
    }

    /** QC-02: a human player's right answer is counted as right. */
    @Test
    public void humanRightAnswerIsCountedAsRight() {
        answerRight = true;
        ctl.land(p0, 0, 0);
        String text = bank.stats(asked).text();
        assertEquals("100 % (1/1)", text);
    }

    /** QC-03: a human player's wrong answer is counted as wrong. */
    @Test
    public void humanWrongAnswerIsCountedAsWrong() {
        answerRight = false;
        ctl.land(p0, 0, 0);
        String text = bank.stats(asked).text();
        assertEquals("0 % (0/1)", text);
    }

    /** QC-04: a bot's answer (random, 50 %) is not counted – it says nothing about the question. */
    @Test
    public void botAnswerIsNotCounted() {
        restartWithBot();
        ctl.land(p0, 0, 0);
        int n = allAnswers();
        assertEquals(0, n);
    }

    /** QC-05: a bot's answer still counts in the bot's own results (questions answered), as before. */
    @Test
    public void botStillCountsInItsResults() {
        restartWithBot();
        ctl.land(p0, 0, 0);
        assertEquals(1, p0.questionsAsked);
    }

    /** QC-06: when the game is left while the question is open, the answer is not counted. */
    @Test
    public void answerOfALeftGameIsNotCounted() {
        leaveWhileAsking = true;
        answerRight = true;
        try { ctl.land(p0, 0, 0); } catch (RuntimeException gameLeft) { /* the game stops itself after it was left, as on the game thread */ }
        int n = allAnswers();
        assertEquals(0, n);
    }

    /** QC-07: if the database cannot be written, the game goes on: the right hard answer still moves the piece 3 steps. */
    @Test
    public void databaseErrorDoesNotStopTheGame() throws Exception {
        ctl.shutdown();
        start(Files.createFile(tmp.getRoot().toPath().resolve("not-a-folder")).resolve("questions.accdb"), false);
        answerRight = true;
        ctl.land(p0, 0, 0);
        assertEquals(13, p0.pieces[0]);
    }

    /** QC-08: if the database cannot be written, the player's results still count the question. */
    @Test
    public void databaseErrorKeepsThePlayerResults() throws Exception {
        ctl.shutdown();
        start(Files.createFile(tmp.getRoot().toPath().resolve("not-a-folder")).resolve("questions.accdb"), false);
        answerRight = true;
        ctl.land(p0, 0, 0);
        assertEquals(1, p0.questionsCorrect);
    }
}
