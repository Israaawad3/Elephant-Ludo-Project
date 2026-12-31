package View;

import static org.junit.Assert.assertEquals;

import Model.Difficulty;
import Model.Question;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

/**
 * JUnit 4 unit tests of the text of {@link QuestionReviewCard} (bonus: question review). No window is opened.
 * Test IDs QC-R1 … QC-R4, one assert each. Developer: Samah.
 */
public class QuestionReviewCardTest {
    private static Question question(String text, String explanation) {
        return new Question(1, Difficulty.EASY, "Test", text, new String[]{"no", "yes", "x", "y"}, 1, explanation);
    }

    /** QC-R1: the question, its correct answer and the explanation. */
    @Test
    public void fullEntry() {
        assertEquals("<b>1. Is it?</b> (Easy)<br>Correct answer: <b>yes</b><br>Why: Because.", QuestionReviewCard.html(List.of(question("Is it?", "Because."))));
    }

    /** QC-R2: no "Why" without an explanation. */
    @Test
    public void withoutExplanation() {
        assertEquals("<b>1. Is it?</b> (Easy)<br>Correct answer: <b>yes</b>", QuestionReviewCard.html(List.of(question("Is it?", ""))));
    }

    /** QC-R3: the questions are numbered. */
    @Test
    public void questionsAreNumbered() {
        String html = QuestionReviewCard.html(Arrays.asList(question("First?", ""), question("Second?", "")));
        assertEquals("2. Second?", html.substring(html.lastIndexOf("2. "), html.lastIndexOf("</b> (Easy)")));
    }

    /** QC-R4: a question text cannot change the card (HTML is shown as text). */
    @Test
    public void htmlIsEscaped() {
        assertEquals(-1, QuestionReviewCard.html(List.of(question("<i>Is it?</i>", ""))).indexOf("<i>"));
    }
}
