package Model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link PracticeSession} (bonus: practice mode): how many questions a round has (more,
 * exactly as many, fewer or no questions of the level – boundary values around {@link PracticeSession#LENGTH}),
 * only the chosen level, mixed and without repeats, moving from question to question, the score and its comment at their
 * boundaries (80 % and 50 %), and what is refused. The questions are made in memory – no database.
 * Test IDs PS-01 … PS-28, one assert each. Developer: Samar.
 * PS-29 … PS-36, stopping a round before its end. Developer: Habib.
 */
public class PracticeSessionTest {
    private static final long SEED = 2026;

    /** 15 easy, 10 medium and 4 hard questions, with the ids 1 … 29. */
    private List<Question> bank;
    /** A round of the 15 easy questions. */
    private PracticeSession easy;

    /** @return {@code n} questions of a level, with the ids from {@code firstId} on */
    private static List<Question> questions(Difficulty level, int n, int firstId) {
        List<Question> r = new ArrayList<>();
        for (int i = 0; i < n; i++) r.add(new Question(firstId + i, level, "Test", "Question " + (firstId + i) + "?", new String[]{"A", "B", "C", "D"}, 0));
        return r;
    }

    /** @return a new easy round in which the first {@code right} of {@code answers} answers are right */
    private PracticeSession answered(int answers, int right) {
        PracticeSession s = new PracticeSession(bank, Difficulty.EASY, new Random(SEED));
        for (int i = 0; i < answers; i++) s.answer(i < right);
        return s;
    }

    /** Fixture: the mixed bank and an easy round with a fixed seed. */
    @Before
    public void setUp() {
        bank = new ArrayList<>(questions(Difficulty.EASY, 15, 1));
        bank.addAll(questions(Difficulty.MEDIUM, 10, 16));
        bank.addAll(questions(Difficulty.HARD, 4, 26));
        easy = new PracticeSession(bank, Difficulty.EASY, new Random(SEED));
    }

    /* ---------- the questions of a round ---------- */

    /** PS-01: a level with more than 10 questions (15) gives a round of 10. */
    @Test
    public void moreQuestionsGiveTen() {
        int n = easy.size();
        assertEquals(PracticeSession.LENGTH, n);
    }

    /** PS-02: a level with exactly 10 questions gives a round of 10 (boundary). */
    @Test
    public void exactlyTenGiveTen() {
        int n = new PracticeSession(bank, Difficulty.MEDIUM, new Random(SEED)).size();
        assertEquals(10, n);
    }

    /** PS-03: a level with fewer than 10 questions (4) gives a round of all 4. */
    @Test
    public void fewerQuestionsGiveAll() {
        int n = new PracticeSession(bank, Difficulty.HARD, new Random(SEED)).size();
        assertEquals(4, n);
    }

    /** PS-04: every question of the round has the chosen level. */
    @Test
    public void onlyTheChosenLevel() {
        int other = 0;
        for (Question q : easy.questions()) if (q.level != Difficulty.EASY) other++;
        assertEquals(0, other);
    }

    /** PS-05: no question is asked twice in one round. */
    @Test
    public void noRepeats() {
        Set<Integer> ids = new HashSet<>();
        for (Question q : easy.questions()) ids.add(q.id);
        assertEquals(easy.size(), ids.size());
    }

    /** PS-06: the same seed gives the same questions in the same order (so a round can be tested). */
    @Test
    public void sameSeedSameRound() {
        List<Question> again = new PracticeSession(bank, Difficulty.EASY, new Random(SEED)).questions();
        assertEquals(easy.questions(), again);
    }

    /** PS-28: the questions are mixed: the round is not simply the first 10 questions of the bank in their order. */
    @Test
    public void questionsAreShuffled() {
        List<Question> inBankOrder = bank.subList(0, 10);
        assertNotEquals(inBankOrder, easy.questions());
    }

    /* ---------- a level without questions ---------- */

    /** PS-07: a level without questions gives a round that is finished at once. */
    @Test
    public void noQuestionsIsFinished() {
        boolean done = new PracticeSession(questions(Difficulty.EASY, 3, 1), Difficulty.HARD, new Random(SEED)).finished();
        assertTrue(done);
    }

    /** PS-08: a level without questions has no current question (and no crash). */
    @Test
    public void noQuestionsHasNoCurrent() {
        Question q = new PracticeSession(questions(Difficulty.EASY, 3, 1), Difficulty.HARD, new Random(SEED)).current();
        assertNull(q);
    }

    /* ---------- from question to question ---------- */

    /** PS-09: a new round is not finished. */
    @Test
    public void newRoundIsNotFinished() {
        boolean done = easy.finished();
        assertFalse(done);
    }

    /** PS-10: a new round starts with question number 1. */
    @Test
    public void startsAtQuestionOne() {
        int number = easy.number();
        assertEquals(1, number);
    }

    /** PS-11: an answer moves on to question number 2. */
    @Test
    public void answerMovesToNextNumber() {
        easy.answer(true);
        int number = easy.number();
        assertEquals(2, number);
    }

    /** PS-12: after an answer the current question is the second question of the round. */
    @Test
    public void answerMovesToNextQuestion() {
        Question second = easy.questions().get(1);
        easy.answer(false);
        assertSame(second, easy.current());
    }

    /** PS-13: a right answer is counted as right. */
    @Test
    public void rightAnswerIsCounted() {
        easy.answer(true);
        int correct = easy.correct();
        assertEquals(1, correct);
    }

    /** PS-14: a wrong answer is not counted as right. */
    @Test
    public void wrongAnswerIsNotCounted() {
        easy.answer(false);
        int correct = easy.correct();
        assertEquals(0, correct);
    }

    /** PS-15: a question answered wrongly is kept, so its explanation can be read again at the end. */
    @Test
    public void wrongQuestionIsKept() {
        Question first = easy.current();
        easy.answer(false);
        assertSame(first, easy.wrong().get(0));
    }

    /** PS-16: after the last answer the round is finished. */
    @Test
    public void lastAnswerFinishes() {
        boolean done = answered(10, 10).finished();
        assertTrue(done);
    }

    /** PS-17: after the last answer there is no current question. */
    @Test
    public void finishedHasNoCurrent() {
        Question q = answered(10, 10).current();
        assertNull(q);
    }

    /** PS-18: an answer after the last question is refused. */
    @Test(expected = IllegalStateException.class)
    public void answerAfterTheEndIsRefused() {
        answered(10, 10).answer(true);
    }

    /* ---------- the score ---------- */

    /** PS-19: before the first answer the score is 0 % – no division by zero. */
    @Test
    public void scoreBeforeAnswersIsZero() {
        int score = easy.scorePercent();
        assertEquals(0, score);
    }

    /** PS-20: 2 of 3 right (66.7 %) is rounded to 67 %. */
    @Test
    public void scoreIsRounded() {
        int score = answered(3, 2).scorePercent();
        assertEquals(67, score);
    }

    /** PS-21: the result card shows the right answers, the answers and the percent. */
    @Test
    public void scoreText() {
        String text = answered(10, 8).scoreText();
        assertEquals("8 of 10 right (80 %)", text);
    }

    /** PS-22: at exactly 80 % the comment is "Great" and names the level. */
    @Test
    public void eightyPercentIsGreat() {
        String verdict = answered(10, 8).verdict();
        assertEquals("Great – you know the Easy questions well.", verdict);
    }

    /** PS-23: at 70 %, just below 80 %, the comment is "Good". */
    @Test
    public void seventyPercentIsGood() {
        String verdict = answered(10, 7).verdict();
        assertEquals("Good – read the explanations of the questions you missed.", verdict);
    }

    /** PS-24: at exactly 50 % the comment is still "Good". */
    @Test
    public void fiftyPercentIsGood() {
        String verdict = answered(10, 5).verdict();
        assertEquals("Good – read the explanations of the questions you missed.", verdict);
    }

    /** PS-25: at 40 %, below 50 %, the comment is "Keep practising". */
    @Test
    public void fortyPercentIsKeepPractising() {
        String verdict = answered(10, 4).verdict();
        assertEquals("Keep practising – read the explanations and try again.", verdict);
    }

    /* ---------- read-only lists ---------- */

    /** PS-26: the questions of a round cannot be changed from outside. */
    @Test(expected = UnsupportedOperationException.class)
    public void questionsAreReadOnly() {
        easy.questions().clear();
    }

    /** PS-27: the list of wrong answers cannot be changed from outside. */
    @Test(expected = UnsupportedOperationException.class)
    public void wrongListIsReadOnly() {
        easy.answer(false);
        easy.wrong().clear();
    }

    /* ---------- stopping a round ---------- */

    /** PS-29: a stopped round is finished. */
    @Test
    public void stoppedRoundIsFinished() {
        easy.stop();
        assertTrue(easy.finished());
    }

    /** PS-30: a stopped round has no current question. */
    @Test
    public void stoppedRoundHasNoCurrentQuestion() {
        easy.stop();
        assertNull(easy.current());
    }

    /** PS-31: the score of a stopped round counts only the answered questions. */
    @Test
    public void stoppedRoundScoresTheAnswersSoFar() {
        PracticeSession s = answered(4, 3);
        s.stop();
        assertEquals("3 of 4 right (75 %)", s.scoreText());
    }

    /** PS-32: the comment of a stopped round says how far the player came. */
    @Test
    public void stoppedRoundSaysHowManyWereAnswered() {
        PracticeSession s = answered(4, 3);
        s.stop();
        assertEquals("You stopped after 4 of 10 questions.", s.verdict());
    }

    /** PS-33: a new round is not stopped. */
    @Test
    public void newRoundIsNotStopped() {
        assertFalse(easy.stopped());
    }

    /** PS-34: stopping with one question left (9 of 10 answered) counts as stopped. */
    @Test
    public void stopBeforeTheLastQuestionCounts() {
        PracticeSession s = answered(9, 9);
        s.stop();
        assertTrue(s.stopped());
    }

    /** PS-35: stopping after the last question changes nothing: the round was completed. */
    @Test
    public void stopAfterTheLastQuestionIsNotStopped() {
        PracticeSession s = answered(10, 8);
        s.stop();
        assertFalse(s.stopped());
    }

    /** PS-36: a stopped round takes no more answers. */
    @Test(expected = IllegalStateException.class)
    public void stoppedRoundRefusesAnswers() {
        easy.stop();
        easy.answer(true);
    }
}
