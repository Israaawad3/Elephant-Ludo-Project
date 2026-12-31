package Model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link GameReport} (bonus: game report): every part of the page, parts that are left out when
 * they are empty, and names or questions that contain HTML. No file is written.
 * Test IDs RE-01 … RE-11, one assert each. Developer: Samah.
 */
public class GameReportTest {
    private Game game;
    private Player samah;
    private GameRecording recording;
    private Question question;

    /** Fixture: a Hard game that Samah won, with two of three right answers and one capture. */
    @Before
    public void setUp() {
        samah = new Player("Samah", Animal.CAT);
        game = new Game(Difficulty.HARD, Arrays.asList(samah, new Player("<Habib>", Animal.BIRD)), new Random(2026));
        recording = new GameRecording(game);
        samah.questionsAsked = 3;
        samah.questionsCorrect = 2;
        samah.capturesMade = 1;
        game.ranking.add(samah);
        question = new Question(1, Difficulty.EASY, "Test", "Is 1 < 2?", new String[]{"no", "yes", "x", "y"}, 1, "One is less.");
    }

    private String report(List<Question> questions, String chart) {
        return GameReport.html(game, recording, questions, chart);
    }

    private String report() {
        return report(List.of(question), "QUJD");
    }

    /** RE-01: a complete page. */
    @Test
    public void completePage() {
        assertTrue(report().startsWith("<!DOCTYPE html>") && report().endsWith("</body></html>\n"));
    }

    /** RE-02: the level. */
    @Test
    public void level() {
        assertTrue(report().contains("Level: Hard"));
    }

    /** RE-03: the winner with the answers, captures and awards. */
    @Test
    public void winnerRow() {
        assertTrue(report().contains("<tr><td>1</td><td>Samah</td><td>2 of 3</td><td>1</td><td>Most captures, Quiz master</td></tr>"));
    }

    /** RE-04: a player name is shown as text. */
    @Test
    public void nameIsEscaped() {
        assertTrue(report().contains("<td>2</td><td>&lt;Habib&gt;</td>"));
    }

    /** RE-05: the chart is inside the page. */
    @Test
    public void chart() {
        assertTrue(report().contains("src=\"data:image/png;base64,QUJD\""));
    }

    /** RE-06: a report without a chart has no picture. */
    @Test
    public void withoutChart() {
        assertFalse(report(List.of(question), "").contains("<img"));
    }

    /** RE-07: the question, the answer and the explanation. */
    @Test
    public void question() {
        assertTrue(report().contains("<li><b>Is 1 &lt; 2?</b><br>Correct answer: yes<br>Why: One is less.</li>"));
    }

    /** RE-08: an Easy game has no questions. */
    @Test
    public void withoutQuestions() {
        assertFalse(report(List.of(), "").contains("Questions</h2>"));
    }

    /** RE-09: a key moment. */
    @Test
    public void keyMoment() {
        samah.pieces[0] = game.finish();
        game.say("Finish.");
        assertTrue(report().contains("<li>Samah brought piece 1 of 4 home</li>"));
    }

    /** RE-10: no list without key moments. */
    @Test
    public void withoutKeyMoments() {
        assertFalse(report().contains("Key moments"));
    }

    /** RE-11: every special character of HTML is replaced. */
    @Test
    public void escape() {
        assertEquals("&amp;&lt;&gt;&quot;", GameReport.escape("&<>\""));
    }
}
