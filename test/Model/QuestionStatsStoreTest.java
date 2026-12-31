package Model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * JUnit 4 unit tests of {@link QuestionStatsStore} (bonus: question statistics): counting answers in the
 * {@code QuestionStats} table, reading them back, removing and resetting, a database without the table, a
 * database that cannot be opened, and that the questions in the same file are not harmed; and how the question bank
 * keeps the counts right: an answer is counted, a deleted or changed question loses its counts, a change of level
 * keeps them, and a new or imported question never gets the counts of an old one.
 * Every test uses a new database in a temporary folder – the real data folder is never touched.
 * Test IDs SS-01 … SS-32, one assert each. Developer: Samar.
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

    /* ---------- the question bank keeps the counts right ---------- */

    /** @return the first question of the bank */
    private static Question first(QuestionBank bank) { return bank.all().get(0); }

    /** SS-19: the bank counts the answer of a question. */
    @Test
    public void bankCountsAnAnswer() {
        QuestionBank bank = new QuestionBank(file);
        bank.recordAnswer(first(bank), true);
        int asked = bank.stats(first(bank)).asked;
        assertEquals(1, asked);
    }

    /** SS-31: the bank counts right answers as right and wrong ones as wrong (2 right of 3 – swapped it would be 1 of 3). */
    @Test
    public void bankCountsRightAndWrong() {
        QuestionBank bank = new QuestionBank(file);
        bank.recordAnswer(first(bank), true);
        bank.recordAnswer(first(bank), true);
        bank.recordAnswer(first(bank), false);
        String text = bank.stats(first(bank)).text();
        assertEquals("67 % (2/3)", text);
    }

    /** SS-20: the bank reports that the answer was counted. */
    @Test
    public void bankReportsTheAnswerWasCounted() {
        QuestionBank bank = new QuestionBank(file);
        boolean counted = bank.recordAnswer(first(bank), true);
        assertTrue(counted);
    }

    /** SS-21: if the database cannot be written, the answer is not counted – reported with false, without an exception, so the game goes on. */
    @Test
    public void bankReportsAnAnswerThatCannotBeCounted() throws Exception {
        Path notAFolder = Files.createFile(tmp.getRoot().toPath().resolve("not-a-folder"));
        QuestionBank bank = new QuestionBank(notAFolder.resolve("questions.accdb"));
        boolean counted = bank.recordAnswer(first(bank), true);
        assertFalse(counted);
    }

    /** SS-22: deleting a question deletes its counts (a later question with the same id starts from zero). */
    @Test
    public void deletingAQuestionDeletesItsCounts() {
        QuestionBank bank = new QuestionBank(file);
        Question q = first(bank);
        bank.recordAnswer(q, true);
        bank.delete(q);
        int asked = store.get(q.id).asked;
        assertEquals(0, asked);
    }

    /** SS-23: deleting a question keeps the counts of the other questions. */
    @Test
    public void deletingAQuestionKeepsOtherCounts() {
        QuestionBank bank = new QuestionBank(file);
        Question q = first(bank), other = bank.all().get(1);
        bank.recordAnswer(q, true);
        bank.recordAnswer(other, true);
        bank.delete(q);
        int asked = bank.stats(other).asked;
        assertEquals(1, asked);
    }

    /** SS-24: a new question text makes it a different question: its counts are removed. */
    @Test
    public void newTextRemovesTheCounts() {
        QuestionBank bank = new QuestionBank(file);
        Question q = first(bank);
        bank.recordAnswer(q, true);
        bank.update(q, q.level, q.topic, "A completely new question text?", q.options.clone(), q.correct);
        int asked = bank.stats(q).asked;
        assertEquals(0, asked);
    }

    /** SS-25: a changed answer makes it a different question: its counts are removed. */
    @Test
    public void newAnswerRemovesTheCounts() {
        QuestionBank bank = new QuestionBank(file);
        Question q = first(bank);
        String[] opts = q.options.clone();
        opts[3] = "A new fourth answer";
        bank.recordAnswer(q, true);
        bank.update(q, q.level, q.topic, q.text, opts, q.correct);
        int asked = bank.stats(q).asked;
        assertEquals(0, asked);
    }

    /** SS-26: a different correct answer makes it a different question: its counts are removed. */
    @Test
    public void newCorrectAnswerRemovesTheCounts() {
        QuestionBank bank = new QuestionBank(file);
        Question q = first(bank);
        bank.recordAnswer(q, true);
        bank.update(q, q.level, q.topic, q.text, q.options.clone(), (q.correct + 1) % 4);
        int asked = bank.stats(q).asked;
        assertEquals(0, asked);
    }

    /** SS-27: changing only the level keeps the counts – that is what the warning suggests, so the result can be seen. */
    @Test
    public void newLevelKeepsTheCounts() {
        QuestionBank bank = new QuestionBank(file);
        Question q = first(bank);
        Difficulty other = q.level == Difficulty.EASY ? Difficulty.MEDIUM : Difficulty.EASY;
        bank.recordAnswer(q, true);
        bank.update(q, other, q.topic, q.text, q.options.clone(), q.correct);
        int asked = bank.stats(q).asked;
        assertEquals(1, asked);
    }

    /** SS-28: changing only the topic and the explanation keeps the counts (the question asked is the same). */
    @Test
    public void newTopicAndExplanationKeepTheCounts() {
        QuestionBank bank = new QuestionBank(file);
        Question q = first(bank);
        bank.recordAnswer(q, true);
        bank.update(q, q.level, "Another topic", q.text, q.options.clone(), q.correct, "Another explanation.");
        int asked = bank.stats(q).asked;
        assertEquals(1, asked);
    }

    /** SS-29: a new question never gets old counts that were left under its id (for example after a failed delete). */
    @Test
    public void newQuestionStartsWithoutAnswers() throws SQLException {
        QuestionBank bank = new QuestionBank(file);
        int nextId = 0;
        for (Question q : bank.all()) nextId = Math.max(nextId, q.id + 1);
        store.record(nextId, true);
        bank.add(Difficulty.EASY, "Test", "A new question for this test?", new String[]{"A", "B", "C", "D"}, 0);
        int asked = store.get(nextId).asked;
        assertEquals(0, asked);
    }

    /** SS-32: an imported question never gets old counts that were left under its id. */
    @Test
    public void importedQuestionStartsWithoutAnswers() throws SQLException {
        QuestionBank bank = new QuestionBank(file);
        int nextId = 0;
        for (Question q : bank.all()) nextId = Math.max(nextId, q.id + 1);
        store.record(nextId, true);
        bank.importQuestions(List.of(new QuestionCsv.Row(2, Difficulty.EASY, "Test", "An imported question for this test?", new String[]{"A", "B", "C", "D"}, 0, "")));
        int asked = store.get(nextId).asked;
        assertEquals(0, asked);
    }

    /** SS-30: Reset statistics in the bank removes the counts of all questions. */
    @Test
    public void bankResetRemovesAllCounts() {
        QuestionBank bank = new QuestionBank(file);
        bank.recordAnswer(first(bank), true);
        bank.recordAnswer(bank.all().get(1), false);
        bank.resetStats();
        Map<Integer, QuestionStats> all = bank.stats();
        assertTrue(all.isEmpty());
    }
}
