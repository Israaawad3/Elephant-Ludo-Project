package Model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link QuestionStats} (bonus: question statistics for the administrator): the counts,
 * the right-answer rate and its boundaries (no answers, all right, rounding) and the counts that are refused.
 * Test IDs QS-01 … QS-17, one assert each. Developer: Samar.
 */
public class QuestionStatsTest {
    private static final int ID = 7;

    /* ---------- a question that was never answered ---------- */

    /** QS-01: a question that was never answered has 0 answers. */
    @Test
    public void noneHasNoAnswers() {
        int asked = QuestionStats.none(ID).asked;
        assertEquals(0, asked);
    }

    /** QS-02: a question that was never answered reports that it has no answers. */
    @Test
    public void noneReportsNoAnswers() {
        boolean has = QuestionStats.none(ID).hasAnswers();
        assertFalse(has);
    }

    /** QS-03: without answers the rate is 0 % – no division by zero. */
    @Test
    public void noneRateIsZero() {
        int rate = QuestionStats.none(ID).ratePercent();
        assertEquals(0, rate);
    }

    /** QS-04: without answers the table shows a dash, not "0 %" (0 % would look like a very hard question). */
    @Test
    public void noneTextIsDash() {
        String text = QuestionStats.none(ID).text();
        assertEquals("–", text);
    }

    /* ---------- adding an answer ---------- */

    /** QS-05: a new answer counts one more answer. */
    @Test
    public void answerAddsOneAnswer() {
        int asked = QuestionStats.none(ID).withAnswer(true).asked;
        assertEquals(1, asked);
    }

    /** QS-06: a right answer counts one more right answer. */
    @Test
    public void rightAnswerAddsOneCorrect() {
        int correct = QuestionStats.none(ID).withAnswer(true).correct;
        assertEquals(1, correct);
    }

    /** QS-07: a wrong answer does not count as right. */
    @Test
    public void wrongAnswerAddsNoCorrect() {
        int correct = QuestionStats.none(ID).withAnswer(false).correct;
        assertEquals(0, correct);
    }

    /** QS-08: adding an answer returns a new object and does not change the old one. */
    @Test
    public void answerDoesNotChangeTheOldObject() {
        QuestionStats before = QuestionStats.none(ID);
        before.withAnswer(true);
        assertEquals(0, before.asked);
    }

    /** QS-09: adding an answer keeps the question id. */
    @Test
    public void answerKeepsTheQuestionId() {
        int id = QuestionStats.none(ID).withAnswer(false).questionId;
        assertEquals(ID, id);
    }

    /* ---------- the rate and its rounding ---------- */

    /** QS-10: all answers right gives 100 % (upper boundary). */
    @Test
    public void allRightIsHundredPercent() {
        int rate = new QuestionStats(ID, 5, 5).ratePercent();
        assertEquals(100, rate);
    }

    /** QS-11: 2 of 3 right (66.7 %) is rounded up to 67 %. */
    @Test
    public void rateRoundsUp() {
        int rate = new QuestionStats(ID, 3, 2).ratePercent();
        assertEquals(67, rate);
    }

    /** QS-12: 1 of 3 right (33.3 %) is rounded down to 33 %. */
    @Test
    public void rateRoundsDown() {
        int rate = new QuestionStats(ID, 3, 1).ratePercent();
        assertEquals(33, rate);
    }

    /** QS-13: exactly half a percent (1 of 8 = 12.5 %) is rounded up to 13 %. */
    @Test
    public void halfPercentRoundsUp() {
        int rate = new QuestionStats(ID, 8, 1).ratePercent();
        assertEquals(13, rate);
    }

    /** QS-14: the table text shows the rate and the counts. */
    @Test
    public void textShowsRateAndCounts() {
        String text = new QuestionStats(ID, 3, 2).text();
        assertEquals("67 % (2/3)", text);
    }

    /* ---------- counts that are refused ---------- */

    /** QS-15: more right answers than answers is refused. */
    @Test(expected = IllegalArgumentException.class)
    public void moreCorrectThanAskedIsRefused() {
        new QuestionStats(ID, 2, 3);
    }

    /** QS-16: a negative number of answers is refused. */
    @Test(expected = IllegalArgumentException.class)
    public void negativeAskedIsRefused() {
        new QuestionStats(ID, -1, 0);
    }

    /** QS-17: a negative number of right answers is refused. */
    @Test(expected = IllegalArgumentException.class)
    public void negativeCorrectIsRefused() {
        new QuestionStats(ID, 0, -1);
    }
}
