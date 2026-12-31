package Model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link QuestionStats} (bonus: question statistics for the administrator): the counts,
 * the right-answer rate and its boundaries (no answers, all right, rounding), the counts that are refused, and
 * the level warning at the boundaries of every level (equivalence classes and boundary values, Lecture 6).
 * Test IDs QS-01 … QS-35, one assert each. Developer: Samar.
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

    /* ---------- the level warning: minimum number of answers ---------- */

    /** QS-18: with 9 answers (one less than MIN_ANSWERS) there is no warning, even if all are wrong. */
    @Test
    public void nineAnswersGiveNoWarning() {
        QuestionStats.Warning w = new QuestionStats(ID, 9, 0).warning(Difficulty.EASY);
        assertEquals(QuestionStats.Warning.NONE, w);
    }

    /** QS-19: with exactly 10 answers (MIN_ANSWERS) the warning starts. */
    @Test
    public void tenAnswersCanGiveWarning() {
        QuestionStats.Warning w = new QuestionStats(ID, 10, 0).warning(Difficulty.EASY);
        assertEquals(QuestionStats.Warning.TOO_HARD, w);
    }

    /* ---------- Easy: too hard below 40 %, never too easy ---------- */

    /** QS-20: Easy at exactly 40 % (4 of 10) fits the level. */
    @Test
    public void easyAtFortyPercentFits() {
        QuestionStats.Warning w = new QuestionStats(ID, 10, 4).warning(Difficulty.EASY);
        assertEquals(QuestionStats.Warning.NONE, w);
    }

    /** QS-21: Easy at 39 % (390 of 1000), just below the limit, is too hard. */
    @Test
    public void easyBelowFortyPercentIsTooHard() {
        QuestionStats.Warning w = new QuestionStats(ID, 1000, 390).warning(Difficulty.EASY);
        assertEquals(QuestionStats.Warning.TOO_HARD, w);
    }

    /** QS-22: 39.5 % is shown as 40 %, so there is no warning – the table and the warning never disagree. */
    @Test
    public void roundedRateDecides() {
        QuestionStats.Warning w = new QuestionStats(ID, 1000, 395).warning(Difficulty.EASY);
        assertEquals(QuestionStats.Warning.NONE, w);
    }

    /** QS-23: an Easy question is never too easy, even at 100 % (there is no easier level). */
    @Test
    public void easyIsNeverTooEasy() {
        QuestionStats.Warning w = new QuestionStats(ID, 10, 10).warning(Difficulty.EASY);
        assertEquals(QuestionStats.Warning.NONE, w);
    }

    /* ---------- Medium: too hard below 25 %, too easy from 90 % ---------- */

    /** QS-24: Medium at exactly 25 % (the chance of a random guess) fits the level. */
    @Test
    public void mediumAtTwentyFivePercentFits() {
        QuestionStats.Warning w = new QuestionStats(ID, 20, 5).warning(Difficulty.MEDIUM);
        assertEquals(QuestionStats.Warning.NONE, w);
    }

    /** QS-25: Medium at 24 %, worse than guessing, is too hard. */
    @Test
    public void mediumBelowTwentyFivePercentIsTooHard() {
        QuestionStats.Warning w = new QuestionStats(ID, 100, 24).warning(Difficulty.MEDIUM);
        assertEquals(QuestionStats.Warning.TOO_HARD, w);
    }

    /** QS-26: Medium at 89 %, just below the upper limit, fits the level. */
    @Test
    public void mediumBelowNinetyPercentFits() {
        QuestionStats.Warning w = new QuestionStats(ID, 100, 89).warning(Difficulty.MEDIUM);
        assertEquals(QuestionStats.Warning.NONE, w);
    }

    /** QS-27: Medium at exactly 90 % is too easy. */
    @Test
    public void mediumAtNinetyPercentIsTooEasy() {
        QuestionStats.Warning w = new QuestionStats(ID, 10, 9).warning(Difficulty.MEDIUM);
        assertEquals(QuestionStats.Warning.TOO_EASY, w);
    }

    /* ---------- Hard: never too hard, too easy from 80 % ---------- */

    /** QS-28: a Hard question is never too hard, even at 0 % (there is no harder level). */
    @Test
    public void hardIsNeverTooHard() {
        QuestionStats.Warning w = new QuestionStats(ID, 10, 0).warning(Difficulty.HARD);
        assertEquals(QuestionStats.Warning.NONE, w);
    }

    /** QS-29: Hard at 79 %, just below the limit, fits the level. */
    @Test
    public void hardBelowEightyPercentFits() {
        QuestionStats.Warning w = new QuestionStats(ID, 100, 79).warning(Difficulty.HARD);
        assertEquals(QuestionStats.Warning.NONE, w);
    }

    /** QS-30: Hard at exactly 80 % is too easy. */
    @Test
    public void hardAtEightyPercentIsTooEasy() {
        QuestionStats.Warning w = new QuestionStats(ID, 10, 8).warning(Difficulty.HARD);
        assertEquals(QuestionStats.Warning.TOO_EASY, w);
    }

    /* ---------- the texts of the warning ---------- */

    /** QS-31: the table shows "Too hard?" for a question that is too hard. */
    @Test
    public void tooHardLabel() {
        String label = QuestionStats.Warning.TOO_HARD.label;
        assertEquals("Too hard?", label);
    }

    /** QS-32: the table shows nothing when there is no warning. */
    @Test
    public void noWarningHasEmptyLabel() {
        String label = QuestionStats.Warning.NONE.label;
        assertEquals("", label);
    }

    /** QS-33: without a warning the tooltip text is empty. */
    @Test
    public void noWarningHasEmptyText() {
        String text = new QuestionStats(ID, 10, 5).warningText(Difficulty.EASY);
        assertEquals("", text);
    }

    /** QS-34: the tooltip of a too hard question gives the rate, the answers, the level and what to do. */
    @Test
    public void tooHardText() {
        String text = new QuestionStats(ID, 10, 3).warningText(Difficulty.EASY);
        assertEquals("Only 30 % of 10 answers were right – maybe too hard for Easy. Check the question and the correct answer, or choose a harder level.", text);
    }

    /** QS-35: the tooltip of a too easy question gives the rate, the answers, the level and what to do. */
    @Test
    public void tooEasyText() {
        String text = new QuestionStats(ID, 10, 8).warningText(Difficulty.HARD);
        assertEquals("80 % of 10 answers were right – maybe too easy for Hard. Consider an easier level.", text);
    }
}
