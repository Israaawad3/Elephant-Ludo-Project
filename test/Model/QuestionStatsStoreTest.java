package Model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * JUnit 4 unit tests of {@link QuestionStatsStore} (bonus: question statistics): counting answers in the
 * {@code QuestionStats} table, reading them back, removing and resetting, a database without the table, a
 * database that cannot be opened, and that the questions and the saved game in the same file are not harmed.
 * Every test uses a new database in a temporary folder – the real data folder is never touched.
 * Test IDs SS-01 … SS-18, one assert each. Developer: Samar.
 */
public class QuestionStatsStoreTest {
    private static final int Q = 3, OTHER = 5;

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Path file;
    private QuestionStatsStore store;

    /** Fixture: a new, empty database file in the temporary folder. */
    @Before
    public void setUp() {
        file = tmp.getRoot().toPath().resolve("questions.accdb");
        store = new QuestionStatsStore(file);
    }

    /* ---------- a database without answers ---------- */

    /** SS-01: before the first answer there are no counts (the table does not exist yet). */
    @Test
    public void emptyDatabaseHasNoCounts() {
        Map<Integer, QuestionStats> all = store.loadAll();
        assertTrue(all.isEmpty());
    }

    /** SS-02: a question without a row has no answers. */
    @Test
    public void questionWithoutRowHasNoAnswers() {
        int asked = store.get(Q).asked;
        assertEquals(0, asked);
    }

    /* ---------- counting answers ---------- */

    /** SS-03: the first answer of a question creates its row with one answer. */
    @Test
    public void firstAnswerIsCounted() throws SQLException {
        store.record(Q, true);
        int asked = store.get(Q).asked;
        assertEquals(1, asked);
    }

    /** SS-04: a right answer is counted as right. */
    @Test
    public void rightAnswerIsCountedAsRight() throws SQLException {
        store.record(Q, true);
        int correct = store.get(Q).correct;
        assertEquals(1, correct);
    }

    /** SS-05: a wrong answer is not counted as right. */
    @Test
    public void wrongAnswerIsNotCountedAsRight() throws SQLException {
        store.record(Q, false);
        int correct = store.get(Q).correct;
        assertEquals(0, correct);
    }

    /** SS-06: a second answer of the same question adds to its row (no second row). */
    @Test
    public void secondAnswerAddsToTheRow() throws SQLException {
        store.record(Q, true);
        store.record(Q, false);
        int asked = store.get(Q).asked;
        assertEquals(2, asked);
    }

    /** SS-07: the counts are kept in the file: a new store object reads them back. */
    @Test
    public void countsAreReadBackFromTheFile() throws SQLException {
        store.record(Q, true);
        store.record(Q, false);
        String text = new QuestionStatsStore(file).get(Q).text();
        assertEquals("50 % (1/2)", text);
    }

    /** SS-08: an answer of one question does not change another question. */
    @Test
    public void otherQuestionIsNotChanged() throws SQLException {
        store.record(Q, true);
        int asked = store.get(OTHER).asked;
        assertEquals(0, asked);
    }

    /** SS-09: every answered question has its own row. */
    @Test
    public void everyQuestionHasItsOwnRow() throws SQLException {
        store.record(Q, true);
        store.record(OTHER, false);
        int rows = store.loadAll().size();
        assertEquals(2, rows);
    }

    /* ---------- removing and resetting ---------- */

    /** SS-10: removing a question removes its counts. */
    @Test
    public void removeDeletesTheCounts() throws SQLException {
        store.record(Q, true);
        store.remove(Q);
        int asked = store.get(Q).asked;
        assertEquals(0, asked);
    }

    /** SS-11: removing a question keeps the counts of the other questions. */
    @Test
    public void removeKeepsOtherQuestions() throws SQLException {
        store.record(Q, true);
        store.record(OTHER, true);
        store.remove(Q);
        int asked = store.get(OTHER).asked;
        assertEquals(1, asked);
    }

    /** SS-12: Reset statistics removes the counts of all questions. */
    @Test
    public void resetRemovesAllCounts() throws SQLException {
        store.record(Q, true);
        store.record(OTHER, false);
        store.resetAll();
        Map<Integer, QuestionStats> all = store.loadAll();
        assertTrue(all.isEmpty());
    }

    /** SS-13: removing and resetting work on a database without the table (nothing was answered yet). */
    @Test
    public void removeAndResetWithoutTable() throws SQLException {
        store.remove(Q);
        store.resetAll();
        Map<Integer, QuestionStats> all = store.loadAll();
        assertTrue(all.isEmpty());
    }

    /* ---------- wrong data and errors ---------- */

    /**
     * SS-14: a row with wrong counts (edited by hand in Access) is skipped, and the rows after it are still read.
     * The wrong row (question 5) lies between two good rows (questions 3 and 9).
     */
    @Test
    public void rowWithWrongCountsIsSkipped() throws Exception {
        store.record(Q, true);
        try (Connection c = DriverManager.getConnection("jdbc:ucanaccess://" + file.toAbsolutePath() + ";immediatelyReleaseResources=true");
             Statement s = c.createStatement()) {
            s.executeUpdate("INSERT INTO QuestionStats (QuestionID, Asked, Correct) VALUES (" + OTHER + ", 2, 5)");
        }
        store.record(9, false);
        int rows = store.loadAll().size();
        assertEquals(2, rows);
    }

    /** SS-15: a database that cannot be opened gives no counts instead of a crash. */
    @Test
    public void unreadableDatabaseGivesNoCounts() {
        QuestionStatsStore missing = new QuestionStatsStore(tmp.getRoot().toPath().resolve("no-folder").resolve("questions.accdb"));
        Map<Integer, QuestionStats> all = missing.loadAll();
        assertTrue(all.isEmpty());
    }

    /** SS-16: an answer that cannot be written is reported with an SQLException (the caller decides what to do). */
    @Test(expected = SQLException.class)
    public void unwritableDatabaseIsReported() throws SQLException {
        new QuestionStatsStore(tmp.getRoot().toPath().resolve("no-folder").resolve("questions.accdb")).record(Q, true);
    }

    /* ---------- the other tables of the same file ---------- */

    /** SS-17: the question bank in the same file still opens with all its questions. */
    @Test
    public void questionBankStillOpens() throws SQLException {
        int before = new QuestionBank(file).all().size();
        store.record(Q, true);
        int after = new QuestionBank(file).all().size();
        assertEquals(before, after);
    }

    /** SS-18: saving the question bank (it rewrites its own table) keeps the counts. */
    @Test
    public void savingTheQuestionBankKeepsTheCounts() throws SQLException {
        QuestionBank bank = new QuestionBank(file);
        store.record(Q, true);
        bank.add(Difficulty.EASY, "Test", "A new question for this test?", new String[]{"A", "B", "C", "D"}, 0);
        int asked = store.get(Q).asked;
        assertEquals(1, asked);
    }
}
